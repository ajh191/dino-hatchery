package com.dinohatchery.feature.hatchery

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FakeHatchReadyScheduler
import com.dinohatchery.testutil.FakeNotificationPermissionChecker
import com.dinohatchery.testutil.FakeSettingsRepository
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newHatcheryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * FN-MAIN-004 가속 아이템을 부화장 화면 수준에서 확인한다.
 * 완료 기준: 자동 망치 사용 후 앱을 끄고 30초 뒤 다시 켜면 약 150탭이 차감되어 있음.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HatcheryBoostItemTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 부화대 = 일반 알(eggId 1, 100탭), 물약 1개
    private val clock = data.clock
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher, clock)
    private val sound = sounds.sound
    private val haptic = FakeHapticManager()
    private val settings = FakeSettingsRepository()
    private val scheduler = FakeHatchReadyScheduler()
    private val permission = FakeNotificationPermissionChecker()

    private fun newViewModel() = newHatcheryViewModel(
        data = data,
        applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
        gameEventBus = sounds.bus,
        haptic = haptic,
        settings = settings,
        scheduler = scheduler,
        permissionChecker = permission,
    )

    private class Collected(val effects: MutableList<HatcheryEffect> = mutableListOf(), var permissionRequests: Int = 0)

    /** uiState·연출·권한 요청을 구독한다(화면이 보이는 상태). */
    private fun TestScope.subscribe(vm: HatcheryViewModel): Collected {
        val collected = Collected()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) { vm.uiState.collect {} }
        backgroundScope.launch(dispatcher) { vm.effects.collect { collected.effects += it } }
        backgroundScope.launch(dispatcher) { vm.permissionRequests.collect { collected.permissionRequests++ } }
        return collected
    }

    /** 화면이 켜진 채로 [millis] 가 흐른다: 가짜 시계와 가상 시간을 0.2초씩 함께 움직인다. */
    private fun TestScope.passForeground(millis: Long) {
        var left = millis
        while (left > 0) {
            val step = minOf(GameConfig.Accelerator.AUTO_HAMMER_TICK_MILLIS, left)
            clock.advance(step)
            advanceTimeBy(step)
            runCurrent()
            left -= step
        }
    }

    private fun putRareEgg(remaining: Int = 500): Long {
        val egg = data.addEggNow(EggGrade.RARE)
        data.putOnIncubator(egg, remaining)
        return egg.eggId
    }

    private fun give(type: ItemType, n: Int) {
        data.itemsState.value = data.itemsState.value + (type to n)
    }

    private fun HatcheryViewModel.use(type: ItemType) {
        onEvent(HatcheryUiEvent.ItemClicked(type))
        onEvent(HatcheryUiEvent.ConfirmUseItem)
    }

    private fun HatcheryViewModel.tap() = onEvent(HatcheryUiEvent.EggTapped(x = 10f, y = 10f))

    private val HatcheryViewModel.shownRemaining get() = uiState.value.incubatorEgg!!.remainingTaps
    private val dbRemaining get() = data.incubatorState.value!!.remainingTaps
    private fun count(type: ItemType) = data.itemsState.value.getValue(type)

    // ─── 버튼 · 팝업 ───

    @Test
    fun `가속 도구 슬롯은 세 아이템의 보유 수량을 보여 준다`() = runTest {
        give(ItemType.HATCH_HAMMER, 3)
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(0, state.itemCount(ItemType.AUTO_HAMMER))
        assertEquals(1, state.itemCount(ItemType.POTION))
        assertEquals(3, state.itemCount(ItemType.HATCH_HAMMER))
        assertTrue(state.canUseItems)
    }

    @Test
    fun `수량이 0 인 아이템을 누르면 상점에서 구매할까요 팝업이 뜬다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(HatcheryUiEvent.ItemClicked(ItemType.AUTO_HAMMER))
        assertEquals(HatcheryDialog.NoItem(ItemType.AUTO_HAMMER), vm.uiState.value.dialog)

        vm.onEvent(HatcheryUiEvent.DismissDialog)
        vm.onEvent(HatcheryUiEvent.ItemClicked(ItemType.HATCH_HAMMER)) // 팔지 않는 아이템 → 화면이 미니게임으로 안내
        assertEquals(HatcheryDialog.NoItem(ItemType.HATCH_HAMMER), vm.uiState.value.dialog)
    }

    @Test
    fun `아이템이 있으면 확인 팝업에 줄어들 탭 수를 보여 주고 쓸래요를 눌러야 쓴다`() = runTest {
        val vm = newViewModel()
        val collected = subscribe(vm)

        vm.onEvent(HatcheryUiEvent.ItemClicked(ItemType.POTION))
        assertEquals(HatcheryDialog.ConfirmUseItem(ItemType.POTION), vm.uiState.value.dialog)
        assertEquals(30, vm.uiState.value.confirmItemTaps)
        assertEquals(1, count(ItemType.POTION)) // 아직 안 썼다

        vm.onEvent(HatcheryUiEvent.ConfirmUseItem)

        assertNull(vm.uiState.value.dialog)
        assertEquals(70, vm.shownRemaining)
        assertEquals(70, dbRemaining)
        assertEquals(0, count(ItemType.POTION))
        assertTrue(HatcheryEffect.BoostApplied in collected.effects)
        assertTrue(SoundKey.ITEM_POTION in sound.played)
    }

    @Test
    fun `물약은 아직 저장하지 않은 메모리 탭까지 반영해서 계산한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        repeat(10) { vm.tap() } // 90, 디바운스 저장 전
        assertEquals(100, dbRemaining)

        vm.use(ItemType.POTION)

        assertEquals(63, vm.shownRemaining) // 90 − 27
        assertEquals(63, dbRemaining)
    }

    @Test
    fun `팝업이 떠 있는 동안 수량이 0 이 되면 상점 안내로 바뀐다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(HatcheryUiEvent.ItemClicked(ItemType.POTION))
        give(ItemType.POTION, 0)

        vm.onEvent(HatcheryUiEvent.ConfirmUseItem)

        assertEquals(HatcheryDialog.NoItem(ItemType.POTION), vm.uiState.value.dialog)
        assertEquals(100, vm.shownRemaining)
    }

    @Test
    fun `부화 망치로 다 깨면 바로 부화한다`() = runTest {
        give(ItemType.HATCH_HAMMER, 1)
        val vm = newViewModel()
        subscribe(vm)

        vm.use(ItemType.HATCH_HAMMER)

        assertNotNull(vm.uiState.value.hatchResult)
        assertEquals(0, count(ItemType.HATCH_HAMMER))
    }

    // ─── 자동 망치 ───

    @Test
    fun `자동 망치는 화면이 켜져 있으면 1초에 5번 두드리고 남은 초가 줄어든다`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        val collected = subscribe(vm)
        vm.onEvent(HatcheryUiEvent.ScreenStarted)

        vm.use(ItemType.AUTO_HAMMER)
        assertEquals(60, vm.uiState.value.incubatorEgg!!.autoHammerSecondsLeft)
        val hitsBefore = collected.effects.count { it is HatcheryEffect.AutoHammerHit }

        passForeground(1_000)

        assertEquals(495, vm.shownRemaining)
        assertEquals(59, vm.uiState.value.incubatorEgg!!.autoHammerSecondsLeft)
        assertEquals(5, collected.effects.count { it is HatcheryEffect.AutoHammerHit } - hitsBefore)
        // 자동 망치: 켤 때 한 번 크게, 작동 중에는 작은 소리로 간격(0.4초)을 두고 반복. 두드리기 소리·진동은 없다.
        val hammer = sound.plays.filter { it.key == SoundKey.ITEM_AUTO_HAMMER }
        assertEquals(1, hammer.count { it.volume == 1f })
        val loop = hammer.filter { it.volume < 1f }
        assertTrue("반복 ${loop.size}번", loop.size in 2..3)
        assertTrue(SoundKey.EGG_TAP !in sound.played)
        assertTrue(haptic.performed.isEmpty())

        vm.onEvent(HatcheryUiEvent.ScreenStopped)
    }

    @Test
    fun `자동 망치와 아이 탭은 따로 더해진다 - 아이 탭 제한과 별개`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(HatcheryUiEvent.ScreenStarted)
        vm.use(ItemType.AUTO_HAMMER)

        repeat(5) {
            repeat(2) { vm.tap() } // 1초에 10번(아이 탭 제한 20번 아래)
            passForeground(200)
        }

        assertEquals(500 - 5 - 10, vm.shownRemaining)
        vm.onEvent(HatcheryUiEvent.ScreenStopped)
        runCurrent()
        assertEquals(485, dbRemaining)
    }

    @Test
    fun `완료 기준 - 자동 망치를 쓰고 앱을 끈 뒤 30초 뒤에 다시 켜면 150탭이 줄어 있다`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val first = newViewModel()
        subscribe(first)
        first.onEvent(HatcheryUiEvent.ScreenStarted)
        first.use(ItemType.AUTO_HAMMER)
        first.onEvent(HatcheryUiEvent.ScreenStopped) // 홈으로 나감
        runCurrent()
        assertEquals(500, dbRemaining) // 저장된 것은 시작·종료 시각뿐

        // 앱이 꺼져 있는 30초. 프로세스가 사라졌다고 보고 같은 저장소로 새 ViewModel 을 만든다.
        clock.advance(30_000)
        val second = newViewModel()
        subscribe(second)

        assertEquals(350, second.shownRemaining)
        runCurrent()
        assertEquals(350, dbRemaining) // 오프라인 정산 결과도 저장된다
        assertEquals(30, second.uiState.value.incubatorEgg!!.autoHammerSecondsLeft)

        // 다시 화면이 켜지면 남은 30초 동안 이어서 두드린다.
        second.onEvent(HatcheryUiEvent.ScreenStarted)
        passForeground(1_000)
        assertEquals(345, second.shownRemaining)
        second.onEvent(HatcheryUiEvent.ScreenStopped)
    }

    @Test
    fun `같은 화면으로 돌아와도 밖에 있던 동안의 탭이 한 번에 들어간다`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        val collected = subscribe(vm)
        vm.onEvent(HatcheryUiEvent.ScreenStarted)
        vm.use(ItemType.AUTO_HAMMER)
        vm.onEvent(HatcheryUiEvent.ScreenStopped)

        clock.advance(30_000)
        val hitsBefore = collected.effects.count { it is HatcheryEffect.AutoHammerHit }
        vm.onEvent(HatcheryUiEvent.ScreenStarted)

        assertEquals(350, vm.shownRemaining)
        assertEquals(1, collected.effects.count { it is HatcheryEffect.AutoHammerHit } - hitsBefore)
        vm.onEvent(HatcheryUiEvent.ScreenStopped)
    }

    @Test
    fun `앱이 꺼져 있는 동안 60초가 다 지나면 300탭만 줄고 자동 망치는 꺼진다`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val first = newViewModel()
        subscribe(first)
        first.use(ItemType.AUTO_HAMMER)
        first.onEvent(HatcheryUiEvent.ScreenStopped)

        clock.advance(10 * 60_000L)
        val second = newViewModel()
        subscribe(second)
        runCurrent()

        assertEquals(200, second.shownRemaining)
        assertNull(second.uiState.value.incubatorEgg!!.autoHammerSecondsLeft)
        assertNull(data.incubatorState.value!!.autoHammerStartAt)
        assertTrue(second.uiState.value.canUseItems)
    }

    @Test
    fun `자동 망치로 다 깨면 저절로 부화한다 - 앱이 꺼져 있었어도`() = runTest {
        give(ItemType.AUTO_HAMMER, 1)
        val first = newViewModel() // 일반 알 100탭 = 20초
        subscribe(first)
        first.use(ItemType.AUTO_HAMMER)
        first.onEvent(HatcheryUiEvent.ScreenStopped)

        clock.advance(25_000)
        val second = newViewModel()
        subscribe(second)
        runCurrent()

        assertNotNull(second.uiState.value.hatchResult)
        assertNull(second.uiState.value.incubatorEgg)
    }

    @Test
    fun `작동 중인 자동 망치 버튼은 눌러도 아무 일도 없다`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 2)
        val vm = newViewModel()
        subscribe(vm)
        vm.use(ItemType.AUTO_HAMMER)

        vm.onEvent(HatcheryUiEvent.ItemClicked(ItemType.AUTO_HAMMER))

        assertNull(vm.uiState.value.dialog)
        assertEquals(1, count(ItemType.AUTO_HAMMER))
    }

    // ─── 알림 (FN-SYS-002) ───

    @Test
    fun `자동 망치로 다 깨질 예정이면 그 시각에 알림을 예약하고 권한을 묻는다`() = runTest {
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        val collected = subscribe(vm)

        vm.use(ItemType.AUTO_HAMMER) // 일반 알 100탭 → 20초 뒤

        assertEquals(1L to 20_000L, scheduler.scheduled)
        assertEquals(1, collected.permissionRequests)
    }

    @Test
    fun `알림 권한은 한 번 물어봤으면 다음 자동 망치 때 다시 묻지 않는다`() = runTest {
        settings.permissionAskedState.value = true // 지난번 자동 망치 때 이미 물어봤다
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        val collected = subscribe(vm)

        vm.use(ItemType.AUTO_HAMMER)

        assertEquals(0, collected.permissionRequests)
        assertEquals(0, count(ItemType.AUTO_HAMMER)) // 자동 망치는 그대로 쓴다
    }

    @Test
    fun `물약 같은 다른 아이템은 알림 권한을 묻지 않는다`() = runTest {
        val vm = newViewModel()
        val collected = subscribe(vm)

        vm.use(ItemType.POTION)

        assertEquals(0, collected.permissionRequests)
        assertFalse(settings.permissionAskedState.value)
    }

    @Test
    fun `화면을 떠날 때 지금 진행으로 알림 시각을 다시 잡는다`() = runTest {
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        subscribe(vm)
        vm.use(ItemType.AUTO_HAMMER)
        repeat(10) { vm.tap() } // 90 남음 → 18초

        vm.onEvent(HatcheryUiEvent.ScreenStopped)

        assertEquals(1L to 18_000L, scheduler.scheduled)
    }

    @Test
    fun `자동 망치로 다 못 깨는 알이면 알림을 예약하지 않는다`() = runTest {
        putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val vm = newViewModel()
        subscribe(vm)

        vm.use(ItemType.AUTO_HAMMER) // 500 > 300

        assertNull(scheduler.scheduled)
        assertFalse(vm.uiState.value.incubatorEgg!!.progress.isComplete)
    }
}
