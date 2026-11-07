package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.GameSettings
import kotlinx.coroutines.flow.Flow

/** 환경 설정 저장소 (5.1). 음량은 0.0~1.0 으로 잘라서 저장한다. */
interface SettingsRepository {
    val settings: Flow<GameSettings>

    suspend fun setBgmEnabled(enabled: Boolean)
    suspend fun setBgmVolume(volume: Float)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setSfxVolume(volume: Float)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setNotificationEnabled(enabled: Boolean)
}
