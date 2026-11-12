package com.dinohatchery.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.notification.NotificationPermissionChecker
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.model.GameSettings
import com.dinohatchery.domain.usecase.SettingChange
import com.dinohatchery.domain.usecase.UpdateSettingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 5.1 환경 설정 (FN-SYS-002): BGM·효과음 ON/OFF·음량, 진동, 알림. DataStore 에 저장한다.
 * 효과음·진동·배경 음악은 설정 Flow 를 구독하므로 저장하는 순간 게임 전체에 반영된다.
 *
 * - 결정: 음량 슬라이더는 끄는 동안 화면에만 반영하고 손을 뗄 때 한 번 저장한다. 효과음은 그때 새 음량으로 한 번 들려준다.
 * - 결정: 알림을 켤 때 Android 13+ 권한이 없으면 시스템 권한 창을 띄운다. 그래도 막혀 있으면
 *   "어른에게 기기 설정에서 켜 달라고 해 보세요" 안내만 한다(기기 설정 화면으로 바로 보내지 않는다 — 앱 밖은 어른 영역).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val updateSetting: UpdateSettingUseCase,
    private val permissionChecker: NotificationPermissionChecker,
    private val soundManager: SoundManager,
) : ViewModel() {

    private data class Drafts(
        val bgmVolume: Float? = null,
        val sfxVolume: Float? = null,
        val canPostNotifications: Boolean = true,
    )

    private val drafts = MutableStateFlow(Drafts(canPostNotifications = permissionChecker.canPostNotifications()))

    /** 최신 저장값. 손을 뗄 때 비교·미리 듣기에 쓴다. */
    private val settings: StateFlow<GameSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    private val _permissionRequests = Channel<Unit>(Channel.CONFLATED)

    /** 알림 권한 창을 띄워 달라는 요청. */
    val permissionRequests: Flow<Unit> = _permissionRequests.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(settings, drafts) { s, d ->
        SettingsUiState(
            settings = s,
            bgmVolumeDraft = d.bgmVolume,
            sfxVolumeDraft = d.sfxVolume,
            notificationBlocked = s?.notificationEnabled == true && !d.canPostNotifications,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SettingsUiState(),
    )

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.BgmEnabledChanged -> save(SettingChange.BgmEnabled(event.enabled))
            is SettingsUiEvent.BgmVolumeChanged -> drafts.update { it.copy(bgmVolume = event.volume) }
            SettingsUiEvent.BgmVolumeChangeFinished -> commitBgmVolume()
            is SettingsUiEvent.SfxEnabledChanged -> {
                save(SettingChange.SfxEnabled(event.enabled))
                // 켜는 순간 지금 음량으로 한 번 들려준다.
                if (event.enabled) settings.value?.let { soundManager.preview(SoundEffect.Tap, it.sfxVolume) }
            }
            is SettingsUiEvent.SfxVolumeChanged -> drafts.update { it.copy(sfxVolume = event.volume) }
            SettingsUiEvent.SfxVolumeChangeFinished -> commitSfxVolume()
            is SettingsUiEvent.VibrationEnabledChanged -> save(SettingChange.VibrationEnabled(event.enabled))
            is SettingsUiEvent.NotificationEnabledChanged -> onNotificationChanged(event.enabled)
            SettingsUiEvent.ScreenResumed, SettingsUiEvent.PermissionResult -> refreshPermission()
        }
    }

    private fun commitBgmVolume() {
        val volume = drafts.value.bgmVolume ?: return
        viewModelScope.launch {
            runCatching { updateSetting(SettingChange.BgmVolume(volume)) }
            drafts.update { it.copy(bgmVolume = null) }
        }
    }

    private fun commitSfxVolume() {
        val volume = drafts.value.sfxVolume ?: return
        if (settings.value?.sfxEnabled == true) soundManager.preview(SoundEffect.Tap, volume)
        viewModelScope.launch {
            runCatching { updateSetting(SettingChange.SfxVolume(volume)) }
            drafts.update { it.copy(sfxVolume = null) }
        }
    }

    private fun onNotificationChanged(enabled: Boolean) {
        save(SettingChange.NotificationEnabled(enabled))
        if (enabled && permissionChecker.canRequestPermission()) {
            _permissionRequests.trySend(Unit)
        }
        refreshPermission()
    }

    private fun refreshPermission() {
        drafts.update { it.copy(canPostNotifications = permissionChecker.canPostNotifications()) }
    }

    private fun save(change: SettingChange) {
        // 저장 실패(저장 공간 부족 등)로 설정 화면을 멈추지 않는다. 스위치는 저장된 값을 따라 그대로 남는다.
        viewModelScope.launch { runCatching { updateSetting(change) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
