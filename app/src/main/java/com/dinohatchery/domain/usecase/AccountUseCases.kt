package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.notification.HatchReadyNotificationScheduler
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.repository.PlayCharacterRepository
import com.dinohatchery.data.sync.MergeStep
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.data.sync.SignOutResult
import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.data.sync.UploadResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** 0.1 [게스트로 시작하기] (FN-SYS-003): 기록은 이 기기에만. 다음 실행부터 시작 화면 없이 메인으로. */
class ContinueAsGuestUseCase @Inject constructor(
    private val auth: AuthRepository,
) {
    suspend operator fun invoke() = auth.saveGuest()
}

/**
 * Google 로그인 → 클라우드 기록 확인·병합 → 계정 확정 (FN-SYS-003·004).
 * 시작 화면(0.1)과 설정의 [Google 계정 연결하기](5.2, 게스트 → 계정 연결)가 함께 쓴다.
 *
 * 결정(D-174): 계정 연결도 로그인과 같은 병합 규칙을 따른다 → 처음 쓰는 계정이면 지금까지의 기기 기록이 그대로 올라가고(진행 유지),
 * 계정에 이미 기록이 있으면 아이에게 고르게 한다(말없이 덮어쓰지 않는다).
 * 로그인이 안 되거나(취소·네트워크·설정 오류) 고르기를 그만두면 Firebase 로그인을 끊고 원래 상태 그대로 둔다
 * → 로그인 문제가 게임 진행을 막지 않는다.
 */
class SignInWithGoogleUseCase @Inject constructor(
    private val auth: AuthRepository,
    private val syncManager: SyncManager,
    private val rescheduleExpeditionNotifications: RescheduleExpeditionNotificationsUseCase,
) {
    suspend operator fun invoke(idToken: String): MergeStep {
        val user = withTimeoutOrNull(GameConfig.CloudSave.SIGN_IN_TIMEOUT_MILLIS) { auth.signInWithGoogleToken(idToken) }
        if (user == null) {
            auth.signOutFirebase()
            return MergeStep.Failed
        }
        return finish(syncManager.beginMerge(user))
    }

    /** "어떤 기록으로 이어서 할까요?" 에서 골랐다. */
    suspend fun chooseSave(choice: SaveChoice): MergeStep = finish(syncManager.resolveMerge(choice))

    /** 고르기를 그만뒀다(다음에 할게요). */
    suspend fun cancel() {
        syncManager.cancelMerge()
        auth.signOutFirebase()
    }

    private suspend fun finish(step: MergeStep): MergeStep {
        when (step) {
            is MergeStep.Done -> if (step.restoredFromCloud) {
                // 알림 예약은 기기에만 있다 → 내려받은 기록의 진행 중인 탐험을 다시 예약한다(D-153). 실패해도 로그인은 끝났다.
                try {
                    rescheduleExpeditionNotifications()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 무시: 알림은 덤이다. 다음에 앱을 켤 때 다시 맞춘다.
                }
            }
            MergeStep.Failed -> auth.signOutFirebase()
            is MergeStep.NeedsChoice -> Unit
        }
        return step
    }
}

/** 5.2 [지금 저장하기]. */
class SaveNowUseCase @Inject constructor(
    private val syncManager: SyncManager,
) {
    suspend operator fun invoke(): UploadResult = syncManager.saveNow()
}

/**
 * 5.2 [로그아웃] (FN-SYS-003): 마지막 클라우드 저장 → 계정 지우기 → 로컬 DB 초기화(신규 유저 상태) → 시작 화면.
 * 지운 기록에 딸린 것(부화 알림 예약, 고른 미니게임 캐릭터)도 함께 지운다. 탐험 알림은 기록 id 가 없어져 저절로 울리지 않는다.
 */
class SignOutUseCase @Inject constructor(
    private val syncManager: SyncManager,
    private val hatchReadyScheduler: HatchReadyNotificationScheduler,
    private val playCharacterRepository: PlayCharacterRepository,
) {
    suspend operator fun invoke(): SignOutResult {
        val result = syncManager.signOut()
        if (result == SignOutResult.DONE) {
            ignoreFailure { hatchReadyScheduler.cancel() }
            ignoreFailure { playCharacterRepository.clear() }
        }
        return result
    }

    private inline fun ignoreFailure(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 무시: 기록은 이미 지웠다. 남은 예약은 울릴 때 알이 없어 그냥 끝난다.
        }
    }
}
