package com.dinohatchery.feature.minigame.meteor

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.SettleMeteorGameUseCase
import com.dinohatchery.testutil.FakeAbilityCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newObservePlayCharacter
import com.dinohatchery.testutil.recordEvents
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/**
 * 8단계 완료 기준을 ViewModel 수준에서 확인한다(FN-GAME-002).
 * - 첫 탭에 시작, 1초 20회 제한, 균열 단계 연출, 마지막 3초 강조, 쉬는 동안 시간 정지
 * - 부숨/시간 끝 → 한 번만 정산 → 지갑·아이템에 보상이 정확히 들어감
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MeteorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 골드 1,000 / 부화 망치 0
    private val clock = data.clock
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher, clock)
    private val sound = sounds.sound
    private val haptic = FakeHapticManager()
    private val effects = mutableListOf<MeteorEffect>()

    /** @param bonusRoll 30% 보너스 뽑기 값(0~29 당첨). */
    private fun newViewModel(bonusRoll: Int = NO_BONUS) = MeteorViewModel(
        settleMeteorGame = SettleMeteorGameUseCase(
            transactionRunner = data.transactionRunner,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, clock, Random(0)),
            miniGameRecordRepository = data.miniGameRecordRepository,
            random = FixedRandom(bonusRoll),
            gameEventBus = sounds.bus, // 정산 이벤트(MeteorFinished)도 확인한다
        ),
        miniGameRecordRepository = data.miniGameRecordRepository,
        observePlayCharacter = newObservePlayCharacter(data, FakePlayCharacterRepository()),
        // 보너스 없는 기본 운석 부수기(15초·탭 1)를 시험한다. 보너스는 MeteorBonusViewModelTest.
        abilityCatalog = FakeAbilityCatalogRepository(emptyMap()),
        gameEventBus = sounds.bus,
        hapticManager = haptic,
        clock = clock,
        applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
        dinosaurCatalog = com.dinohatchery.testutil.FakeCatalogRepository(),
    )

    private fun TestScope.subscribe(vm: MeteorViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effects.toList(effects) }
    }

    private fun MeteorViewModel.tap() = onEvent(MeteorUiEvent.MeteorTapped(x = 10f, y = 20f))

    /** 16ms 프레임으로 [millis] 만큼 시간을 흘린다. */
    private fun MeteorViewModel.frames(millis: Long) {
        var left = millis
        while (left > 0) {
            val step = minOf(FRAME_MILLIS, left)
            clock.advance(step)
            onFrame()
            left -= step
        }
    }

    /** 0.1초마다 한 번(제한 1초 20회 아래) [count] 번 두드린다. */
    private fun MeteorViewModel.tapRhythm(count: Int) = repeat(count) {
        tap()
        frames(TAP_INTERVAL_MILLIS)
    }

    private fun TestScope.showResult(): Unit {
        advanceTimeBy(GameConfig.Meteor.FINISH_PAUSE_MILLIS + 1)
        runCurrent()
    }

    private val MeteorViewModel.state get() = uiState.value
    private val gold get() = data.walletState.value.gold
    private val hammers get() = data.itemsState.value.getValue(ItemType.HATCH_HAMMER)

    @Test
    fun `처음에는 시작 전 안내이고 프레임이 와도 시간이 줄지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.frames(5_000)

        with(vm.state) {
            assertEquals(MeteorScreenPhase.Ready(isResume = false), phase)
            assertEquals(15, secondsLeft)
            assertEquals(120, remainingDurability)
            assertTrue(canTap)
            assertFalse(canPause)
        }
        assertEquals(1f, vm.timeFraction, 0f)
    }

    @Test
    fun `운석을 누르면 시작하고 단단함이 1 줄며 톡 소리와 진동이 난다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.tap()

        assertEquals(MeteorScreenPhase.Playing, vm.state.phase)
        assertEquals(119, vm.state.remainingDurability)
        assertEquals(listOf(SoundKey.METEOR_HIT), sound.played)
        assertEquals(listOf(HapticType.TAP), haptic.performed)
        assertEquals(listOf<MeteorEffect>(MeteorEffect.Hit(x = 10f, y = 20f, strong = false)), effects)

        vm.frames(7_500)
        assertEquals(0.5f, vm.timeFraction, 0.001f)
        assertEquals(8, vm.state.secondsLeft)
    }

    @Test
    fun `1초에 20번을 넘는 탭은 세지 않고 소리도 연출도 없다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        repeat(25) { vm.tap() } // 같은 순간 25번(여러 손가락)

        assertEquals(100, vm.state.remainingDurability)
        assertEquals(20, sound.played.size)
        assertEquals(20, effects.size)
    }

    @Test
    fun `균열 단계가 바뀌는 탭에는 균열 소리와 강한 진동, 큰 흔들림 연출`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.tapRhythm(40)

        assertEquals(CrackStage.CRACK_1, vm.state.crackStage)
        assertEquals(1, sound.played.count { it == SoundKey.METEOR_CRACK })
        assertEquals(SoundKey.METEOR_CRACK, sound.played.last())
        assertEquals(HapticType.CRACK, haptic.performed.last())
        assertEquals(MeteorEffect.Hit(x = 10f, y = 20f, strong = true), effects.last())

        vm.tapRhythm(40)
        assertEquals(CrackStage.CRACK_2, vm.state.crackStage)
        assertEquals(2, sound.played.count { it == SoundKey.METEOR_CRACK })
    }

    @Test
    fun `120번 두드려 부수면 결과 팝업이 뜨고 골드 200 과 부화 망치가 정확히 들어온다`() = runTest {
        val vm = newViewModel(bonusRoll = 0) // 보너스 당첨
        subscribe(vm)

        vm.tapRhythm(120)

        assertEquals(MeteorScreenPhase.Finishing(broken = true), vm.state.phase)
        assertEquals(0, vm.state.remainingDurability)
        assertEquals(SoundKey.METEOR_BREAK, sound.played.last())
        assertEquals(HapticType.HATCH, haptic.performed.last())
        assertEquals(MeteorEffect.Broken, effects.last())
        assertTrue(vm.state.isBroken)

        showResult()

        val result = vm.state.phase as MeteorScreenPhase.Result
        assertTrue(result.run.broken)
        assertEquals(11_900L, result.run.clearMillis)
        val settlement = result.settlement!!
        assertEquals(Reward.Gold(200), settlement.reward.base)
        assertEquals(Reward.Item(ItemType.HATCH_HAMMER, 1), settlement.reward.bonus)
        assertTrue(settlement.isNewBest)
        assertEquals(GameConfig.NewUser.GOLD + 200, gold)
        assertEquals(1, hammers)
        assertEquals(11_900L, data.recordsState.value[MiniGameType.METEOR])
        assertEquals(11_900L, vm.state.bestClearMillis)
    }

    @Test
    fun `부수면 함께 한 공룡을 정산 이벤트에 싣는다(호감도 +1)`() = runTest {
        val events = recordEvents(sounds.bus)
        val vm = newViewModel(bonusRoll = NO_BONUS)
        subscribe(vm)

        vm.tapRhythm(120)
        showResult()

        val finished = events.filterIsInstance<com.dinohatchery.domain.mission.GameEvent.MeteorFinished>().single()
        assertTrue(finished.success)
        assertEquals(GameConfig.Character.DEFAULT_SPECIES_ID, finished.speciesId)
    }

    @Test
    fun `못 부수면 실패 보상은 받지만 공룡을 싣지 않아 호감도가 오르지 않는다`() = runTest {
        val events = recordEvents(sounds.bus)
        val vm = newViewModel(bonusRoll = NO_BONUS)
        subscribe(vm)

        vm.tapRhythm(50)
        vm.frames(15_000)
        showResult()

        val finished = events.filterIsInstance<com.dinohatchery.domain.mission.GameEvent.MeteorFinished>().single()
        assertFalse(finished.success)
        assertNull(finished.speciesId)
        assertTrue(vm.state.affectionGains.isEmpty())
        assertEquals(GameConfig.NewUser.GOLD + 30, gold)
    }

    @Test
    fun `부쉈어도 보너스에 꽝이면 골드 200 만 들어온다`() = runTest {
        val vm = newViewModel(bonusRoll = NO_BONUS)
        subscribe(vm)

        vm.tapRhythm(120)
        showResult()

        val settlement = (vm.state.phase as MeteorScreenPhase.Result).settlement!!
        assertNull(settlement.reward.bonus)
        assertEquals(GameConfig.NewUser.GOLD + 200, gold)
        assertEquals(0, hammers)
    }

    @Test
    fun `15초 안에 못 부수면 시간 끝 연출 뒤 골드 30 만 들어온다`() = runTest {
        val vm = newViewModel(bonusRoll = 0)
        subscribe(vm)

        vm.tapRhythm(50)
        vm.frames(15_000)

        assertEquals(MeteorScreenPhase.Finishing(broken = false), vm.state.phase)
        assertEquals(0, vm.state.secondsLeft)
        // 시간 끝: 부서지는 소리 없이, 마지막 3초는 1초마다 째깍 → 결과 팝업에서 "다시 해 볼까?" 징글.
        assertTrue(SoundKey.METEOR_BREAK !in sound.played)
        assertEquals(3, sound.played.count { it == SoundKey.TIMER_TICK })
        assertEquals(HapticType.BUMP, haptic.performed.last())
        assertEquals(MeteorEffect.TimeUp, effects.last())

        showResult()

        val result = vm.state.phase as MeteorScreenPhase.Result
        assertFalse(result.run.broken)
        assertEquals(70, result.run.remainingDurability)
        assertEquals(SoundKey.JINGLE_RESULT_TRY, sound.played.last())
        assertEquals(Reward.Gold(30), result.settlement!!.reward.base)
        assertNull(result.settlement!!.reward.bonus)
        assertEquals(GameConfig.NewUser.GOLD + 30, gold)
        assertEquals(0, hammers)
        assertNull(data.recordsState.value[MiniGameType.METEOR])
    }

    @Test
    fun `마지막 3초부터 타이머를 강조한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.tap()

        vm.frames(11_984) // 3,016ms 남음
        assertFalse(vm.state.isTimerWarning)
        assertEquals(4, vm.state.secondsLeft)

        vm.frames(16) // 3,000ms 남음
        assertTrue(vm.state.isTimerWarning)
        assertEquals(3, vm.state.secondsLeft)
    }

    @Test
    fun `앱이 화면 밖으로 가면 쉬고 그동안은 시간이 흐르지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.tap()
        vm.frames(2_000)

        vm.onEvent(MeteorUiEvent.AppPaused)
        assertEquals(MeteorScreenPhase.Paused, vm.state.phase)
        clock.advance(60_000)
        vm.frames(1_000)
        vm.tap()
        assertEquals(13, vm.state.secondsLeft)
        assertEquals(119, vm.state.remainingDurability)

        // [계속하기] → 다음 탭부터 다시 흐른다.
        vm.onEvent(MeteorUiEvent.ResumeClicked)
        assertEquals(MeteorScreenPhase.Ready(isResume = true), vm.state.phase)
        vm.frames(1_000)
        assertEquals(13f / 15f, vm.timeFraction, 0.0001f) // 13초 남은 그대로

        vm.tap()
        assertEquals(MeteorScreenPhase.Playing, vm.state.phase)
        assertEquals(118, vm.state.remainingDurability)
        vm.frames(1_000)
        assertEquals(12, vm.state.secondsLeft)
    }

    @Test
    fun `이어 하기를 기다릴 때 뒤로 가기는 쉬는 팝업을 다시 띄우고 앱 백그라운드는 그대로 둔다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.tap()
        vm.onEvent(MeteorUiEvent.PauseClicked)
        vm.onEvent(MeteorUiEvent.ResumeClicked)

        vm.onEvent(MeteorUiEvent.AppPaused)
        assertEquals(MeteorScreenPhase.Ready(isResume = true), vm.state.phase)

        vm.onEvent(MeteorUiEvent.PauseClicked)
        assertEquals(MeteorScreenPhase.Paused, vm.state.phase)
    }

    @Test
    fun `시작하기 전에는 일시정지해도 아무 일도 없다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(MeteorUiEvent.PauseClicked)
        vm.onEvent(MeteorUiEvent.AppPaused)

        assertEquals(MeteorScreenPhase.Ready(isResume = false), vm.state.phase)
    }

    @Test
    fun `한 판에 한 번만 정산한다`() = runTest {
        val vm = newViewModel(bonusRoll = 0)
        subscribe(vm)
        vm.tapRhythm(120)

        // 연출 중·결과 팝업 중에 더 두드리고 시간을 흘려도 그대로다.
        repeat(5) { vm.tap() }
        vm.frames(20_000)
        showResult()
        repeat(5) { vm.tap() }
        vm.onEvent(MeteorUiEvent.ResumeClicked)
        showResult()

        assertTrue(vm.state.phase is MeteorScreenPhase.Result)
        assertEquals(GameConfig.NewUser.GOLD + 200, gold)
        assertEquals(1, hammers)
        assertEquals(1, sound.played.count { it == SoundKey.METEOR_BREAK })
    }

    @Test
    fun `다시하기를 누르면 새 운석이 시작 전 상태로 준비된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.tapRhythm(120)
        showResult()

        vm.onEvent(MeteorUiEvent.RetryClicked)

        with(vm.state) {
            assertEquals(MeteorScreenPhase.Ready(isResume = false), phase)
            assertEquals(1, runId)
            assertEquals(120, remainingDurability)
            assertEquals(CrackStage.NONE, crackStage)
            assertEquals(15, secondsLeft)
            assertFalse(isTimerWarning)
            assertFalse(isBroken)
            assertEquals(11_900L, bestClearMillis) // 지난 판 기록은 남는다
        }
        vm.tap()
        assertEquals(119, vm.state.remainingDurability)
    }

    @Test
    fun `정산에 실패하면 보상 없이 결과를 보여 준다`() = runTest {
        data.failRecordSubmit = true
        val vm = newViewModel(bonusRoll = 0)
        subscribe(vm)

        vm.tapRhythm(120)
        showResult()

        val result = vm.state.phase as MeteorScreenPhase.Result
        assertNull(result.settlement)
        assertEquals(GameConfig.NewUser.GOLD, gold)
        assertEquals(0, hammers)
    }

    private companion object {
        const val FRAME_MILLIS = 16L
        const val TAP_INTERVAL_MILLIS = 100L
        const val NO_BONUS = 99
    }
}
