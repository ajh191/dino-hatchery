package com.dinohatchery.domain.usecase

import com.dinohatchery.core.notification.HatchReadyNotificationScheduler
import com.dinohatchery.core.notification.NotificationPermissionChecker
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.model.IncubatorProgress
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * 자동 망치로 알이 다 깨질 시각에 로컬 알림을 예약한다 (FN-MAIN-004).
 * 자동 망치가 끝날 때까지 다 못 깨거나 알림 설정이 꺼져 있으면 예약을 지운다.
 *
 * 결정: 자동 망치를 쓴 직후와 화면을 떠날 때(ON_STOP) 다시 예약한다 → 그 사이 아이가 두드려 더 일찍 깨지는 시각도 반영된다.
 * 앱 안에서 먼저 부화하면 알림 작업이 확인 단계([CheckHatchReadyUseCase])에서 스스로 그만둔다.
 */
class ScheduleHatchReadyNotificationUseCase @Inject constructor(
    private val scheduler: HatchReadyNotificationScheduler,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(eggId: Long, progress: IncubatorProgress) {
        val completesAt = AutoHammerEngine.completionTimeMillis(progress)
        if (completesAt == null || !settingsRepository.settings.first().notificationEnabled) {
            scheduler.cancel()
        } else {
            scheduler.schedule(eggId, delayMillis = completesAt - clock.nowMillis())
        }
    }
}

/**
 * 예약한 알림을 지금 띄워도 되는지 (알림 작업이 띄우기 직전에 부른다).
 * 알림 설정이 켜져 있고, [eggId] 알이 아직 부화대에 있고, 지금까지의 자동 망치로 다 깨졌을 때만 true.
 */
class CheckHatchReadyUseCase @Inject constructor(
    private val incubatorRepository: IncubatorRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(eggId: Long): Boolean {
        if (!settingsRepository.settings.first().notificationEnabled) return false
        val progress = incubatorRepository.get()?.takeIf { it.eggId == eggId }?.progressSnapshot() ?: return false
        return AutoHammerEngine.settle(progress, clock.nowMillis()).progress.isComplete
    }
}

/**
 * 알림 권한을 지금 물어볼지 (FN-SYS-002: 처음 알림이 필요한 시점에 요청).
 * true 를 돌려주면 화면이 시스템 권한 창을 띄운다. 한 번 true 를 돌려주면 "물어봤다" 고 기록해 다시는 true 가 아니다.
 *
 * 결정: 알림 설정을 끈 아이에게는 묻지 않는다. 이미 거절했으면 다시 묻지 않고, 설정 화면의 알림 스위치를 켤 때만 다시 묻는다.
 */
class ShouldAskNotificationPermissionUseCase @Inject constructor(
    private val permissionChecker: NotificationPermissionChecker,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(): Boolean {
        if (!permissionChecker.canRequestPermission()) return false
        if (!settingsRepository.settings.first().notificationEnabled) return false
        if (settingsRepository.notificationPermissionAsked.first()) return false
        settingsRepository.setNotificationPermissionAsked()
        return true
    }
}
