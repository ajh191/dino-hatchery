package com.dinohatchery.feature.minigame.runner

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.designsystem.dino.GridDinoFrameBounds
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.logic.RunnerRewardCalculator
import com.dinohatchery.domain.logic.runner.ObstacleHintAction
import com.dinohatchery.domain.logic.runner.RunnerEngine
import com.dinohatchery.domain.logic.runner.RunnerPose
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.model.TutorialHint
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.SettleRunnerGameUseCase
import com.dinohatchery.testutil.FakeAbilityCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.FakeTutorialHintRepository
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newObservePlayCharacter
import com.dinohatchery.testutil.recordEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 5단계 완료 기준을 ViewModel 수준에서 확인한다.
 * - 프레임마다 고정 스텝으로 달리고, 일시정지·자동 일시정지·카운트다운 후 이어 달리기
 * - 게임 오버 → 한 번만 정산 → 지갑에 골드가 정확히 들어감, 최고 기록 저장
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RunnerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 골드 1,000
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher)
    private val sound = sounds.sound
    private val haptic = FakeHapticManager()
    private val playCharacter = FakePlayCharacterRepository()
    private val abilityTips = com.dinohatchery.testutil.FakeAbilityTipRepository()
    private var tutorialHints = com.dinohatchery.testutil.FakeTutorialHintRepository()

    private fun newViewModel() = RunnerViewModel(
        settleRunnerGame = SettleRunnerGameUseCase(
            transactionRunner = data.transactionRunner,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, Random(0)),
            miniGameRecordRepository = data.miniGameRecordRepository,
            milestoneRepository = data.milestoneRepository,
            gameEventBus = sounds.bus, // 정산 이벤트(RunFinished)도 확인한다
            clock = data.clock,
        ),
        observePlayCharacter = newObservePlayCharacter(data, playCharacter),
        miniGameRecordRepository = data.miniGameRecordRepository,
        abilityCatalog = FakeAbilityCatalogRepository(),
        abilityTips = abilityTips,
        hapticManager = haptic,
        frameBounds = GridDinoFrameBounds,
        random = Random(SEED),
        applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
        gameEventBus = sounds.bus,
        dinosaurCatalog = com.dinohatchery.testutil.FakeCatalogRepository(),
        tutorialHints = tutorialHints,
    )

    private fun TestScope.subscribe(vm: RunnerViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    /** 60Hz 화면 프레임을 [seconds] 동안 보낸다. */
    private var frameNanos = 0L
    private fun RunnerViewModel.frames(seconds: Double) {
        repeat((seconds * FPS).roundToInt()) {
            frameNanos += FRAME_NANOS
            onFrame(frameNanos)
        }
    }

    private val RunnerViewModel.phase get() = uiState.value.phase
    private val gold get() = data.walletState.value.gold

    /** 아무것도 안 하고 달리다 첫 장애물(약 3초)에 부딪힌 뒤 결과 팝업까지. */
    private fun TestScope.crashAndShowResult(vm: RunnerViewModel): RunnerPhase.Result {
        vm.onEvent(RunnerUiEvent.Jump) // 시작
        vm.frames(5.0)
        assertEquals(RunnerPhase.Finishing, vm.phase)
        advanceTimeBy(GameConfig.Runner.CRASH_PAUSE_MILLIS + 1)
        runCurrent()
        return vm.phase as RunnerPhase.Result
    }

    @Test
    fun `처음에는 시작 전 안내이고 화면을 누르면 점프 없이 달리기 시작한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        assertEquals(RunnerPhase.Ready, vm.phase)
        assertEquals("velociraptor", vm.uiState.value.characterSpeciesId)

        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(0.1)

        assertEquals(RunnerPhase.Playing, vm.phase)
        assertTrue(vm.world.player.isOnGround)
        assertTrue(SoundKey.RUN_JUMP !in sound.played)
    }

    @Test
    fun `시작하기 전에는 프레임이 와도 움직이지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.frames(1.0)

        assertEquals(0.0, vm.world.distance, 0.0)
    }

    @Test
    fun `프레임마다 달리고 화면의 거리 숫자가 늘어난다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)

        vm.frames(1.0)

        // 첫 프레임은 기준만 잡으므로 약 0.98초 = 약 5.9m
        assertTrue(vm.world.distance in 5.5..6.1)
        assertEquals(vm.world.distanceMeters, vm.uiState.value.distanceMeters)
    }

    @Test
    fun `달리는 중에 누르면 점프 소리가 난다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(0.1)

        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(0.1)

        assertTrue(vm.world.player.y > 0)
        assertEquals(listOf(SoundKey.RUN_JUMP), sound.played)
    }

    @Test
    fun `슬라이딩 버튼을 꾹 누르고 있는 동안 숙이고 떼면 일어난다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump) // 시작
        vm.frames(0.1)

        vm.onEvent(RunnerUiEvent.SlidePressed)
        vm.frames(1.5) // 첫 장애물(약 3초) 전, 최소 0.6초보다 길게
        assertTrue(vm.world.player.isSliding)

        vm.onEvent(RunnerUiEvent.SlideReleased)
        vm.frames(0.05)
        assertTrue(!vm.world.player.isSliding)
    }

    @Test
    fun `시작 전 슬라이딩 버튼은 시작만 하고 숙이지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(RunnerUiEvent.SlidePressed)
        vm.frames(0.1)

        assertEquals(RunnerPhase.Playing, vm.phase)
        assertTrue(!vm.world.player.isSliding)
    }

    @Test
    fun `일시정지 중에 손을 떼면 다시 달릴 때 숙이고 있지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump) // 시작
        vm.frames(0.1)
        vm.onEvent(RunnerUiEvent.SlidePressed)
        vm.frames(0.8)

        // 일시정지 팝업이 뜨면 버튼의 손가락이 취소돼 SlideReleased 가 온다.
        vm.onEvent(RunnerUiEvent.PauseClicked)
        vm.onEvent(RunnerUiEvent.SlideReleased)
        vm.onEvent(RunnerUiEvent.ResumeClicked)
        advanceTimeBy(GameConfig.Runner.RESUME_COUNTDOWN_STEP_MILLIS * GameConfig.Runner.RESUME_COUNTDOWN)
        runCurrent()
        assertEquals(RunnerPhase.Playing, vm.phase)

        vm.frames(0.1)
        assertTrue(!vm.world.player.isSliding)
    }

    @Test
    fun `일시정지하면 멈추고 계속하기를 누르면 3 2 1 뒤에 이어서 달린다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(1.0)

        vm.onEvent(RunnerUiEvent.PauseClicked)
        val pausedAt = vm.world.distance
        vm.frames(2.0)
        assertEquals(RunnerPhase.Paused, vm.phase)
        assertEquals(pausedAt, vm.world.distance, 0.0)

        vm.onEvent(RunnerUiEvent.ResumeClicked)
        assertEquals(RunnerPhase.Countdown(3), vm.phase)
        advanceTimeBy(GameConfig.Runner.RESUME_COUNTDOWN_STEP_MILLIS)
        runCurrent()
        assertEquals(RunnerPhase.Countdown(2), vm.phase)
        advanceTimeBy(GameConfig.Runner.RESUME_COUNTDOWN_STEP_MILLIS * 2)
        runCurrent()
        assertEquals(RunnerPhase.Playing, vm.phase)

        // 쉬는 동안의 시간은 몰아서 달리지 않는다: 다시 시작한 첫 프레임은 제자리.
        vm.frames(1.0 / FPS)
        assertEquals(pausedAt, vm.world.distance, 0.0)
        vm.frames(0.5)
        assertTrue(vm.world.distance > pausedAt)
    }

    @Test
    fun `앱이 백그라운드로 가면 자동으로 일시정지한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.AppPaused)
        assertEquals(RunnerPhase.Ready, vm.phase) // 시작 전에는 그대로

        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(0.5)
        vm.onEvent(RunnerUiEvent.AppPaused)
        assertEquals(RunnerPhase.Paused, vm.phase)
    }

    @Test
    fun `카운트다운 중에 다시 백그라운드로 가면 일시정지로 돌아간다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(0.5)
        vm.onEvent(RunnerUiEvent.PauseClicked)
        vm.onEvent(RunnerUiEvent.ResumeClicked)

        vm.onEvent(RunnerUiEvent.AppPaused)
        advanceTimeBy(GameConfig.Runner.RESUME_COUNTDOWN_STEP_MILLIS * 5)
        runCurrent()

        assertEquals(RunnerPhase.Paused, vm.phase)
    }

    @Test
    fun `부딪히면 잠깐 멈췄다가 결과 팝업이 뜨고 골드가 정확히 들어온다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val result = crashAndShowResult(vm)

        assertNotNull(result.settlement)
        val settlement = result.settlement!!
        val expected = RunnerRewardCalculator.calculate(result.run)
        assertEquals(RunnerRunResult(vm.world.distanceMeters, vm.world.coinsCollected), result.run)
        assertEquals(expected, settlement.reward)
        assertEquals(GameConfig.NewUser.GOLD + expected.totalGold, gold)
        assertEquals(result.run.score, data.recordsState.value[MiniGameType.RUNNER])
        assertTrue(settlement.isNewBest)
        assertTrue(SoundKey.RUN_HIT in sound.played)
        assertEquals(SoundKey.JINGLE_RESULT_GOOD, sound.played.last())
        assertEquals(listOf(HapticType.BUMP), haptic.performed)
    }

    @Test
    fun `한 판에 한 번만 정산한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        crashAndShowResult(vm)
        val goldAfter = gold

        vm.frames(2.0)
        vm.onEvent(RunnerUiEvent.QuitClicked)
        vm.onEvent(RunnerUiEvent.AppPaused)
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(goldAfter, gold)
        assertTrue(vm.phase is RunnerPhase.Result)
    }

    @Test
    fun `일시정지에서 그만하기를 누르면 여기까지 달린 만큼 바로 받는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(2.0) // 첫 장애물(3초) 전
        vm.onEvent(RunnerUiEvent.PauseClicked)

        vm.onEvent(RunnerUiEvent.QuitClicked)

        val result = vm.phase as RunnerPhase.Result // 부딪히지 않았으니 멈춤 없이 바로
        assertEquals(vm.world.distanceMeters, result.run.distanceMeters)
        assertNull(vm.world.crashedObstacleId)
        assertEquals(GameConfig.NewUser.GOLD + result.settlement!!.reward.totalGold, gold)
        assertTrue(SoundKey.RUN_HIT !in sound.played)
    }

    @Test
    fun `그만하기로 끝내면 보상은 받지만 함께 뛴 공룡을 싣지 않아 호감도가 오르지 않는다`() = runTest {
        val events = recordEvents(sounds.bus)
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(2.0)
        vm.onEvent(RunnerUiEvent.PauseClicked)

        vm.onEvent(RunnerUiEvent.QuitClicked)

        val finished = events.filterIsInstance<com.dinohatchery.domain.mission.GameEvent.RunFinished>().single()
        assertNull(finished.speciesId)
        assertTrue(vm.uiState.value.affectionGains.isEmpty())
    }

    @Test
    fun `50m 를 넘기 전에 부딪히면 공룡을 싣지 않아 호감도가 오르지 않는다(D-302)`() = runTest {
        val events = recordEvents(sounds.bus)
        val vm = newViewModel()
        subscribe(vm)
        val result = crashAndShowResult(vm)
        assertTrue(result.run.distanceMeters < GameConfig.Affection.RUN_MIN_DISTANCE_METERS)

        val finished = events.filterIsInstance<com.dinohatchery.domain.mission.GameEvent.RunFinished>().single()
        assertNull(finished.speciesId)
        assertEquals(result.run.distanceMeters, finished.distanceMeters) // 미션 거리·보상은 그대로
        assertTrue(vm.uiState.value.affectionGains.isEmpty())
    }

    @Test
    fun `호감도는 50m 이상 달리고 부딪혀 끝난 판에만 - 그만하기는 거리와 상관없이 없음`() {
        val id = GameConfig.Character.DEFAULT_SPECIES_ID
        val min = GameConfig.Affection.RUN_MIN_DISTANCE_METERS
        assertEquals(50, min)
        assertNull(RunnerViewModel.affectionPartner(id, distanceMeters = min - 1, quit = false))
        assertEquals(id, RunnerViewModel.affectionPartner(id, distanceMeters = min, quit = false))
        assertEquals(id, RunnerViewModel.affectionPartner(id, distanceMeters = 1_234, quit = false))
        assertNull(RunnerViewModel.affectionPartner(id, distanceMeters = 1_234, quit = true))
        assertNull(RunnerViewModel.affectionPartner(null, distanceMeters = 1_234, quit = false))
    }

    @Test
    fun `다시하기를 누르면 새 판이 시작 전 상태로 준비된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        crashAndShowResult(vm)

        vm.onEvent(RunnerUiEvent.RetryClicked)

        with(vm.uiState.value) {
            assertEquals(RunnerPhase.Ready, phase)
            assertEquals(1, runId)
            assertEquals(0, distanceMeters)
            assertEquals(0, coins)
            assertTrue("방금 기록이 최고 기록으로 보인다", bestScore > 0)
        }
        assertEquals(0.0, vm.world.distance, 0.0)
        assertTrue(!vm.world.isOver)
    }

    @Test
    fun `정산에 실패하면 보상 없이 결과를 보여 준다`() = runTest {
        data.failRecordSubmit = true
        val vm = newViewModel()
        subscribe(vm)

        val result = crashAndShowResult(vm)

        assertNull(result.settlement)
        assertEquals(GameConfig.NewUser.GOLD, gold)
    }

    @Test
    fun `캐릭터 선택에서 고른 공룡 그림으로 달리고 그 도트 프레임으로 부딪힌다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
        playCharacter.state.value = "triceratops"
        val vm = newViewModel()
        subscribe(vm)

        assertEquals("triceratops", vm.uiState.value.characterSpeciesId)
        val triceratops = GridDinoFrameBounds.runnerCharacter("triceratops")!!
        assertEquals(triceratops.box(RunnerPose.RUN_A, 0.0, 0.0).width, vm.world.player.box.width, 1e-9)
        assertEquals(RunnerPose.RUN_A, vm.world.player.pose)

        // 다시하기 해도 같은 공룡 모양으로 새 판을 시작한다.
        crashAndShowResult(vm)
        vm.onEvent(RunnerUiEvent.RetryClicked)
        assertEquals(triceratops.box(RunnerPose.RUN_A, 0.0, 0.0).width, vm.world.player.box.width, 1e-9)
    }

    @Test
    fun `화면 폭이 정해지면 보이는 땅 끝 밖에서 장애물이 나온다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        // 1,600px: 도트 5배(135px/m) → 11.9m 보인다.
        vm.onEvent(RunnerUiEvent.ViewSized(1_600))
        assertEquals(1_600 / 135.0, (vm.world as RunnerEngine).viewWidth, 1e-9)

        vm.onEvent(RunnerUiEvent.Jump) // 시작
        while (vm.world.obstacles.isEmpty()) vm.frames(1.0 / FPS)
        val first = vm.world.obstacles.first()
        assertTrue("화면 밖(11.1m 너머)에서 나와야 해요: ${first.x - vm.world.distance}", first.x - vm.world.distance > 1_600 / 144.0)
    }

    @Test
    fun `고른 공룡이 탐험을 떠나면 기본 캐릭터로 달린다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
        playCharacter.state.value = "triceratops"
        data.sendOnExpedition("triceratops")
        val vm = newViewModel()
        subscribe(vm)

        assertEquals("velociraptor", vm.uiState.value.characterSpeciesId)
    }

    // ─── 첫 장애물 손가락 안내 (R-6, D-322) ───

    /** 손가락이 나올 때까지 달린다(최대 10초). */
    private fun RunnerViewModel.runUntilHint() {
        repeat(10 * FPS) {
            if (uiState.value.obstacleHint != null) return
            frames(1.0 / FPS)
        }
    }

    @Test
    fun `처음 하는 아이에게는 첫 장애물이 다가오면 피하는 버튼에 손가락이 나온다`() = runTest {
        tutorialHints = FakeTutorialHintRepository(emptySet())
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump) // 시작
        assertNull(vm.uiState.value.obstacleHint)

        vm.runUntilHint()

        val hint = vm.uiState.value.obstacleHint
        assertNotNull(hint)
        val first = vm.world.obstacles.first()
        assertEquals(if (first.kind.flies) ObstacleHintAction.SLIDE else ObstacleHintAction.JUMP, hint)
    }

    @Test
    fun `손가락을 보고 첫 장애물을 넘으면 사라지고 다시 나오지 않는다`() = runTest {
        tutorialHints = FakeTutorialHintRepository(emptySet())
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump) // 시작
        vm.runUntilHint()
        val hint = vm.uiState.value.obstacleHint

        vm.frames(0.6) // 아이가 보고 누르기까지
        if (hint == ObstacleHintAction.SLIDE) vm.onEvent(RunnerUiEvent.SlidePressed) else vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(1.2)
        vm.onEvent(RunnerUiEvent.SlideReleased)
        runCurrent()

        assertEquals(RunnerPhase.Playing, vm.phase)
        assertNull(vm.uiState.value.obstacleHint)
        assertTrue(TutorialHint.RUNNER_OBSTACLE in tutorialHints.state.value)
        // 다음 장애물이 와도 다시 나오지 않는다.
        repeat(3 * FPS) {
            vm.frames(1.0 / FPS)
            assertNull(vm.uiState.value.obstacleHint)
        }
    }

    @Test
    fun `첫 장애물에 부딪히면 해냄이 아니라 다음 판에도 손가락이 나온다`() = runTest {
        tutorialHints = FakeTutorialHintRepository(emptySet())
        val vm = newViewModel()
        subscribe(vm)

        crashAndShowResult(vm)
        assertNull(vm.uiState.value.obstacleHint) // 결과 팝업에는 없다
        assertTrue(TutorialHint.RUNNER_OBSTACLE !in tutorialHints.state.value)

        vm.onEvent(RunnerUiEvent.RetryClicked)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.runUntilHint()
        assertNotNull(vm.uiState.value.obstacleHint)
    }

    @Test
    fun `일시정지 중에는 손가락을 숨긴다`() = runTest {
        tutorialHints = FakeTutorialHintRepository(emptySet())
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.runUntilHint()

        vm.onEvent(RunnerUiEvent.PauseClicked)

        assertNull(vm.uiState.value.obstacleHint)
    }

    @Test
    fun `이미 해낸 아이에게는 손가락이 나오지 않는다`() = runTest {
        val vm = newViewModel() // 기본 = 모두 해냄
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)

        repeat(4 * FPS) {
            vm.frames(1.0 / FPS)
            assertNull(vm.uiState.value.obstacleHint)
        }
    }

    private companion object {
        const val SEED = 1
        const val FPS = 60
        const val FRAME_NANOS = 16_666_667L
    }
}
