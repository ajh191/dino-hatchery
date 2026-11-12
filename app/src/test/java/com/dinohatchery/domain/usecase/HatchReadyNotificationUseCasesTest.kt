package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.GameSettings
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.IncubatorProgress
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHatchReadyScheduler
import com.dinohatchery.testutil.FakeNotificationPermissionChecker
import com.dinohatchery.testutil.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-MAIN-004 부화 완료 알림 예약·확인, FN-SYS-002 알림 권한은 처음 필요할 때 한 번. */
class HatchReadyNotificationUseCasesTest {

    private val data = FakeGameData().seedNewUser()
    private val clock = data.clock
    private val settings = FakeSettingsRepository()
    private val scheduler = FakeHatchReadyScheduler()
    private val schedule = ScheduleHatchReadyNotificationUseCase(scheduler, settings, clock)
    private val checkReady = CheckHatchReadyUseCase(data.incubatorRepository, settings, clock)

    private fun hammerProgress(remaining: Int, total: Int = 500) = IncubatorProgress(
        progress = HatchProgress(totalTaps = total, remainingTaps = remaining),
        autoHammer = AutoHammerEngine.windowStartingAt(clock.nowMillis()),
        settledAt = clock.nowMillis(),
    )

    @Test
    fun `자동 망치로 다 깨질 시각에 알림을 예약한다`() = runTest {
        schedule(eggId = 7L, progress = hammerProgress(remaining = 150))

        assertEquals(7L to 30_000L, scheduler.scheduled) // 150탭 = 30초
    }

    @Test
    fun `자동 망치로 다 못 깨면 예약하지 않는다`() = runTest {
        schedule(eggId = 7L, progress = hammerProgress(remaining = 450))

        assertNull(scheduler.scheduled)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun `알림 설정을 끄면 예약하지 않는다`() = runTest {
        settings.state.value = GameSettings(notificationEnabled = false)

        schedule(eggId = 7L, progress = hammerProgress(remaining = 150))

        assertNull(scheduler.scheduled)
    }

    @Test
    fun `예약 시각에 그 알이 자동 망치로 다 깨졌으면 알림을 띄운다`() = runTest {
        val egg = data.addEggNow(EggGrade.RARE)
        data.putOnIncubator(egg, remainingTaps = 150)
        data.incubatorState.value = data.incubatorState.value!!.withProgress(hammerProgress(remaining = 150))

        clock.advance(29_000)
        assertFalse(checkReady(egg.eggId)) // 145탭: 아직

        clock.advance(1_000)
        assertTrue(checkReady(egg.eggId))
    }

    @Test
    fun `이미 앱에서 부화했거나 알림 설정이 꺼져 있으면 띄우지 않는다`() = runTest {
        val egg = data.addEggNow(EggGrade.RARE)
        data.putOnIncubator(egg, remainingTaps = 0)
        assertTrue(checkReady(egg.eggId))

        assertFalse(checkReady(eggId = 999L)) // 부화대에 다른 알

        settings.state.value = GameSettings(notificationEnabled = false)
        assertFalse(checkReady(egg.eggId))
    }

    @Test
    fun `알림 권한은 처음 필요할 때 한 번만 묻는다`() = runTest {
        val ask = ShouldAskNotificationPermissionUseCase(FakeNotificationPermissionChecker(), settings)

        assertTrue(ask())
        assertFalse(ask())
        assertTrue(settings.permissionAskedState.value)
    }

    @Test
    fun `권한이 이미 있거나 Android 12 이하거나 알림을 꺼 두었으면 묻지 않는다`() = runTest {
        val noRequest = FakeNotificationPermissionChecker(canPost = true, canRequest = false)
        assertFalse(ShouldAskNotificationPermissionUseCase(noRequest, settings)())

        settings.state.value = GameSettings(notificationEnabled = false)
        assertFalse(ShouldAskNotificationPermissionUseCase(FakeNotificationPermissionChecker(), settings)())
        assertFalse(settings.permissionAskedState.value) // 묻지 않았으니 기록도 하지 않는다
    }
}
