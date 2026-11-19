package com.dinohatchery.feature.minigame.runner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.domain.logic.FixedTimestep
import com.dinohatchery.core.designsystem.dino.DinoFrameBoundsSource
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.domain.logic.runner.RunnerEngine
import com.dinohatchery.domain.logic.runner.RunnerEvent
import com.dinohatchery.domain.logic.runner.RunnerViewport
import com.dinohatchery.domain.logic.runner.RunnerWorldView
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.usecase.ObservePlayCharacterUseCase
import com.dinohatchery.domain.usecase.SettleRunnerGameUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

/**
 * 3.2 공룡 러닝 (FN-GAME-001).
 *
 * 프레임 흐름: 화면의 withFrameNanos 루프 → [onFrame] → [FixedTimestep] 이 정한 횟수만큼 [RunnerEngine.step]
 * → 효과음·진동 → HUD 숫자 갱신. 그림은 화면이 [world] 를 직접 읽어 그린다.
 * 부딪히면(또는 그만하기) → [SettleRunnerGameUseCase] 로 한 번만 정산 → 결과 팝업(3.4).
 *
 * 결정: 엔진은 ViewModel 이 들고 있어 화면 구성이 바뀌어도(글자 크기 변경 등) 판이 이어진다.
 * 진행 중인 판은 저장하지 않는다(앱이 완전히 꺼지면 그 판은 보상 없이 사라진다).
 * 플레이 공룡이 정해지면 그 공룡의 도트 프레임(불투명 픽셀 영역)으로 엔진의 공룡 모양·히트박스를 정한다(결정 D-212).
 */
@HiltViewModel
class RunnerViewModel @Inject constructor(
    private val settleRunnerGame: SettleRunnerGameUseCase,
    observePlayCharacter: ObservePlayCharacterUseCase,
    miniGameRecordRepository: MiniGameRecordRepository,
    private val soundManager: SoundManager,
    private val hapticManager: HapticManager,
    private val frameBounds: DinoFrameBoundsSource,
    private val random: Random,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    /** 플레이 공룡 모양. 그림을 불러오기 전에는 보통 크기 공룡. */
    private var character: RunnerCharacter = RunnerCharacter.Fallback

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
    )

    private val session = MutableStateFlow(Session())

    val uiState: StateFlow<RunnerUiState> = combine(
        session,
        observePlayCharacter(),
        miniGameRecordRepository.bestScore(MiniGameType.RUNNER),
    ) { s, character, best ->
        RunnerUiState(
            phase = s.phase,
            runId = s.runId,
            distanceMeters = s.distanceMeters,
            coins = s.coins,
            bestScore = best,
            characterSpeciesId = character?.id,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = RunnerUiState(),
    )

    private val phase: RunnerPhase get() = session.value.phase
    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            observePlayCharacter().map { it?.id }.distinctUntilChanged().collect { speciesId ->
                character = speciesId?.let { frameBounds.runnerCharacter(it) } ?: RunnerCharacter.Fallback
                engine.character = character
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
            RunnerUiEvent.SlidePressed -> when (phase) {
                RunnerPhase.Ready -> startRun()
                RunnerPhase.Playing -> engine.pressSlide()
                else -> Unit
            }
            // 결정: 뗀 것은 단계와 상관없이 전한다 → 일시정지 중에 손을 떼도 "누르고 있음" 이 남지 않는다.
            RunnerUiEvent.SlideReleased -> engine.releaseSlide()
            RunnerUiEvent.PauseClicked, RunnerUiEvent.AppPaused -> pause()
            RunnerUiEvent.ResumeClicked -> resume()
            RunnerUiEvent.QuitClicked -> if (phase == RunnerPhase.Paused) finishRun(crashed = false)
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
        updateHud()
        if (engine.isOver) finishRun(crashed = true)
    }

    private fun startRun() {
        timestep.reset()
        setPhase(RunnerPhase.Playing)
    }

    private fun pause() {
        if (phase != RunnerPhase.Playing && phase !is RunnerPhase.Countdown) return
        countdownJob?.cancel()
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
            setPhase(RunnerPhase.Playing)
        }
    }

    /**
     * 판을 끝내고 한 번만 정산한다. 정산(DB 쓰기)은 앱 스코프에서 해서 화면을 떠나도 취소되지 않는다.
     * 부딪혔으면 [GameConfig.Runner.CRASH_PAUSE_MILLIS] 동안 멈춘 화면을 보여 준 뒤 결과 팝업을 띄운다.
     */
    private fun finishRun(crashed: Boolean) {
        if (phase == RunnerPhase.Finishing || phase is RunnerPhase.Result) return
        countdownJob?.cancel()
        if (!crashed) engine.end()
        setPhase(RunnerPhase.Finishing)

        val run = RunnerRunResult(distanceMeters = engine.distanceMeters, coins = engine.coinsCollected)
        val settlement = applicationScope.async { runCatching { settleRunnerGame(run) }.getOrNull() }
        viewModelScope.launch {
            if (crashed) delay(GameConfig.Runner.CRASH_PAUSE_MILLIS)
            setPhase(RunnerPhase.Result(run, settlement.await()))
        }
    }

    private fun newEngine(): RunnerEngine =
        RunnerEngine(random, character = character).also { it.setViewWidth(viewWidth) }

    private fun retry() {
        engine = newEngine()
        timestep.reset()
        renderAlpha = 1f
        session.update { Session(phase = RunnerPhase.Ready, runId = it.runId + 1) }
    }

    private fun playEvents() {
        for (event in engine.drainEvents()) {
            when (event) {
                RunnerEvent.JUMP -> soundManager.play(SoundEffect.Jump)
                RunnerEvent.COIN -> soundManager.play(SoundEffect.Coin)
                RunnerEvent.CRASH -> {
                    soundManager.play(SoundEffect.Fail)
                    hapticManager.perform(HapticType.BUMP)
                }
            }
        }
    }

    /** HUD 숫자는 바뀔 때만 내보낸다 → 프레임마다 화면을 다시 구성하지 않는다. */
    private fun updateHud() {
        val meters = engine.distanceMeters
        val coins = engine.coinsCollected
        val current = session.value
        if (current.distanceMeters != meters || current.coins != coins) {
            session.update { it.copy(distanceMeters = meters, coins = coins) }
        }
    }

    private fun setPhase(phase: RunnerPhase) = session.update { it.copy(phase = phase) }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
