package com.dinohatchery.core.notification

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.ExpeditionDestinations
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "탐험대가 돌아왔어요!" 로컬 알림 (FN-SHOP-003, FN-SYS-002). FCM 없이 기기 안에서만 띄운다.
 *
 * 결정(D-153): 부화 알림과 채널을 나눈다("탐험 알림") → 기기 설정에서 따로 끌 수 있다. 탐험마다 알림 id 가 달라
 * 탐험지 셋이 함께 끝나도 알림이 서로 덮지 않는다. 누르면 앱을 처음 켤 때와 같은 인텐트로 연다(D-126).
 * 문구에는 탐험지 이름만 있다(개인정보·외부 링크 없음, 명세 9절).
 */
@Singleton
class ExpeditionNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val permissionChecker: NotificationPermissionChecker,
) {
    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.notification_channel_expedition_name))
                .setDescription(context.getString(R.string.notification_channel_expedition_desc))
                .build(),
        )
    }

    // 권한은 바로 위에서 확인한다. 그 사이 권한이 거두어지는 경우는 runCatching 으로 막는다.
    @SuppressLint("MissingPermission")
    fun notifyExpeditionDone(expeditionId: Long, destinationId: String) {
        if (!permissionChecker.canPostNotifications()) return
        ensureChannel()
        val destinationName = context.getString(ExpeditionDestinations.nameRes(destinationId))
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_expedition_done_title))
            .setContentText(context.getString(R.string.notification_expedition_done_text, destinationName))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(notificationId(expeditionId), notification) }
    }

    /** 보상을 받으면 남아 있는 알림을 지운다. */
    fun dismiss(expeditionId: Long) {
        runCatching { manager.cancel(notificationId(expeditionId)) }
    }

    private fun notificationId(expeditionId: Long): Int = NOTIFICATION_ID_BASE + (expeditionId % NOTIFICATION_ID_RANGE).toInt()

    private fun openAppIntent(): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val CHANNEL_ID = "expedition_done"

        /** 부화 알림(1001)과 겹치지 않는 범위. */
        const val NOTIFICATION_ID_BASE = 2_000
        const val NOTIFICATION_ID_RANGE = 1_000L
        const val REQUEST_CODE = 1
    }
}
