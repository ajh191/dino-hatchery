package com.dinohatchery.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.domain.usecase.RescheduleExpeditionNotificationsUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 기기 시간이 바뀌면(ACTION_TIME_CHANGED) 탐험 완료 알림을 기기 시간 기준으로 다시 예약한다 (FN-SHOP-003, D-153).
 *
 * 탐험은 기기 시간으로 끝나지만 WorkManager 지연은 기기가 켜진 뒤 흐른 시간으로 센다. 그래서 기기 시간을 앞으로 돌리면
 * 탐험은 이미 끝났는데 알림은 원래 지연만큼 늦게 온다 → 시간이 바뀔 때마다 끝나는 시각으로 다시 맞춘다.
 * TIME_SET 은 Android 8+ 에서도 매니페스트 리시버로 받을 수 있는 시스템 방송이다(WorkManager 도 같은 방식).
 *
 * 결정: @AndroidEntryPoint 리시버는 추상 메서드 super.onReceive 를 불러야 해서 Kotlin 에서 컴파일되지 않는다
 * → Hilt EntryPoint 로 꺼내 쓴다.
 */
class TimeChangeReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun rescheduleExpeditionNotifications(): RescheduleExpeditionNotificationsUseCase

        @ApplicationScope
        fun applicationScope(): CoroutineScope
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIME_CHANGED) return
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
        val pending = goAsync()
        deps.applicationScope().launch {
            try {
                deps.rescheduleExpeditionNotifications()(includeFinished = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "탐험 알림 다시 예약 실패", e)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "TimeChangeReceiver"
    }
}
