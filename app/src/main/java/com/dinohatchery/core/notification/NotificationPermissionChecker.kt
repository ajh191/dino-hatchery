package com.dinohatchery.core.notification

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 기기의 알림 허락 상태 (FN-SYS-002). 도메인·ViewModel 이 Android 버전·권한 API 를 모르게 감싼다. */
interface NotificationPermissionChecker {
    /** 지금 알림을 띄울 수 있는지(기기 설정에서 앱 알림이 켜져 있고, Android 13+ 면 권한도 있음). */
    fun canPostNotifications(): Boolean

    /** 시스템 권한 창으로 물어볼 수 있는지(Android 13+ 이고 아직 권한이 없음). */
    fun canRequestPermission(): Boolean
}

class AndroidNotificationPermissionChecker @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : NotificationPermissionChecker {

    override fun canPostNotifications(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() && !canRequestPermission()

    override fun canRequestPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
}
