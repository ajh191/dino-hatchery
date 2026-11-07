package com.dinohatchery.domain.model

import com.dinohatchery.core.config.GameConfig

/** 환경 설정 (명세 5.1, FN-SYS-002). DataStore 에 저장한다. 음량 범위는 0.0~1.0. */
data class GameSettings(
    val bgmEnabled: Boolean = GameConfig.SettingsDefault.BGM_ENABLED,
    val bgmVolume: Float = GameConfig.SettingsDefault.BGM_VOLUME,
    val sfxEnabled: Boolean = GameConfig.SettingsDefault.SFX_ENABLED,
    val sfxVolume: Float = GameConfig.SettingsDefault.SFX_VOLUME,
    val vibrationEnabled: Boolean = GameConfig.SettingsDefault.VIBRATION_ENABLED,
    val notificationEnabled: Boolean = GameConfig.SettingsDefault.NOTIFICATION_ENABLED,
)
