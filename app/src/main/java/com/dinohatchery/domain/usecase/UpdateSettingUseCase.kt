package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.SettingsRepository
import javax.inject.Inject

/** 환경 설정 한 항목의 변경 (5.1). */
sealed interface SettingChange {
    data class BgmEnabled(val enabled: Boolean) : SettingChange
    data class BgmVolume(val volume: Float) : SettingChange
    data class SfxEnabled(val enabled: Boolean) : SettingChange
    data class SfxVolume(val volume: Float) : SettingChange
    data class VibrationEnabled(val enabled: Boolean) : SettingChange
    data class NotificationEnabled(val enabled: Boolean) : SettingChange
}

/**
 * 환경 설정을 바꾼다 (FN-SYS-002, DataStore). 음량 범위(0.0~1.0) 자르기는 저장소가 한다.
 * 효과음·진동·배경 음악은 설정 Flow 를 구독하므로 저장하는 순간 바로 반영된다.
 */
class UpdateSettingUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(change: SettingChange) {
        when (change) {
            is SettingChange.BgmEnabled -> settingsRepository.setBgmEnabled(change.enabled)
            is SettingChange.BgmVolume -> settingsRepository.setBgmVolume(change.volume)
            is SettingChange.SfxEnabled -> settingsRepository.setSfxEnabled(change.enabled)
            is SettingChange.SfxVolume -> settingsRepository.setSfxVolume(change.volume)
            is SettingChange.VibrationEnabled -> settingsRepository.setVibrationEnabled(change.enabled)
            is SettingChange.NotificationEnabled -> settingsRepository.setNotificationEnabled(change.enabled)
        }
    }
}
