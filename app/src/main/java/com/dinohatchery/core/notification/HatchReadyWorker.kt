package com.dinohatchery.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dinohatchery.domain.usecase.CheckHatchReadyUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 예약한 시각에 "알이 깨어날 준비가 됐어요!" 를 띄운다 (FN-MAIN-004).
 *
 * 띄우기 전에 다시 확인한다: 알림 설정이 켜져 있고, 그 알이 아직 부화대에 있고, 자동 망치로 다 깨졌는지
 * ([CheckHatchReadyUseCase]). 결정: 앱을 보고 있는 중이면 띄우지 않는다(부화장이 바로 부화 연출을 보여 준다).
 * 확인에 실패해도 다시 시도하지 않는다(알림 하나 때문에 배터리를 쓰지 않게).
 */
@HiltWorker
class HatchReadyWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val checkHatchReady: CheckHatchReadyUseCase,
    private val notifier: HatchReadyNotifier,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val eggId = inputData.getLong(KEY_EGG_ID, NO_EGG)
        if (eggId == NO_EGG || isAppInForeground()) return Result.success()
        val ready = try {
            checkHatchReady(eggId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        if (ready) notifier.notifyHatchReady()
        return Result.success()
    }

    private suspend fun isAppInForeground(): Boolean = withContext(Dispatchers.Main.immediate) {
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    }

    companion object {
        const val KEY_EGG_ID = "egg_id"
        private const val NO_EGG = -1L
    }
}
