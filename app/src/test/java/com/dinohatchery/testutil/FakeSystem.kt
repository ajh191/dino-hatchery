package com.dinohatchery.testutil

import com.dinohatchery.core.notification.HatchReadyNotificationScheduler
import com.dinohatchery.core.notification.NotificationPermissionChecker
import com.dinohatchery.data.repository.PlayCharacterRepository
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.model.GameSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** DataStore 대신 쓰는 메모리 설정. 음량은 실제 저장소처럼 0~1 로 자른다. */
class FakeSettingsRepository(initial: GameSettings = GameSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    val permissionAskedState = MutableStateFlow(false)

    override val settings: Flow<GameSettings> = state
    override val notificationPermissionAsked: Flow<Boolean> = permissionAskedState

    override suspend fun setBgmEnabled(enabled: Boolean) = state.update { it.copy(bgmEnabled = enabled) }
    override suspend fun setBgmVolume(volume: Float) = state.update { it.copy(bgmVolume = volume.coerceIn(0f, 1f)) }
    override suspend fun setSfxEnabled(enabled: Boolean) = state.update { it.copy(sfxEnabled = enabled) }
    override suspend fun setSfxVolume(volume: Float) = state.update { it.copy(sfxVolume = volume.coerceIn(0f, 1f)) }
    override suspend fun setVibrationEnabled(enabled: Boolean) = state.update { it.copy(vibrationEnabled = enabled) }
    override suspend fun setNotificationEnabled(enabled: Boolean) =
        state.update { it.copy(notificationEnabled = enabled) }

    override suspend fun setNotificationPermissionAsked() {
        permissionAskedState.value = true
    }
}

/** DataStore 대신 쓰는 메모리 플레이 캐릭터 선택. */
class FakePlayCharacterRepository(initial: String? = null) : PlayCharacterRepository {
    val state = MutableStateFlow(initial)
    override val selectedSpeciesId: Flow<String?> = state
    override suspend fun select(speciesId: String) {
        state.value = speciesId
    }
}

/** 예약한 알림을 기록만 한다. [scheduled] = (알 id, 지연 ms). null 이면 예약 없음. */
class FakeHatchReadyScheduler : HatchReadyNotificationScheduler {
    var scheduled: Pair<Long, Long>? = null
        private set
    var cancelCount = 0
        private set

    override fun schedule(eggId: Long, delayMillis: Long) {
        scheduled = eggId to delayMillis
    }

    override fun cancel() {
        scheduled = null
        cancelCount++
    }
}

/** 기기 알림 허락 상태를 직접 정한다. 기본값: Android 13+ 에서 아직 권한을 묻지 않은 상태. */
class FakeNotificationPermissionChecker(
    var canPost: Boolean = false,
    var canRequest: Boolean = true,
) : NotificationPermissionChecker {
    override fun canPostNotifications(): Boolean = canPost
    override fun canRequestPermission(): Boolean = canRequest
}
