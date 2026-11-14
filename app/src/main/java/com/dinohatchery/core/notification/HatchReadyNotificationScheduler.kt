package com.dinohatchery.core.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** 자동 망치 부화 완료 알림 예약 (FN-MAIN-004). 부화대는 하나라 예약도 하나만 있다(새로 예약하면 바뀜). */
interface HatchReadyNotificationScheduler {
    fun schedule(eggId: Long, delayMillis: Long)
    fun cancel()
}

/**
 * WorkManager 구현. 결정: 정확한 알람(SCHEDULE_EXACT_ALARM 권한) 대신 WorkManager 지연 작업을 쓴다 →
 * 절전 상태에서는 몇 분 늦게 올 수 있지만 특별한 권한이 필요 없고 재부팅 뒤에도 다시 예약된다.
 */
class WorkManagerHatchReadyNotificationScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : HatchReadyNotificationScheduler {

    override fun schedule(eggId: Long, delayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<HatchReadyWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(HatchReadyWorker.KEY_EGG_ID to eggId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "hatch_ready_notification"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {
    @Binds
    abstract fun bindScheduler(impl: WorkManagerHatchReadyNotificationScheduler): HatchReadyNotificationScheduler

    @Binds
    abstract fun bindPermissionChecker(impl: AndroidNotificationPermissionChecker): NotificationPermissionChecker

    @Binds
    abstract fun bindExpeditionScheduler(impl: WorkManagerExpeditionNotificationScheduler): ExpeditionNotificationScheduler
}
