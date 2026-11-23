package com.dinohatchery.feature.settings

import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.GameSettings
import com.dinohatchery.domain.usecase.UpdateSettingUseCase
import com.dinohatchery.testutil.FakeNotificationPermissionChecker
import com.dinohatchery.testutil.FakeSettingsRepository
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** FN-SYS-002 설정 화면: BGM·효과음 ON/OFF·음량, 진동, 알림 (DataStore), SoundManager 연동, 알림 권한. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val sound = FakeSoundManager()
    private val permission = FakeNotificationPermissionChecker(canPost = true, canRequest = false)

    private fun newViewModel() = SettingsViewModel(
        settingsRepository = settings,
        updateSetting = UpdateSettingUseCase(settings),
        permissionChecker = permission,
        soundManager = sound,
    )

    private class Collected(var permissionRequests: Int = 0)

    private fun TestScope.subscribe(vm: SettingsViewModel): Collected {
        val collected = Collected()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) { vm.uiState.collect {} }
        backgroundScope.launch(dispatcher) { vm.permissionRequests.collect { collected.permissionRequests++ } }
        return collected
    }

    @Test
    fun `기본값은 전부 켜짐이고 음량은 BGM 60퍼센트, 효과음 80퍼센트다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(GameSettings(), state.settings)
        assertTrue(state.settings!!.bgmEnabled && state.settings!!.sfxEnabled)
        assertTrue(state.settings!!.vibrationEnabled && state.settings!!.notificationEnabled)
        assertEquals(0.6f, state.bgmVolume, 0f)
        assertEquals(0.8f, state.settings!!.sfxVolume, 0f)
        assertFalse(state.notificationBlocked)
    }

    @Test
    fun `스위치를 바꾸면 바로 저장된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(SettingsUiEvent.BgmEnabledChanged(false))
        vm.onEvent(SettingsUiEvent.SfxEnabledChanged(false))
        vm.onEvent(SettingsUiEvent.VibrationEnabledChanged(false))
        vm.onEvent(SettingsUiEvent.NotificationEnabledChanged(false))

        assertEquals(
            GameSettings(bgmEnabled = false, sfxEnabled = false, vibrationEnabled = false, notificationEnabled = false),
            settings.state.value,
        )
        assertEquals(settings.state.value, vm.uiState.value.settings)
    }

    @Test
    fun `음량 슬라이더는 끄는 동안 화면에만 보이고 손을 떼면 한 번 저장한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(SettingsUiEvent.BgmVolumeChanged(0.4f))
        vm.onEvent(SettingsUiEvent.BgmVolumeChanged(0.3f))
        assertEquals(0.3f, vm.uiState.value.bgmVolume, 0f)
        assertEquals(0.6f, settings.state.value.bgmVolume, 0f) // 아직 저장 전

        vm.onEvent(SettingsUiEvent.BgmVolumeChangeFinished)

        assertEquals(0.3f, settings.state.value.bgmVolume, 0f)
        assertNull(vm.uiState.value.bgmVolumeDraft)
        assertEquals(0.3f, vm.uiState.value.bgmVolume, 0f)
    }

    @Test
    fun `효과음 음량을 바꾸면 새 음량으로 한 번 들려준다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(SettingsUiEvent.SfxVolumeChanged(0.2f))
        vm.onEvent(SettingsUiEvent.SfxVolumeChangeFinished)

        assertEquals(listOf(SoundKey.UI_TAP to 0.2f), sound.previewed)
        assertEquals(0.2f, settings.state.value.sfxVolume, 0f)
    }

    @Test
    fun `효과음이 꺼져 있으면 음량을 바꿔도 소리를 내지 않는다`() = runTest {
        settings.state.value = GameSettings(sfxEnabled = false)
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(SettingsUiEvent.SfxVolumeChanged(0.2f))
        vm.onEvent(SettingsUiEvent.SfxVolumeChangeFinished)

        assertTrue(sound.previewed.isEmpty())
    }

    @Test
    fun `알림을 켤 때 Android 13 이상에서 권한이 없으면 권한을 묻는다`() = runTest {
        settings.state.value = GameSettings(notificationEnabled = false)
        permission.canPost = false
        permission.canRequest = true
        val vm = newViewModel()
        val collected = subscribe(vm)

        vm.onEvent(SettingsUiEvent.NotificationEnabledChanged(true))

        assertTrue(settings.state.value.notificationEnabled)
        assertEquals(1, collected.permissionRequests)
        assertTrue(vm.uiState.value.notificationBlocked)

        // 허락하고 돌아오면 안내가 사라진다.
        permission.canPost = true
        permission.canRequest = false
        vm.onEvent(SettingsUiEvent.PermissionResult)
        assertFalse(vm.uiState.value.notificationBlocked)
    }

    @Test
    fun `기기 설정에서 알림이 막혀 있으면 어른에게 부탁하라는 안내를 보여 준다`() = runTest {
        permission.canPost = false
        permission.canRequest = false // Android 12 이하이거나 기기 설정에서 껐음
        val vm = newViewModel()
        val collected = subscribe(vm)

        assertTrue(vm.uiState.value.notificationBlocked)
        assertEquals(0, collected.permissionRequests)

        vm.onEvent(SettingsUiEvent.NotificationEnabledChanged(false))
        assertFalse(vm.uiState.value.notificationBlocked) // 알림을 끄면 안내도 필요 없다
    }
}
