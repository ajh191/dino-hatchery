package com.dinohatchery.testutil

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.remote.CloudSaveDataSource
import com.dinohatchery.data.sync.DinosaurSnapshot
import com.dinohatchery.data.sync.EggSnapshot
import com.dinohatchery.data.sync.IncubatorSnapshot
import com.dinohatchery.data.sync.ItemSnapshot
import com.dinohatchery.data.sync.LocalChangeSource
import com.dinohatchery.data.sync.SaveSnapshot
import com.dinohatchery.data.sync.SaveSnapshotStore
import com.dinohatchery.data.sync.WalletSnapshot
import com.dinohatchery.data.sync.toRows
import com.dinohatchery.data.sync.toSnapshot
import com.dinohatchery.domain.model.AccountMode
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.ItemType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** 명세 6절 신규 유저 초기 상태와 같은 사본(골드 1,000 / 다이아 50 / 벨로키랍토르 / 알 2개 / 물약 1개). */
fun newUserSnapshot(now: Long): SaveSnapshot = SaveSnapshot(
    updatedAt = now,
    wallet = WalletSnapshot(gold = GameConfig.NewUser.GOLD, diamond = GameConfig.NewUser.DIAMOND),
    items = ItemType.entries.map { ItemSnapshot(it, GameConfig.NewUser.ITEMS[it] ?: 0) },
    eggs = listOf(
        EggSnapshot(eggId = 1, grade = EggGrade.COMMON, colorVariant = 0, source = EggSource.START, acquiredAt = now),
        EggSnapshot(eggId = 2, grade = EggGrade.COMMON, colorVariant = 0, source = EggSource.START, acquiredAt = now),
    ),
    incubator = IncubatorSnapshot(
        eggId = 2,
        grade = EggGrade.COMMON,
        totalTaps = GameConfig.Egg.REQUIRED_TAPS_COMMON,
        remainingTaps = GameConfig.Egg.REQUIRED_TAPS_COMMON,
        lastSettledAt = now,
    ),
    dinosaurs = listOf(DinosaurSnapshot(GameConfig.NewUser.STARTER_SPECIES_ID, count = 1, firstObtainedAt = now)),
)

/** [this] 에 공룡을 더한 사본(부화시킨 것처럼). */
fun SaveSnapshot.withDinosaurs(vararg speciesIds: String, at: Long = updatedAt): SaveSnapshot =
    copy(dinosaurs = dinosaurs + speciesIds.map { DinosaurSnapshot(it, count = 1, firstObtainedAt = at) })

/**
 * Room 대신 쓰는 메모리 진행 데이터. [export] 는 지금 시각을 updatedAt 으로 붙인다(실제 구현과 같다).
 * [import] 는 실제 구현처럼 Room 행으로 바꿔 넣는다 → 미보유 프로필 공룡을 되돌리는 규칙(D-310)도 그대로 거친다.
 * 넣을 때 알 id 를 새로 매기는 것(D-168)은 Room 연결 테스트(RoomSaveSnapshotStoreTest)에서 확인한다.
 */
class FakeSaveSnapshotStore(private val clock: FakeClock, initial: SaveSnapshot = newUserSnapshot(clock.now)) : SaveSnapshotStore {
    var data: SaveSnapshot = initial
    var importCount = 0
        private set
    var resetCount = 0
        private set

    /** true 면 초기화가 실패한다(저장 공간 부족 등). */
    var failReset = false

    override suspend fun export(): SaveSnapshot = data.copy(updatedAt = clock.nowMillis())

    override suspend fun import(snapshot: SaveSnapshot) {
        data = snapshot.toRows().toSnapshot(updatedAt = snapshot.updatedAt)
        importCount++
    }

    override suspend fun resetToNewUser() {
        check(!failReset) { "초기화 실패(테스트)" }
        data = newUserSnapshot(clock.nowMillis())
        resetCount++
    }
}

/**
 * Firestore 대신 쓰는 메모리 클라우드. users/{uid}/save/main 하나씩.
 * [online] = false 면 읽기는 실패하고, 쓰기는 [goOnline] 할 때까지 서버 확인이 오지 않는다(Firestore 처럼 기기에 쌓임).
 */
class FakeCloudSaveDataSource : CloudSaveDataSource {
    val documents = mutableMapOf<String, SaveSnapshot>()
    var online = true
        private set
    private var connection = CompletableDeferred<Unit>()

