package com.dinohatchery.feature.hatchery

import app.cash.turbine.test
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.TutorialHint
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FakeTutorialHintRepository
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.TestCatalog
import com.dinohatchery.testutil.newHatcheryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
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
 * 2단계 완료 기준을 ViewModel 수준에서 확인한다.
 * - 일반 알 100탭 → 부화 결과 → 도감 데이터 등록
 * - 메모리 탭은 300ms 디바운스 / ON_STOP 에 저장 → 재실행해도 진행률 유지
 * - 1초에 20회 초과 탭은 무시
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HatcheryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 부화대 = 일반 알(eggId 1, 100탭), 인벤토리 = eggId 2
    private val clock = data.clock
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher, clock)
    private val sound = sounds.sound
    private val haptic = FakeHapticManager()

    /** 결정해 둔 공룡: 일반 풀 0번 = 에오랍토르(신규). */
    private val random = FixedRandom(0)

    /** 처음 [failures] 번은 카탈로그 읽기에 실패한다 → 부화 처리 실패를 흉내 낸다. */
    private class FlakyCatalog(var failures: Int) : DinosaurCatalogRepository {
        private val real = FakeCatalogRepository()
        var attempts = 0
            private set

        override suspend fun getAll(): List<DinosaurSpecies> {
            attempts++
            if (failures > 0) {
                failures--
                error("카탈로그 읽기 실패(테스트)")
            }
            return real.getAll()
        }

        override suspend fun get(id: String): DinosaurSpecies? = real.get(id)
        override suspend fun getByGrade(grade: EggGrade): List<DinosaurSpecies> = real.getByGrade(grade)
    }

    private val gameEventBus = sounds.bus

    private var tutorialHints = FakeTutorialHintRepository()

    private fun newViewModel(catalog: DinosaurCatalogRepository = FakeCatalogRepository()) = newHatcheryViewModel(
        data = data,
        applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
        catalog = catalog,
        random = random,
        haptic = haptic,
        gameEventBus = gameEventBus,
        tutorialHints = tutorialHints,
    )

    /** uiState 는 구독자가 있어야 흐른다. */
    private fun TestScope.subscribe(vm: HatcheryViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private fun HatcheryViewModel.tap() = onEvent(HatcheryUiEvent.EggTapped(x = 10f, y = 10f))

    private val dbRemaining get() = data.incubatorState.value!!.remainingTaps
    private val HatcheryViewModel.shownRemaining get() = uiState.value.incubatorEgg!!.remainingTaps

    @Test
    fun `처음 열면 부화대 알과 보유 알 목록을 보여 준다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(EggGrade.COMMON, state.incubatorEgg!!.grade)
        assertEquals(100, state.incubatorEgg!!.totalTaps)
        assertEquals(listOf(2L), state.inventoryEggs.map { it.eggId })
        assertFalse(state.canPlaceEgg)
    }

    // ─── 알 손가락 안내 (R-6, D-322) ───

    @Test
    fun `알을 두드린 적이 없으면 손가락이 나오고 처음 두드리면 사라지며 저장된다`() = runTest {
        tutorialHints = FakeTutorialHintRepository(emptySet())
        val vm = newViewModel()
        subscribe(vm)
        assertTrue(vm.uiState.value.showTapHint)

        vm.tap()
        runCurrent()

        assertFalse(vm.uiState.value.showTapHint)
        assertEquals(setOf(TutorialHint.EGG_TAP), tutorialHints.state.value)
    }

    @Test
    fun `이미 두드려 본 아이에게는 손가락이 나오지 않는다`() = runTest {
        val vm = newViewModel() // 기본 = 모두 해냄
        subscribe(vm)

        assertFalse(vm.uiState.value.showTapHint)
    }

    @Test
    fun `부화대가 비어 있으면 손가락이 나오지 않는다`() = runTest {
        tutorialHints = FakeTutorialHintRepository(emptySet())
        data.incubatorState.value = null
        val vm = newViewModel()
        subscribe(vm)

        assertFalse(vm.uiState.value.showTapHint)
    }

    @Test
    fun `탭은 메모리에서 세고 마지막 탭 후 300ms 가 지나야 한 번 저장한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        repeat(5) {
            vm.tap()
            clock.advance(150)
            advanceTimeBy(150)
        }
        assertEquals(95, vm.shownRemaining)
        assertEquals(100, dbRemaining) // 탭 사이 간격(150ms)이 디바운스(300ms)보다 짧아 아직 저장 전
        val savesBefore = data.incubatorSaveCount

        advanceTimeBy(149) // 마지막 탭 후 299ms
        assertEquals(100, dbRemaining)
        advanceTimeBy(2) // 301ms
        assertEquals(95, dbRemaining)
        assertEquals(savesBefore + 1, data.incubatorSaveCount)
    }

    @Test
    fun `ON_STOP 이면 디바운스를 기다리지 않고 바로 저장한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        repeat(3) { vm.tap() }

        vm.onEvent(HatcheryUiEvent.ScreenStopped)
        runCurrent()

        assertEquals(97, dbRemaining)
    }

    @Test
    fun `1초에 20번 넘는 탭은 무시하고 연출도 하지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.effects.test {
            repeat(25) { vm.tap() } // 같은 순간(멀티터치 포함) 25번
            repeat(20) { assertTrue(awaitItem() is HatcheryEffect.TapAccepted) }
            expectNoEvents()
        }
        assertEquals(80, vm.shownRemaining)
        assertEquals(20, sound.played.count { it == SoundKey.EGG_TAP })
        assertEquals(20, haptic.performed.size)

        // 1초가 지나면 다시 받는다.
        clock.advance(1_000)
        vm.tap()
        assertEquals(79, vm.shownRemaining)
    }

    @Test
    fun `일반 알을 100번 두드리면 부화 결과가 뜨고 도감 데이터에 등록된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        repeat(100) {
            vm.tap()
            clock.advance(100) // 초당 10번(제한 20번 아래)
        }
        advanceUntilIdle()

        val result = vm.uiState.value.hatchResult
        assertNotNull(result)
        assertEquals("eoraptor", result!!.species.id)
        assertTrue(result.isNew)
        assertEquals(1, data.ownedCount("eoraptor")) // 도감 등록
        assertNull(vm.uiState.value.incubatorEgg) // 부화대는 빈다
        assertFalse(vm.uiState.value.isHatching)
        assertEquals(listOf(2L), data.eggsState.value.map { it.eggId }) // 깬 알은 사라지고 인벤토리 알은 남는다

        // 연출: 균열 2번(33·66탭)은 균열 소리, 나머지 98탭은 두드리기 소리, 부화 탭 1번은 진동만 강하게, 알 깨짐·등급 징글 1번
        assertEquals(1, sound.played.count { it == SoundKey.EGG_CRACK_1 })
        assertEquals(1, sound.played.count { it == SoundKey.EGG_CRACK_2 })
        assertEquals(98, sound.played.count { it == SoundKey.EGG_TAP })
        assertEquals(1, sound.played.count { it == SoundKey.EGG_HATCH })
        assertEquals(1, sound.played.count { it == SoundKey.JINGLE_HATCH_COMMON })
        assertEquals(3, haptic.performed.count { it == HapticType.CRACK })
        assertEquals(1, haptic.performed.count { it == HapticType.HATCH })
    }

    @Test
    fun `부화 중이거나 결과 팝업이 떠 있을 때 탭은 무시된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        repeat(100) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()
        val ownedBefore = data.ownedState.value

        repeat(5) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()

        assertEquals(ownedBefore, data.ownedState.value)
    }

    @Test
    fun `결과 팝업을 닫으면 빈 부화대에 다음 알을 올릴 수 있다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        repeat(100) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()

        vm.onEvent(HatcheryUiEvent.DismissHatchResult)
        assertTrue(vm.uiState.value.canPlaceEgg)
        vm.onEvent(HatcheryUiEvent.OpenEggSheet)
        vm.onEvent(HatcheryUiEvent.PlaceEgg(eggId = 2L))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(2L, state.incubatorEgg!!.eggId)
        assertEquals(100, state.incubatorEgg!!.remainingTaps)
        assertTrue(state.inventoryEggs.isEmpty())
        assertFalse(state.isEggSheetOpen)
    }

    @Test
    fun `부화 중인 알이 있으면 알을 올려도 무시된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(HatcheryUiEvent.PlaceEgg(eggId = 2L))
        advanceUntilIdle()

        assertEquals(1L, vm.uiState.value.incubatorEgg!!.eggId)
    }

    @Test
    fun `앱을 강제 종료하고 다시 열어도 저장된 진행률이 그대로다`() = runTest {
        val first = newViewModel()
        subscribe(first)
        repeat(40) { first.tap(); clock.advance(100) }
        advanceTimeBy(301) // 디바운스 저장

        // 강제 종료: onCleared 없이 프로세스가 사라졌다고 보고, 같은 저장소로 새 ViewModel 을 만든다.
        val second = newViewModel()
        subscribe(second)

        assertEquals(60, second.shownRemaining)
    }

    @Test
    fun `처음 얻은 공룡은 결과 팝업에서 바로 프로필로 쓸 수 있다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        repeat(100) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hatchResult!!.isNew)
        assertFalse(vm.uiState.value.isHatchedDinoProfile)

        vm.onEvent(HatcheryUiEvent.UseHatchedAsProfile)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isHatchedDinoProfile)
        assertEquals("eoraptor", data.profileState.value)

        // 팝업을 닫으면 표시도 지워져 다음 부화에 남지 않는다.
        vm.onEvent(HatcheryUiEvent.DismissHatchResult)
        assertFalse(vm.uiState.value.isHatchedDinoProfile)
    }

    @Test
    fun `이미 있던 공룡이 또 나오면 프로필로 쓰기가 동작하지 않는다`() = runTest {
        data.own("eoraptor")
        val vm = newViewModel()
        subscribe(vm)
        repeat(100) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hatchResult!!.isNew)

        vm.onEvent(HatcheryUiEvent.UseHatchedAsProfile)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isHatchedDinoProfile)
        assertNull(data.profileState.value)
    }

    @Test
    fun `100퍼센트인데 부화 처리 전에 꺼졌던 알은 다시 열면 이어서 부화한다`() = runTest {
        data.putOnIncubator(data.eggsState.value.first { it.eggId == 1L }, remainingTaps = 0)

        val vm = newViewModel()
        subscribe(vm)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.hatchResult)
        assertEquals(1, data.ownedCount(TestCatalog.pool(EggGrade.COMMON)[0].id))
    }

    @Test
    fun `부화 처리에 실패해도 100퍼센트에서 멈추지 않고 다시 두드리면 부화한다`() = runTest {
        val catalog = FlakyCatalog(failures = 1)
        val vm = newViewModel(catalog)
        subscribe(vm)

        repeat(100) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()

        // 실패: 결과 팝업 없이 다 깬 알이 남고 "한 번 더 두드려 주세요" 안내.
        var state = vm.uiState.value
        assertNull(state.hatchResult)
        assertFalse(state.isHatching)
        assertTrue(state.hatchFailed)
        assertEquals(0, state.incubatorEgg!!.remainingTaps)
        assertEquals(0, dbRemaining) // 진행(0)은 저장돼 있어 앱을 다시 켜도 이어서 부화한다
        assertEquals(0, data.ownedCount("eoraptor"))

        vm.tap()
        advanceUntilIdle()

        state = vm.uiState.value
        assertEquals("eoraptor", state.hatchResult!!.species.id)
        assertFalse(state.hatchFailed)
        assertNull(state.incubatorEgg)
        assertEquals(1, data.ownedCount("eoraptor"))
        assertEquals(2, catalog.attempts)
        assertEquals(1, sound.played.count { it == SoundKey.EGG_HATCH })
    }

    @Test
    fun `실패가 이어지면 두드릴 때마다 한 번씩만 다시 하고 공룡은 한 마리만 태어난다`() = runTest {
        val catalog = FlakyCatalog(failures = 3)
        val vm = newViewModel(catalog)
        subscribe(vm)
        repeat(100) { vm.tap(); clock.advance(100) }
        advanceUntilIdle()
        assertEquals(1, catalog.attempts) // 저절로 되풀이하지 않는다

        repeat(2) { vm.tap(); advanceUntilIdle() } // 2·3번째 시도도 실패
        assertEquals(3, catalog.attempts)
        assertTrue(vm.uiState.value.hatchFailed)

        vm.tap()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.hatchResult)

        // 결과 팝업이 떠 있는 동안 더 두드려도 다시 부화하지 않는다.
        repeat(3) { vm.tap(); advanceUntilIdle() }
        assertEquals(4, catalog.attempts)
        assertEquals(1, data.ownedCount("eoraptor"))
    }

    @Test
    fun `같은 알이 DB 쪽에서 100퍼센트가 되면 저절로 부화한다`() = runTest {
        // 앞으로 자동 망치 정산(FN-MAIN-004)처럼 화면 밖에서 알을 다 깨는 경우.
        val vm = newViewModel()
        subscribe(vm)
        repeat(5) { vm.tap() }

        data.incubatorState.value = data.incubatorState.value!!.copy(remainingTaps = 0)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.hatchResult)
        assertEquals(1, data.ownedCount("eoraptor"))
    }

    @Test
    fun `메모리 진행이 DB 보다 앞서 있으면 DB 변경이 와도 되돌아가지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        repeat(10) { vm.tap() }

        // 다른 곳에서 부화대를 다시 저장해 DB(100)가 흘러와도 메모리(90)를 따른다.
        data.incubatorState.value = data.incubatorState.value!!.copy()
        data.incubatorState.value = data.incubatorState.value!!.copy(lastSettledAt = 1)

        assertEquals(90, vm.shownRemaining)
    }

    @Test
    fun `두드린 횟수는 탭마다가 아니라 저장할 때 모아서 미션 이벤트로 보낸다`() = runTest {
        val events = mutableListOf<com.dinohatchery.domain.mission.GameEvent>()
        // 탭마다 오는 소리용 순간 이벤트(EggHit)는 빼고 미션 집계용 이벤트만 본다.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            gameEventBus.events.collect { if (it is com.dinohatchery.domain.mission.GameEvent.EggTapped) events += it }
        }
        val vm = newViewModel()
        subscribe(vm)

        repeat(4) {
            vm.tap()
            clock.advance(150)
            advanceTimeBy(150)
        }
        assertTrue("디바운스 전에는 보내지 않는다", events.isEmpty())
        advanceTimeBy(301)
        assertEquals(listOf<com.dinohatchery.domain.mission.GameEvent>(com.dinohatchery.domain.mission.GameEvent.EggTapped(4)), events)

        vm.tap()
        vm.onEvent(HatcheryUiEvent.ScreenStopped)
        runCurrent()
        assertEquals(com.dinohatchery.domain.mission.GameEvent.EggTapped(1), events.last())
    }
}
