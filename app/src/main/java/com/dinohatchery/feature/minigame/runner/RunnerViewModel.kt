package com.dinohatchery.feature.minigame.runner

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.designsystem.dino.DinoFrameBoundsSource
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.AbilityTipRepository
import com.dinohatchery.data.repository.TutorialHintRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.core.designsystem.component.toGainUi
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.ability.RunnerAbilityEngine
import com.dinohatchery.domain.logic.FixedTimestep
import com.dinohatchery.domain.logic.runner.ObstacleHintAction
import com.dinohatchery.domain.logic.runner.ObstacleHintRules
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.domain.logic.runner.RunnerEngine
import com.dinohatchery.domain.logic.runner.RunnerEvent
import com.dinohatchery.domain.logic.runner.RunnerViewport
import com.dinohatchery.domain.logic.runner.RunnerWorldView
import com.dinohatchery.domain.mission.MiniGame
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.model.TutorialHint
import com.dinohatchery.domain.usecase.ObservePlayCharacterUseCase
import com.dinohatchery.domain.usecase.SettleRunnerGameUseCase
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

/**
 * 3.2 공룡 러닝 (FN-GAME-001) + 공룡별 러닝 능력 (명세 12절).
 *
 * 프레임 흐름: 화면의 withFrameNanos 루프 → [onFrame] → [FixedTimestep] 이 정한 횟수만큼 [RunnerEngine.step]
 * → 효과음·진동 → HUD 숫자 갱신. 그림은 화면이 [world] 를 직접 읽어 그린다.
 * 부딪히면(또는 그만하기) → [SettleRunnerGameUseCase] 로 한 번만 정산 → 결과 팝업(3.4).
 *
 * 결정: 엔진은 ViewModel 이 들고 있어 화면 구성이 바뀌어도(글자 크기 변경 등) 판이 이어진다.
 * 진행 중인 판은 저장하지 않는다(앱이 완전히 꺼지면 그 판은 보상 없이 사라진다).
 * 플레이 공룡이 정해지면 그 공룡의 도트 프레임(불투명 픽셀 영역)으로 엔진의 공룡 모양·히트박스를 정한다(결정 D-212).
 * 능력은 abilities.json 의 그 공룡 능력으로 판마다 새 [RunnerAbilityEngine] 을 만든다. 능력 정보가 시작 전에 늦게 도착하면
 * 그때 새 판으로 바꾼다(아직 아무 일도 없던 판이라 티가 나지 않는다).
 *
 * 디버그 메뉴는 경로 인자 [RunnerRoute.debugSpeciesId] 로 보유하지 않은 공룡도 플레이할 수 있다(결정 D-223).
 */
