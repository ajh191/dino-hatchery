package com.dinohatchery.data.repository

import com.dinohatchery.data.local.datastore.SettingsDataStore
import com.dinohatchery.domain.model.GameSettings
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DataStoreSettingsRepository @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
) : SettingsRepository {
    override val settings: Flow<GameSettings> = settingsDataStore.settings
    override val notificationPermissionAsked: Flow<Boolean> = settingsDataStore.notificationPermissionAsked

    override suspend fun setBgmEnabled(enabled: Boolean) = settingsDataStore.setBgmEnabled(enabled)
    override suspend fun setBgmVolume(volume: Float) = settingsDataStore.setBgmVolume(volume)
    override suspend fun setSfxEnabled(enabled: Boolean) = settingsDataStore.setSfxEnabled(enabled)
    override suspend fun setSfxVolume(volume: Float) = settingsDataStore.setSfxVolume(volume)
    override suspend fun setVibrationEnabled(enabled: Boolean) = settingsDataStore.setVibrationEnabled(enabled)
    override suspend fun setNotificationEnabled(enabled: Boolean) = settingsDataStore.setNotificationEnabled(enabled)
    override suspend fun setNotificationPermissionAsked() = settingsDataStore.setNotificationPermissionAsked()
}
