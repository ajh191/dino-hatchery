package com.dinohatchery.core.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** 탐험 완료 알림 예약 (FN-SHOP-003). 탐험마다 예약이 하나씩 있다(같은 탐험을 다시 예약하면 바뀜). */
interface ExpeditionNotificationScheduler {
    fun schedule(expeditionId: Long, delayMillis: Long)

    /** 예약을 지우고, 이미 떠 있는 알림도 지운다(보상을 받았을 때). */
    fun cancel(expeditionId: Long)
}

/**
 * WorkManager 구현 (자동 망치 알림 D-125 와 같은 방식: 정확한 알람 권한 없이 지연 작업).
 * 결정(D-153): 지연은 기기가 켜진 뒤 흐른 시간으로 센다. 기기 시간을 바꾸면 [TimeChangeReceiver] 가 끝나는 시각(기기 시간)으로
 * 다시 예약한다 → 시간을 앞으로 돌려도 곧 알림이 온다.
 */
class WorkManagerExpeditionNotificationScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val notifier: ExpeditionNotifier,
) : ExpeditionNotificationScheduler {

    override fun schedule(expeditionId: Long, delayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<ExpeditionDoneWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ExpeditionDoneWorker.KEY_EXPEDITION_ID to expeditionId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(expeditionId), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(expeditionId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(expeditionId))
        notifier.dismiss(expeditionId)
    }

    private fun workName(expeditionId: Long) = "$WORK_NAME_PREFIX$expeditionId"

    private companion object {
        const val WORK_NAME_PREFIX = "expedition_done_"
    }
}
