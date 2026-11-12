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
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "알이 깨어날 준비가 됐어요!" 로컬 알림 (FN-MAIN-004, FN-SYS-002). FCM 없이 기기 안에서만 띄운다.
 *
 * 결정: 알림을 누르면 앱을 처음 켤 때와 같은 인텐트로 연다 → 이미 떠 있는 화면이 있으면 그대로 앞으로 온다.
 * 알림 문구에 개인정보·외부 링크가 없다(명세 9절).
 */
@Singleton
class HatchReadyNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val permissionChecker: NotificationPermissionChecker,
) {
    private val manager = NotificationManagerCompat.from(context)

    /** 기기 설정의 알림 목록에 보이도록 앱 시작 때 채널을 만든다. 이미 있으면 이름·설명만 갱신된다. */
    fun ensureChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.notification_channel_hatch_name))
                .setDescription(context.getString(R.string.notification_channel_hatch_desc))
                .build(),
        )
    }

    // 권한은 바로 위에서 확인한다. 그 사이 권한이 거두어지는 경우는 SecurityException 으로 막는다.
    @SuppressLint("MissingPermission")
    fun notifyHatchReady() {
        if (!permissionChecker.canPostNotifications()) return
        ensureChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_hatch_ready_title))
            .setContentText(context.getString(R.string.notification_hatch_ready_text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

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
        const val CHANNEL_ID = "hatch_ready"
        const val NOTIFICATION_ID = 1001
        const val REQUEST_CODE = 0
    }
}
