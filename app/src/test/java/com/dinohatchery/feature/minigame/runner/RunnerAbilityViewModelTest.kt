package com.dinohatchery.feature.minigame.runner

import androidx.lifecycle.SavedStateHandle
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.dino.GridDinoFrameBounds
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.RunnerRewardCalculator
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.SettleRunnerGameUseCase
import com.dinohatchery.testutil.FakeAbilityCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newObservePlayCharacter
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

/** 명세 12-2·12-6: 러닝 화면의 능력 버튼·표시와 디버그 메뉴로 공룡 바꾸기. */
@OptIn(ExperimentalCoroutinesApi::class)
class RunnerAbilityViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르만 보유
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher)
    private val sound = sounds.sound
    private val abilityTips = com.dinohatchery.testutil.FakeAbilityTipRepository()
    private var tutorialHints = com.dinohatchery.testutil.FakeTutorialHintRepository()

    /** [debugSpeciesId] 를 주면 디버그 메뉴에서 그 공룡을 고른 것과 같다. */
    private fun newViewModel(debugSpeciesId: String? = null) = RunnerViewModel(
        settleRunnerGame = SettleRunnerGameUseCase(
            transactionRunner = data.transactionRunner,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, Random(0)),
            miniGameRecordRepository = data.miniGameRecordRepository,
            milestoneRepository = data.milestoneRepository,
            gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
            clock = data.clock,
        ),
        observePlayCharacter = newObservePlayCharacter(data, FakePlayCharacterRepository()),
        miniGameRecordRepository = data.miniGameRecordRepository,
        abilityCatalog = FakeAbilityCatalogRepository(),
        abilityTips = abilityTips,
        hapticManager = FakeHapticManager(),
        frameBounds = GridDinoFrameBounds,
        random = Random(SEED),
        applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
        gameEventBus = sounds.bus,
        dinosaurCatalog = com.dinohatchery.testutil.FakeCatalogRepository(),
        tutorialHints = tutorialHints,
        savedStateHandle = SavedStateHandle(
            debugSpeciesId?.let { mapOf(RunnerRoute.DEBUG_SPECIES_ID_KEY to it) } ?: emptyMap(),
        ),
    )

    private fun TestScope.subscribe(vm: RunnerViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private var frameNanos = 0L
    private fun RunnerViewModel.frames(seconds: Double) {
        repeat((seconds * FPS).roundToInt()) {
            frameNanos += FRAME_NANOS
            onFrame(frameNanos)
        }
    }

    private val RunnerViewModel.state get() = uiState.value

    @Test
    fun `기본 캐릭터 벨로키랍토르는 패시브 2단 점프만 있어 버튼 대신 아이콘이다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        val hud = vm.state.ability!!
        assertEquals("깃털 2단 점프", hud.name)
        assertNull(hud.activeType)
        assertEquals(listOf(RunnerAbilityType.DOUBLE_JUMP), hud.passiveTypes)
    }

    @Test
    fun `디버그 메뉴에서 고른 공룡은 보유하지 않아도 그 공룡과 능력으로 달린다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "stegosaurus")
        subscribe(vm)
        assertEquals("stegosaurus", vm.state.characterSpeciesId)
        assertEquals(RunnerAbilityType.SMASH_FRONT, vm.state.ability?.activeType)
        assertTrue(vm.state.abilityReady)
    }

    @Test
    fun `30종 모두 디버그 메뉴로 러닝 게임을 시작하고 능력 정보가 보인다`() = runTest {
        for (id in FakeAbilityCatalogRepository().getAll().keys) {
            val vm = newViewModel(debugSpeciesId = id)
            subscribe(vm)
            assertEquals(id, vm.state.characterSpeciesId)
            assertTrue(id, vm.state.ability != null)
            vm.onEvent(RunnerUiEvent.Jump) // 시작
            vm.frames(1.0)
            assertEquals(id, RunnerPhase.Playing, vm.state.phase)
            assertTrue(id, vm.world.distance > 0)
        }
    }

    @Test
    fun `시작 전에는 능력 버튼이 시작 버튼 역할을 하지 않는다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "stegosaurus")
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.AbilityPressed)
        vm.frames(0.5)
        assertEquals(RunnerPhase.Ready, vm.state.phase)
        assertTrue(vm.state.abilityReady)
    }

    @Test
    fun `능력 버튼은 점프로 처리되지 않고 능력만 쓴다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "allosaurus")
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump) // 시작
        vm.frames(0.2)

        vm.onEvent(RunnerUiEvent.AbilityPressed)
        vm.frames(0.2)

        assertTrue(vm.world.player.isOnGround)
        assertTrue(SoundKey.RUN_JUMP !in sound.played)
        // 알로사우루스 = 돌진(CHARGE) → 전용 소리.
        assertTrue(SoundKey.ABILITY_CHARGE in sound.played)
        assertEquals(RunnerAbilityType.CHARGE, vm.world.abilities.runningType)
        assertFalse(vm.state.abilityReady)
        assertTrue(vm.state.abilityRunning)
        assertFalse(vm.state.canUseAbility)
    }

    @Test
    fun `일시정지 중에는 쿨타임이 흐르지 않는다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "stegosaurus")
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(0.2)
        vm.onEvent(RunnerUiEvent.AbilityPressed)
        vm.frames(1.0)
        val progress = vm.abilityCooldownProgress

        vm.onEvent(RunnerUiEvent.PauseClicked)
        vm.frames(5.0)
        assertTrue(vm.world.abilities.isPaused)
        assertEquals(progress, vm.abilityCooldownProgress, 0f)

        vm.onEvent(RunnerUiEvent.ResumeClicked)
        advanceTimeBy(GameConfig.Runner.RESUME_COUNTDOWN * GameConfig.Runner.RESUME_COUNTDOWN_STEP_MILLIS + 1)
        runCurrent()
        assertFalse(vm.world.abilities.isPaused)
        vm.frames(0.5)
        assertTrue(vm.abilityCooldownProgress > progress)
    }

    @Test
    fun `보호막 2개 공룡은 왼쪽 위에 보호막 2개, 부활 공룡은 부활 1개가 보인다`() = runTest {
        val ankylo = newViewModel(debugSpeciesId = "ankylosaurus")
        subscribe(ankylo)
        assertEquals(2, ankylo.state.shields)
        assertEquals(0, ankylo.state.revives)

        val argentino = newViewModel(debugSpeciesId = "argentinosaurus")
        subscribe(argentino)
        assertEquals(1, argentino.state.revives)
        assertEquals(RunnerAbilityType.TIMED_SHIELD, argentino.state.ability?.activeType)
        assertEquals(listOf(RunnerAbilityType.REVIVE), argentino.state.ability?.passiveTypes)
    }

    @Test
    fun `보호막이 막아 주면 효과음이 나고 남은 수가 줄어든다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "kentrosaurus")
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(5.0) // 첫 장애물(약 3초)에 부딪힌다

        assertEquals(RunnerPhase.Playing, vm.state.phase)
        assertEquals(0, vm.state.shields)
        assertTrue(SoundKey.SHIELD_BREAK in sound.played)
    }

    @Test
    fun `갈리미무스로 달리면 거리 보상이 1점5배로 정산된다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "gallimimus")
        subscribe(vm)
        vm.onEvent(RunnerUiEvent.Jump)
        vm.frames(5.0)
        advanceTimeBy(GameConfig.Runner.CRASH_PAUSE_MILLIS + 1)
        runCurrent()

        val result = vm.state.phase as RunnerPhase.Result
        assertEquals(1.5, result.run.distanceRewardScale, 0.0)
        assertEquals(RunnerRewardCalculator.calculate(result.run), result.settlement!!.reward)
    }

    @Test
    fun `처음 그 공룡으로 할 때만 시작 전에 능력 안내가 보이고, 시작하면 본 것으로 남는다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "stegosaurus")
        subscribe(vm)
        assertTrue(vm.state.showAbilityTip)
        assertEquals("꼬리 가시로 앞 장애물을 쳐 내요!", vm.state.ability?.description)

        vm.onEvent(RunnerUiEvent.Jump) // 시작
        vm.frames(0.1)
        assertFalse(vm.state.showAbilityTip)
        assertEquals(setOf("stegosaurus"), abilityTips.state.value)

        // 다시 들어와도(새 화면) 이 공룡은 안내하지 않는다. 다른 공룡은 안내한다.
        val again = newViewModel(debugSpeciesId = "stegosaurus")
        subscribe(again)
        assertFalse(again.state.showAbilityTip)
        val other = newViewModel(debugSpeciesId = "ankylosaurus")
        subscribe(other)
        assertTrue(other.state.showAbilityTip)
    }

    @Test
    fun `안내를 보기만 하고 나가면 다음에 또 안내한다`() = runTest {
        val vm = newViewModel(debugSpeciesId = "triceratops")
        subscribe(vm)
        assertTrue(vm.state.showAbilityTip)
        assertTrue(abilityTips.state.value.isEmpty())
    }

    private companion object {
        const val SEED = 7
        const val FPS = 60
        const val FRAME_NANOS = 1_000_000_000L / FPS
    }
}
