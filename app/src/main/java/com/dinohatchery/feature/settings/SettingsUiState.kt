package com.dinohatchery.feature.settings

import com.dinohatchery.domain.model.GameSettings

/** 5.1 환경 설정 화면 상태. */
data class SettingsUiState(
    /** null 이면 아직 불러오는 중(스위치를 그리지 않는다 → 기본값이 잠깐 보였다 바뀌는 깜빡임 방지). */
    val settings: GameSettings? = null,
    /** 슬라이더를 끄는 동안의 음량. 손을 떼면 저장한다(끄는 동안 계속 저장하지 않게). */
    val bgmVolumeDraft: Float? = null,
    val sfxVolumeDraft: Float? = null,
    /** 알림 설정은 켜져 있는데 기기에서 알림이 막혀 있다 → 어른에게 부탁하라는 안내. */
    val notificationBlocked: Boolean = false,
) {
    val bgmVolume: Float get() = bgmVolumeDraft ?: settings?.bgmVolume ?: 0f
    val sfxVolume: Float get() = sfxVolumeDraft ?: settings?.sfxVolume ?: 0f
}

/** 화면 → ViewModel. */
sealed interface SettingsUiEvent {
    data class BgmEnabledChanged(val enabled: Boolean) : SettingsUiEvent
    data class BgmVolumeChanged(val volume: Float) : SettingsUiEvent
    data object BgmVolumeChangeFinished : SettingsUiEvent
    data class SfxEnabledChanged(val enabled: Boolean) : SettingsUiEvent
    data class SfxVolumeChanged(val volume: Float) : SettingsUiEvent
    data object SfxVolumeChangeFinished : SettingsUiEvent
    data class VibrationEnabledChanged(val enabled: Boolean) : SettingsUiEvent
    data class NotificationEnabledChanged(val enabled: Boolean) : SettingsUiEvent

    /** 화면이 다시 보였다(ON_RESUME) → 기기 설정에서 알림을 켜고 돌아왔는지 다시 확인한다. */
    data object ScreenResumed : SettingsUiEvent

    /** 시스템 권한 창이 닫혔다. */
    data object PermissionResult : SettingsUiEvent
}
