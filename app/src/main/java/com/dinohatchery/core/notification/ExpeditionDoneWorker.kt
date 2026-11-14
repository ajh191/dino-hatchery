package com.dinohatchery.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dinohatchery.domain.usecase.CheckExpeditionDoneUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 탐험이 끝나는 시각에 "탐험대가 돌아왔어요!" 를 띄운다 (FN-SHOP-003).
 * 띄우기 전에 다시 확인한다([CheckExpeditionDoneUseCase]): 알림 설정 켜짐, 아직 보상을 받지 않음, 기기 시간으로 끝남.
 * 결정(D-153): 앱을 보고 있는 중이면 띄우지 않는다(부화 알림 D-125 와 같다). 확인에 실패해도 다시 시도하지 않는다.
 */
@HiltWorker
class ExpeditionDoneWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val checkExpeditionDone: CheckExpeditionDoneUseCase,
    private val notifier: ExpeditionNotifier,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val expeditionId = inputData.getLong(KEY_EXPEDITION_ID, NO_EXPEDITION)
        if (expeditionId == NO_EXPEDITION || isAppInForeground()) return Result.success()
        val done = try {
            checkExpeditionDone(expeditionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (done != null) notifier.notifyExpeditionDone(done.expeditionId, done.destinationId)
        return Result.success()
    }

    private suspend fun isAppInForeground(): Boolean = withContext(Dispatchers.Main.immediate) {
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    }

    companion object {
        const val KEY_EXPEDITION_ID = "expedition_id"
        private const val NO_EXPEDITION = -1L
    }
}
