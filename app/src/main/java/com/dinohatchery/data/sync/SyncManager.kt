package com.dinohatchery.data.sync

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.remote.CloudSaveDataSource
import com.dinohatchery.domain.logic.NicknameRules
import com.dinohatchery.domain.model.CloudUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** 둘 다 진행 기록이 있을 때 아이가 고른 기록. */
enum class SaveChoice { DEVICE, CLOUD }

/** 로그인 직후 병합 결과. */
sealed interface MergeStep {
    /** 끝났고 계정이 확정됐다. [restoredFromCloud] = 클라우드 기록으로 기기 기록을 바꿨다. */
    data class Done(val restoredFromCloud: Boolean) : MergeStep

    /** "어떤 기록으로 이어서 할까요?" → [SyncManager.resolveMerge] 또는 [SyncManager.cancelMerge]. */
    data class NeedsChoice(val device: SaveSummary, val cloud: SaveSummary) : MergeStep

    /** 클라우드를 읽거나 쓸 수 없었다. 기기 기록과 계정 상태는 그대로다. */
    data object Failed : MergeStep
}

enum class UploadResult {
    /** 서버가 받았다. */
    CONFIRMED,

    /** 기기에 쌓아 두었다(오프라인 등). 연결되면 자동으로 올라간다. */
    PENDING,

    /** 서버가 거절했거나 Firebase 로그인이 끊겼다. */
    FAILED,

    /** 게스트라 올리지 않는다. */
    NOT_SIGNED_IN,
}

enum class SignOutResult {
    DONE,

    /** 마지막 저장을 서버가 받았다고 확인하지 못했다 → 로그아웃하지 않았다(기기 기록 그대로). */
    NOT_SAVED,
}

/**
 * 클라우드 저장 시점 관리와 로그인 직후 병합 (FN-SYS-004). 기준 데이터는 늘 Room 이고 클라우드는 사본이다(FN-SYS-001).
 *
 * 업로드 시점:
 * - 주요 이벤트 뒤 5초 조용하면([LocalChangeSource], 디바운스) / 앱이 화면에서 사라질 때([onAppStopped]) / [saveNow].
 * - 결정(D-170): 자동 업로드는 서버 확인을 기다리지 않는다(쓰기만 시작). 오프라인이면 Firestore 가 기기에 쌓아 두었다가
 *   연결되면 올린다. 서버가 받으면 그때 lastCloudSavedAt 을 적는다.
 *
 * 결정(D-172): 업로드·병합·로그아웃은 [mutex] 로 한 줄로 세운다 → 로그아웃 초기화나 기록 바꾸기 도중의 데이터가 올라가지 않는다.
 * 계정 상태는 병합이 끝난 뒤에 확정하므로(D-165) 병합 중에는 자동 업로드가 "게스트" 로 보고 건너뛴다.
 */