    /** true 면 서버가 쓰기를 거절한다(권한 오류 등). */
    var rejectWrites = false

    /** 서버까지 간 쓰기 횟수(쌓여 있다가 나중에 간 것 포함). */
    var saveCount = 0
        private set

    /** 연결을 기다리며 쌓인 쓰기 수. */
    var queuedCount = 0
        private set

    fun goOffline() {
        online = false
        connection = CompletableDeferred()
    }

    fun goOnline() {
        online = true
        connection.complete(Unit)
    }

    override suspend fun load(uid: String): SaveSnapshot? {
        check(online) { "오프라인(테스트)" }
        return documents[uid]
    }

    override suspend fun save(uid: String, snapshot: SaveSnapshot) {
        if (!online) {
            queuedCount++
            connection.await()
            queuedCount--
        }
        check(!rejectWrites) { "권한 없음(테스트)" }
        documents[uid] = snapshot
        saveCount++
    }
}

/** DataStore·Firebase 대신 쓰는 메모리 계정. [firebaseUid] 는 Firebase 에 로그인된 uid. */
class FakeAuthRepository(initial: AccountState = AccountState()) : AuthRepository {
    val state = MutableStateFlow(initial)
    var firebaseUid: String? = initial.uid

    /** 다음 Google 로그인 결과. null = 실패. */
    var nextSignIn: CloudUser? = null

    /** true 면 닉네임 저장이 예외를 던진다(저장 공간 부족 등). */
    var failNicknameSave = false

    /** true 면 게스트 저장이 예외를 던진다(저장 공간 부족 등). */
    var failGuestSave = false

    var signOutFirebaseCount = 0
        private set

    override val account: Flow<AccountState> = state

    override suspend fun signInWithGoogleToken(idToken: String): CloudUser? =
        nextSignIn?.also { firebaseUid = it.uid }

    override fun currentFirebaseUid(): String? = firebaseUid

    override suspend fun saveGuest() = state.update {
        if (failGuestSave) throw IllegalStateException("저장 공간 부족")
        it.copy(
            mode = AccountMode.GUEST,
            uid = null,
            displayName = null,
            nickname = null,
            nicknameAsked = false,
            lastCloudSavedAt = null,
            startScreenDone = true,
        )
    }

    override suspend fun saveNickname(nickname: String): Boolean {
        check(!failNicknameSave) { "닉네임 저장 실패(테스트)" }
        if (state.value.mode != AccountMode.GOOGLE) return false
        state.update { it.copy(nickname = nickname, nicknameAsked = true) }
        return true
    }

    override suspend fun skipNickname() = state.update {
        if (it.mode == AccountMode.GOOGLE) it.copy(nicknameAsked = true) else it
    }

    override suspend fun saveGoogle(user: CloudUser, cloudSavedAt: Long?, nickname: String?) = state.update {
        it.copy(
            mode = AccountMode.GOOGLE,
            uid = user.uid,
            displayName = user.displayName,
            nickname = nickname,
            nicknameAsked = false,
            lastCloudSavedAt = cloudSavedAt,
            startScreenDone = true,
        )
    }

    override suspend fun recordCloudSave(uid: String, savedAt: Long) = state.update {
        if (it.isGoogle && it.uid == uid && (it.lastCloudSavedAt ?: Long.MIN_VALUE) < savedAt) it.copy(lastCloudSavedAt = savedAt) else it
    }

    override suspend fun recordPlayed(at: Long) = state.update { it.copy(lastPlayedAt = at) }

    override fun signOutFirebase() {
        firebaseUid = null
        signOutFirebaseCount++
    }

    override suspend fun clearAccount() {
        state.value = AccountState()
    }

    companion object {
        fun google(uid: String, name: String? = null) = FakeAuthRepository(
            AccountState(mode = AccountMode.GOOGLE, uid = uid, displayName = name, startScreenDone = true),
        )

        fun guest() = FakeAuthRepository(AccountState(mode = AccountMode.GUEST, startScreenDone = true))
    }
}

/** Room 테이블 변화 대신 직접 흘리는 주요 이벤트. */
class FakeLocalChangeSource : LocalChangeSource {
    override val majorChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 64)

    fun change() {
        majorChanges.tryEmit(Unit)
    }
}