@HiltViewModel
class RunnerViewModel @Inject constructor(
    private val settleRunnerGame: SettleRunnerGameUseCase,
    observePlayCharacter: ObservePlayCharacterUseCase,
    miniGameRecordRepository: MiniGameRecordRepository,
    private val abilityCatalog: AbilityCatalogRepository,
    private val abilityTips: AbilityTipRepository,
    private val hapticManager: HapticManager,
    private val frameBounds: DinoFrameBoundsSource,
    private val random: Random,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    private val gameEventBus: GameEventBus,
    private val dinosaurCatalog: DinosaurCatalogRepository,
    private val tutorialHints: TutorialHintRepository,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    /**
     * 첫 장애물 손가락 안내(R-6, D-322)를 이미 해냈다. 저장한 값이 오기 전에는 "해냄" 으로 본다
     * → 해 본 아이에게 손가락이 깜빡이지 않는다. 이 화면에서 해냈으면 저장 값이 늦게 와도 다시 보이지 않는다.
     */
    private var obstacleHintDone = true
    private var obstacleClearedHere = false

    /** 플레이 공룡 모양. 그림을 불러오기 전에는 보통 크기 공룡. */
    private var character: RunnerCharacter = RunnerCharacter.Fallback

    /** 플레이 공룡 능력. 불러오기 전에는 능력 없음. */
    private var abilities: DinoAbilities? = null

    /** 지금 플레이 공룡 id(안내 말풍선을 봤다고 남길 때). */
    private var currentSpeciesId: String? = null

    /** 화면에 보이는 땅 길이(m). 화면 폭을 알기 전에는 기본 10m. */
    private var viewWidth: Double = GameConfig.Runner.Size.VIEW_WIDTH

    private var engine = newEngine()

    /** 그리기용 월드. [다시하기] 를 하면 새 판으로 바뀐다. 메인 스레드에서만 읽는다. */
    val world: RunnerWorldView get() = engine

    private val timestep = FixedTimestep(Physics.STEP_SECONDS, Physics.MAX_FRAME_SECONDS)

    /** 그릴 때 "직전 스텝 → 현재 스텝" 보간 비율. 판이 끝나면 마지막 스텝 그대로(1). */
    var renderAlpha: Float = 1f
        private set

    private data class Session(
        val phase: RunnerPhase = RunnerPhase.Ready,
        val runId: Int = 0,
        val distanceMeters: Int = 0,
        val coins: Int = 0,
        val ability: RunnerAbilityHud? = null,
        val abilityReady: Boolean = false,
        val abilityRunning: Boolean = false,
        val shields: Int = 0,
        val revives: Int = 0,
        val affectionGains: List<AffectionGainUi> = emptyList(),
        val obstacleHint: ObstacleHintAction? = null,
    )

    private val session = MutableStateFlow(Session())

    /** 플레이 공룡 id: 디버그 메뉴에서 고른 공룡, 아니면 고른 플레이 캐릭터. */
    private val speciesId: Flow<String?> =
        savedStateHandle.get<String>(RunnerRoute.DEBUG_SPECIES_ID_KEY)?.let { flowOf(it) }
            ?: observePlayCharacter().map { it?.id }

    val uiState: StateFlow<RunnerUiState> = combine(
        session,
        speciesId,
        miniGameRecordRepository.bestScore(MiniGameType.RUNNER),
        abilityTips.seenSpeciesIds,
    ) { s, characterId, best, seenTips ->
        RunnerUiState(
            phase = s.phase,
            runId = s.runId,
            distanceMeters = s.distanceMeters,
            coins = s.coins,
            bestScore = best,
            characterSpeciesId = characterId,
            ability = s.ability,
            abilityReady = s.abilityReady,
            abilityRunning = s.abilityRunning,
            shields = s.shields,
            revives = s.revives,
            affectionGains = s.affectionGains,
            // 명세 12-2: 그 공룡으로 처음 할 때 한 번만, 시작 전에.
            showAbilityTip = s.phase == RunnerPhase.Ready && s.ability != null &&
                characterId != null && characterId !in seenTips,
            obstacleHint = s.obstacleHint.takeIf { s.phase == RunnerPhase.Playing },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = RunnerUiState(),
    )

    private val phase: RunnerPhase get() = session.value.phase
    private var countdownJob: Job? = null

    /** 쿨타임 진행(0 → 1). 버튼 둘레를 그리기 단계에서 읽는다(프레임마다 화면을 다시 구성하지 않게). */
    val abilityCooldownProgress: Float get() = engine.abilities.cooldownProgress.toFloat()

    /** 켜져 있는 능력의 남은 시간 비율(1 → 0). */
    val abilityRunningProgress: Float get() = engine.abilities.runningProgress.toFloat()

    init {
        viewModelScope.launch {
            tutorialHints.done.collect { done ->
                obstacleHintDone = TutorialHint.RUNNER_OBSTACLE in done || obstacleClearedHere
            }
        }
        // 16-2 함께 놀기: 정산 뒤 AffectionTracker 가 호감도를 올리면 결과 팝업에 "○○와 더 친해졌어요! ♥ +1".
        viewModelScope.launch {
            gameEventBus.events.filterIsInstance<GameEvent.AffectionGained>()
                .filter { it.source == AffectionSource.RUN }
                .collect { event ->
                    val names = runCatching { dinosaurCatalog.getAll().associate { it.id to it.nameKo } }.getOrDefault(emptyMap())
                    val gains = event.changes.map { it.toGainUi(names[it.speciesId] ?: it.speciesId) }
                    session.update { it.copy(affectionGains = gains) }
                }
        }
        viewModelScope.launch {
            speciesId.distinctUntilChanged().collect { id ->
                currentSpeciesId = id
                character = id?.let { frameBounds.runnerCharacter(it) } ?: RunnerCharacter.Fallback
                engine.character = character
                abilities = id?.let { runCatching { abilityCatalog.get(it) }.getOrNull() }
                val hud = abilities?.let {
                    RunnerAbilityHud(
                        name = it.name,
                        description = it.description,
                        activeType = it.activeAbility?.type,
                        passiveTypes = it.passiveAbilities.map { a -> a.type },
                        bonusItem = it.runnerAbilities.firstNotNullOfOrNull { a -> a.params.item },
                    )
                }
                session.update { it.copy(ability = hud) }
                // 아직 시작 전이면 새 능력으로 판을 다시 만든다.
                if (phase == RunnerPhase.Ready) {
                    engine = newEngine()
                    updateHud()
                }
            }
        }
    }

    fun onEvent(event: RunnerUiEvent) {
        when (event) {
            RunnerUiEvent.Jump -> when (phase) {
                RunnerPhase.Ready -> startRun()
                RunnerPhase.Playing -> engine.jump()
                else -> Unit
            }
            // 결정: 뗀 것은 단계와 상관없이 전한다 → 일시정지 중에 손을 떼도 "누르고 있음" 이 남지 않는다.
            RunnerUiEvent.JumpReleased -> engine.releaseJump()
            RunnerUiEvent.SlidePressed -> when (phase) {
                RunnerPhase.Ready -> startRun()
                RunnerPhase.Playing -> engine.pressSlide()
                else -> Unit
            }
            RunnerUiEvent.SlideReleased -> engine.releaseSlide()
            // 능력 버튼은 달리는 중에만. 시작 버튼 역할은 하지 않는다(점프·슬라이딩 버튼으로 시작).
            RunnerUiEvent.AbilityPressed -> if (phase == RunnerPhase.Playing) engine.activateAbility()
            RunnerUiEvent.PauseClicked, RunnerUiEvent.AppPaused -> pause()
            RunnerUiEvent.ResumeClicked -> resume()
            RunnerUiEvent.QuitClicked -> if (phase == RunnerPhase.Paused) finishRun(crashed = false, quit = true)
            RunnerUiEvent.RetryClicked -> if (phase is RunnerPhase.Result) retry()
            is RunnerUiEvent.ViewSized -> {
                viewWidth = RunnerViewport.forWidth(event.widthPx).viewWidthMeters
                engine.setViewWidth(viewWidth)
            }
        }
    }

    /** 화면 프레임마다 한 번. [frameTimeNanos] = withFrameNanos 의 프레임 시각. */
    fun onFrame(frameTimeNanos: Long) {
        if (phase != RunnerPhase.Playing) return
        val steps = timestep.advance(frameTimeNanos)
        repeat(steps) {
            if (!engine.isOver) engine.step(Physics.STEP_SECONDS)
        }
        renderAlpha = if (engine.isOver) 1f else timestep.alpha.toFloat()
        playEvents()
        updateObstacleHint()
        updateHud()
        if (engine.isOver) finishRun(crashed = true)
    }

    private fun startRun() {
        // 안내를 본 채로 시작했다 → 이 공룡은 다음부터 안내하지 않는다.
        if (uiState.value.showAbilityTip) currentSpeciesId?.let { id -> viewModelScope.launch { abilityTips.markSeen(id) } }
        timestep.reset()
        engine.resume()
        setPhase(RunnerPhase.Playing)
    }

    private fun pause() {
        if (phase != RunnerPhase.Playing && phase !is RunnerPhase.Countdown) return
        countdownJob?.cancel()
        // 능력의 쿨타임·지속시간도 함께 멈춘다(명세 12-6).
        engine.pause()
        setPhase(RunnerPhase.Paused)
    }

    private fun resume() {
        if (phase != RunnerPhase.Paused) return
        countdownJob = viewModelScope.launch {
            for (secondsLeft in GameConfig.Runner.RESUME_COUNTDOWN downTo 1) {
                setPhase(RunnerPhase.Countdown(secondsLeft))
                delay(GameConfig.Runner.RESUME_COUNTDOWN_STEP_MILLIS)
            }
            // 쉬는 동안 흐른 시간은 계산하지 않는다.
            timestep.reset()
            engine.resume()
            setPhase(RunnerPhase.Playing)
        }
    }

    /**
     * 판을 끝내고 한 번만 정산한다. 정산(DB 쓰기)은 앱 스코프에서 해서 화면을 떠나도 취소되지 않는다.
     * 부딪혔으면 [GameConfig.Runner.CRASH_PAUSE_MILLIS] 동안 멈춘 화면을 보여 준 뒤 결과 팝업을 띄운다.
     * @param quit 일시정지에서 [그만하기] 로 끝냈다 → 달린 만큼 보상은 받지만 호감도는 오르지 않는다(D-299).
     */
    private fun finishRun(crashed: Boolean, quit: Boolean = false) {
        if (phase == RunnerPhase.Finishing || phase is RunnerPhase.Result) return
        countdownJob?.cancel()
        if (!crashed) engine.end()
        setPhase(RunnerPhase.Finishing)

        val run = RunnerRunResult(
            distanceMeters = engine.distanceMeters,
            coins = engine.coinsCollected,
            distanceRewardScale = engine.distanceRewardScale,
            bonusGold = engine.bonusGold,
        )
        // 함께 뛴 공룡을 정산에 실어 보낸다 → 호감도 +1(16-2, AffectionTracker). 게임 코드는 호감도를 모른다.
        // 결정(D-299, 사용자 요청): [그만하기] 로 끝낸 판은 "1판 끝내기" 가 아니라서 공룡을 싣지 않는다 → 호감도·결과 한 줄 없음.
        // 결정(D-302, 사용자 요청): 50m 를 넘게 달리지 못한 판도 싣지 않는다.
        val partner = affectionPartner(currentSpeciesId, run.distanceMeters, quit)
        session.update { it.copy(affectionGains = emptyList()) }
        val settlement = applicationScope.async { runCatching { settleRunnerGame(run, partner) }.getOrNull() }
        viewModelScope.launch {
            if (crashed) delay(GameConfig.Runner.CRASH_PAUSE_MILLIS)
            val settled = settlement.await()
            setPhase(RunnerPhase.Result(run, settled))
            // FN-ECON-003 "기록 달성!" 축하 소리(다이아는 정산에서 이미 지급).
            gameEventBus.send(
                GameEvent.MiniGameResultShown(MiniGame.RUNNER, success = true, milestone = settled?.milestones?.isNotEmpty() == true),
            )
        }
    }

    private fun newEngine(): RunnerEngine = RunnerEngine(
        random,
        character = character,
        abilityEngine = RunnerAbilityEngine.forAbilities(abilities, random),
    ).also { it.setViewWidth(viewWidth) }

    private fun retry() {
        engine = newEngine()
        timestep.reset()
        renderAlpha = 1f
        session.update { Session(phase = RunnerPhase.Ready, runId = it.runId + 1, ability = it.ability) }
        updateHud()
    }

    private fun playEvents() {
        for (event in engine.drainEvents()) {
            // 소리는 SoundEffectsListener 가 이 이벤트를 보고 낸다(능력 사용은 어떤 능력인지 함께 보낸다).
            val abilityType = if (event == RunnerEvent.ABILITY_USE) engine.abilities.activeType else null
            gameEventBus.send(GameEvent.RunnerAction(event, abilityType))
            when (event) {
                RunnerEvent.CRASH, RunnerEvent.SHIELD_BREAK, RunnerEvent.REVIVE -> hapticManager.perform(HapticType.BUMP)
                // FN-ECON-002 "액티브 능력 2번 사용하기".
                RunnerEvent.ABILITY_USE -> gameEventBus.send(GameEvent.AbilityUsed)
                else -> Unit
            }
        }
    }

    /** HUD 값은 바뀔 때만 내보낸다 → 프레임마다 화면을 다시 구성하지 않는다. */
    private fun updateHud() {
        val a = engine.abilities
        val next = session.value.copy(
            distanceMeters = engine.distanceMeters,
            coins = engine.coinsCollected,
            abilityReady = a.isReady,
            abilityRunning = a.runningType != null,
            shields = a.shields,
            revives = a.revives,
        )
        if (next != session.value) session.value = next
    }

    /** 첫 장애물 손가락 안내(R-6, D-322): 다가오는 장애물에 맞는 버튼을 가리키고, 처음 피해 넘기면 끝낸다. */
    private fun updateObstacleHint() {
        if (obstacleHintDone) {
            if (session.value.obstacleHint != null) session.update { it.copy(obstacleHint = null) }
            return
        }
        if (ObstacleHintRules.clearedObstacle(engine)) {
            obstacleHintDone = true
            obstacleClearedHere = true
            session.update { it.copy(obstacleHint = null) }
            applicationScope.launch { runCatching { tutorialHints.markDone(TutorialHint.RUNNER_OBSTACLE) } }
            return
        }
        val hint = ObstacleHintRules.hintFor(engine)
        if (hint != session.value.obstacleHint) session.update { it.copy(obstacleHint = hint) }
    }

    private fun setPhase(phase: RunnerPhase) = session.update { it.copy(phase = phase) }

    internal companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /**
         * 정산에 실어 호감도를 올릴 공룡(16-2 함께 놀기). [그만하기] 로 끝냈거나(D-299) 실제로 달린 거리가
         * [GameConfig.Affection.RUN_MIN_DISTANCE_METERS] 보다 짧으면(D-302) null → 호감도가 오르지 않는다.
         */
        fun affectionPartner(speciesId: String?, distanceMeters: Int, quit: Boolean): String? =
            speciesId.takeIf { !quit && distanceMeters >= GameConfig.Affection.RUN_MIN_DISTANCE_METERS }
    }
}