@OptIn(FlowPreview::class)
@Singleton
class SyncManager @Inject constructor(
    private val store: SaveSnapshotStore,
    private val cloud: CloudSaveDataSource,
    private val auth: AuthRepository,
    private val localChanges: LocalChangeSource,
    private val clock: Clock,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val mutex = Mutex()

    /** 아이가 기록을 고르기를 기다리는 로그인. [mutex] 안에서만 읽고 쓴다. */
    private var pendingMerge: PendingMerge? = null
    private var started = false

    private class PendingMerge(val user: CloudUser, val cloud: SaveSnapshot)

    /** 앱 시작 때 한 번 부른다(DinoHatcheryApp). */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            // 결정(D-165): 계정을 확정하기 전에 앱이 꺼져 Firebase 세션만 남았으면 끊는다.
            mutex.withLock {
                guarded {
                    if (!auth.account.first().isGoogle && auth.currentFirebaseUid() != null) auth.signOutFirebase()
                }
            }
        }
        scope.launch {
            localChanges.majorChanges
                .debounce(GameConfig.CloudSave.UPLOAD_DEBOUNCE_MILLIS)
                .collect { recordPlayedAndUpload() }
        }
    }

    /** 앱 전체가 화면에서 사라졌다(ProcessLifecycle ON_STOP). 탭 진행까지 담아 올린다. */
    fun onAppStopped() {
        scope.launch { recordPlayedAndUpload() }
    }

    /** 닉네임이 바뀌었다(D-314). 계정 DataStore 는 [LocalChangeSource] 가 보지 않으므로 직접 올린다. 서버 확인은 기다리지 않는다. */
    fun onNicknameChanged() {
        scope.launch { mutex.withLock { upload(waitMillis = 0) } }
    }

    /** [지금 저장하기] (5.2). */
    suspend fun saveNow(): UploadResult = mutex.withLock {
        upload(waitMillis = GameConfig.CloudSave.CONFIRM_WAIT_MILLIS)
    }

    // ─── 로그인 직후 병합 ───

    /** Firebase 로그인 직후 부른다. 결과가 [MergeStep.Done] 일 때만 계정이 확정된다. */
    suspend fun beginMerge(user: CloudUser): MergeStep = mutex.withLock {
        pendingMerge = null
        val loaded = guarded {
            withTimeoutOrNull(GameConfig.CloudSave.LOAD_TIMEOUT_MILLIS) { Loaded(cloud.load(user.uid)) }
        } ?: return@withLock MergeStep.Failed
        val device = guarded { store.export() } ?: return@withLock MergeStep.Failed
        val deviceLastPlayedAt = guarded { auth.account.first().lastPlayedAt }
        val cloudSnapshot = loaded.snapshot
        when (val decision = SaveMergeRules.decide(device, deviceLastPlayedAt, cloudSnapshot)) {
            MergeDecision.UploadDevice -> uploadDeviceAndCommit(user, device, cloudSnapshot)
            MergeDecision.DownloadCloud -> importCloudAndCommit(user, checkNotNull(cloudSnapshot))
            is MergeDecision.AskUser -> {
                pendingMerge = PendingMerge(user, checkNotNull(cloudSnapshot))
                MergeStep.NeedsChoice(device = decision.device, cloud = decision.cloud)
            }
        }
    }

    suspend fun resolveMerge(choice: SaveChoice): MergeStep = mutex.withLock {
        val pending = pendingMerge ?: return@withLock MergeStep.Failed
        pendingMerge = null
        when (choice) {
            SaveChoice.DEVICE -> {
                val device = guarded { store.export() } ?: return@withLock MergeStep.Failed
                uploadDeviceAndCommit(pending.user, device, pending.cloud)
            }
            SaveChoice.CLOUD -> importCloudAndCommit(pending.user, pending.cloud)
        }
    }

    /** 기록 고르기를 그만뒀다. 계정 상태·기기 기록은 그대로(Firebase 로그인은 부르는 쪽이 끊는다). */
    suspend fun cancelMerge() {
        mutex.withLock { pendingMerge = null }
    }

    // ─── 로그아웃 ───

    /**
     * 로그아웃 (FN-SYS-003): 마지막 클라우드 저장 → 계정 지우기 → 로컬 DB 초기화.
     *
     * 결정(D-173): 마지막 저장을 서버가 받았다고 확인해야만 로그아웃한다. 오프라인이면 기기 기록을 지우지 않고 [SignOutResult.NOT_SAVED]
     * (안내 문구 "계정에는 남아 있어요" 가 거짓이 되지 않게). 계정을 먼저 지우고 기록을 초기화한다 → 중간에 앱이 꺼져도
     * "로그인된 채 초기 기록" 이 남아 클라우드를 덮어쓰는 일이 없다.
     */
    suspend fun signOut(): SignOutResult = mutex.withLock {
        val account = guarded { auth.account.first() } ?: return@withLock SignOutResult.NOT_SAVED
        if (account.isGoogle && upload(GameConfig.CloudSave.CONFIRM_WAIT_MILLIS) != UploadResult.CONFIRMED) {
            return@withLock SignOutResult.NOT_SAVED
        }
        // 여기부터는 화면을 떠나도(ViewModel 정리) 끝까지 한다 → 계정만 지워지고 기록은 남는 반쪽 상태를 줄인다.
        withContext(NonCancellable) {
            if (guarded { auth.clearAccount() } == null) return@withContext SignOutResult.NOT_SAVED
            pendingMerge = null
            guarded { auth.signOutFirebase() }
            // 초기화가 실패해도(저장 공간 부족 등) 트랜잭션이 롤백돼 기록은 그대로 남고, 계정은 이미 로그아웃이라 시작 화면으로 간다.
            guarded { store.resetToNewUser() }
            SignOutResult.DONE
        }
    }

    // ─── 내부 ───

    private suspend fun recordPlayedAndUpload() {
        guarded { auth.recordPlayed(clock.nowMillis()) }
        mutex.withLock { upload(waitMillis = 0) }
    }

    /** 로그인 중이면 지금 기록을 올린다. [mutex] 안에서 부른다. [waitMillis] 가 0 이면 서버 확인을 기다리지 않는다. */
    private suspend fun upload(waitMillis: Long): UploadResult {
        val account = guarded { auth.account.first() } ?: return UploadResult.FAILED
        val uid = account.uid
        if (!account.isGoogle || uid == null) return UploadResult.NOT_SIGNED_IN
        // Firebase 로그인이 끊겼으면 서버가 거절한다 → 쌓아 두지 않는다.
        if (auth.currentFirebaseUid() != uid) return UploadResult.FAILED
        val snapshot = guarded { store.export() } ?: return UploadResult.FAILED
        return send(uid, snapshot.copy(nickname = account.nickname), waitMillis)
    }

    /**
     * 쓰기를 바로 시작하고(앱 스코프: 기다림을 그만둬도 확인은 계속 기다렸다가 시각을 적는다) [waitMillis] 만큼 확인을 기다린다.
     */
    private suspend fun send(uid: String, snapshot: SaveSnapshot, waitMillis: Long): UploadResult {
        val confirmation = scope.async(start = CoroutineStart.UNDISPATCHED) {
            guarded {
                cloud.save(uid, snapshot)
                auth.recordCloudSave(uid, snapshot.updatedAt)
            } != null
        }
        if (waitMillis <= 0) return UploadResult.PENDING
        return when (withTimeoutOrNull(waitMillis) { confirmation.await() }) {
            null -> UploadResult.PENDING
            true -> UploadResult.CONFIRMED
            false -> UploadResult.FAILED
        }
    }

    /**
     * 결정(D-314): 게임 기록은 기기 것을 올려도 닉네임은 계정([cloudSnapshot])의 것을 지킨다.
     * 닉네임은 게임 기록이 아니라 계정에 딸린 값이라, 기기 기록을 골랐다고 정해 둔 닉네임이 사라지면 안 된다.
     */
    private suspend fun uploadDeviceAndCommit(
        user: CloudUser,
        device: SaveSnapshot,
        cloudSnapshot: SaveSnapshot?,
    ): MergeStep {
        val nickname = NicknameRules.validOrNull(cloudSnapshot?.nickname)
        return when (send(user.uid, device.copy(nickname = nickname), GameConfig.CloudSave.CONFIRM_WAIT_MILLIS)) {
            UploadResult.CONFIRMED -> commit(user, cloudSavedAt = device.updatedAt, restoredFromCloud = false, nickname)
            // 연결이 느려 확인이 늦다: 기기에 쌓여 있어 곧 올라간다. 서버가 받으면 그때 저장 시각을 적는다.
            UploadResult.PENDING -> commit(user, cloudSavedAt = null, restoredFromCloud = false, nickname)
            UploadResult.FAILED, UploadResult.NOT_SIGNED_IN -> MergeStep.Failed
        }
    }

    /** 기록 바꾸기와 계정 확정은 화면을 떠나도 끝까지 한다(기록만 바뀌고 계정은 게스트인 반쪽 상태를 줄인다). */
    private suspend fun importCloudAndCommit(user: CloudUser, cloudSnapshot: SaveSnapshot): MergeStep =
        withContext(NonCancellable) {
            guarded { store.import(cloudSnapshot) } ?: return@withContext MergeStep.Failed
            commit(
                user = user,
                cloudSavedAt = cloudSnapshot.updatedAt,
                restoredFromCloud = true,
                nickname = NicknameRules.validOrNull(cloudSnapshot.nickname),
            )
        }

    private suspend fun commit(
        user: CloudUser,
        cloudSavedAt: Long?,
        restoredFromCloud: Boolean,
        nickname: String?,
    ): MergeStep =
        withContext(NonCancellable) {
            guarded { auth.saveGoogle(user, cloudSavedAt, nickname) } ?: return@withContext MergeStep.Failed
            MergeStep.Done(restoredFromCloud = restoredFromCloud)
        }

    /** 결과가 null 이 아닐 때 쓰는 감싸기. */
    private class Loaded(val snapshot: SaveSnapshot?)

    /**
     * 실패(저장 공간·네트워크·권한 오류)를 null 로 바꾼다. 코루틴 취소는 그대로 던진다.
     * 결정: 클라우드 저장 실패로 앱이 멈추거나 게임이 막히면 안 된다(FN-SYS-003).
     */
    private inline fun <T> guarded(block: () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
