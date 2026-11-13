package com.dinohatchery.feature.minigame.meteor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.domain.logic.meteor.MeteorGame
import com.dinohatchery.domain.logic.meteor.MeteorPhase
import com.dinohatchery.domain.logic.meteor.MeteorTapResult
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.usecase.SettleMeteorGameUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 3.3 운석 부수기 (FN-GAME-002).
 *
 * 흐름: 운석 탭 → [MeteorGame.tap](1초 10회 제한·시간 반영) → 효과음·진동·연출 → 단단함 0 이면 성공.
 * 화면 프레임마다 [onFrame] → [MeteorGame.advance] → 15초가 지나면 실패. 끝나면 [SettleMeteorGameUseCase] 로
 * 한 번만 정산 → 결과 팝업(3.4).
 *
 * 결정: 시간은 단조 시계(Clock.elapsedRealtimeMillis)로 잰다(탭 제한 D-044 와 같은 시계). 게임은 ViewModel 이 들고 있어
 * 화면 구성이 바뀌어도 이어지고, 진행 중인 판은 저장하지 않는다(러너 D-083 과 같음).
 */
@HiltViewModel
class MeteorViewModel @Inject constructor(
    private val settleMeteorGame: SettleMeteorGameUseCase,
    miniGameRecordRepository: MiniGameRecordRepository,
    private val soundManager: SoundManager,
    private val hapticManager: HapticManager,
    private val clock: Clock,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private var game = MeteorGame()

    /** 남은 시간 비율(1 → 0). 시간 막대를 그릴 때 프레임마다 읽는다. 메인 스레드에서만 읽는다. */
    val timeFraction: Float get() = game.remainingMillis.toFloat() / game.timeLimitMillis

    private val session = MutableStateFlow(Session())

    val uiState: StateFlow<MeteorUiState> = combine(
        session,
        miniGameRecordRepository.bestScore(MiniGameType.METEOR),
    ) { s, best ->
        MeteorUiState(
            phase = s.phase,
            runId = s.runId,
            durability = game.durability,
            remainingDurability = s.remainingDurability,
            crackStage = s.crackStage,
            secondsLeft = s.secondsLeft,
            isTimerWarning = s.isTimerWarning,
            bestClearMillis = best.takeIf { it > 0 },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MeteorUiState(),
    )

    // 구독자가 없을 때(화면이 멈춤) 생긴 연출은 버린다 → 돌아왔을 때 지난 조각이 몰아서 튀지 않는다.
    private val _effects = MutableSharedFlow<MeteorEffect>(
        extraBufferCapacity = EFFECT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<MeteorEffect> = _effects.asSharedFlow()

    private val phase: MeteorScreenPhase get() = session.value.phase

    fun onEvent(event: MeteorUiEvent) {
        when (event) {
            is MeteorUiEvent.MeteorTapped -> tap(event.x, event.y)
            MeteorUiEvent.PauseClicked -> pause(userRequested = true)
            MeteorUiEvent.AppPaused -> pause(userRequested = false)
            MeteorUiEvent.ResumeClicked -> resume()
            MeteorUiEvent.RetryClicked -> if (phase is MeteorScreenPhase.Result) retry()
        }
    }

    /** 화면 프레임마다 한 번(하는 중일 때만): 흐른 시간을 반영하고 시간이 다 됐으면 끝낸다. */
    fun onFrame() {
        if (phase != MeteorScreenPhase.Playing) return
        if (game.advance(clock.elapsedRealtimeMillis())) timeUp() else updateHud()
    }

    private fun tap(x: Float, y: Float) {
        if (phase !is MeteorScreenPhase.Ready && phase != MeteorScreenPhase.Playing) return
        when (val result = game.tap(clock.elapsedRealtimeMillis())) {
            MeteorTapResult.Ignored -> Unit
            is MeteorTapResult.Hit -> {
                if (result.crackStageChanged) {
                    soundManager.play(SoundEffect.Crack)
                    hapticManager.perform(HapticType.CRACK)
                } else {
                    soundManager.play(SoundEffect.Tap)
                    hapticManager.perform(HapticType.TAP)
                }
                _effects.tryEmit(MeteorEffect.Hit(x = x, y = y, strong = result.crackStageChanged))
            }
            MeteorTapResult.Broken -> {
                soundManager.play(SoundEffect.Smash)
                hapticManager.perform(HapticType.HATCH)
                _effects.tryEmit(MeteorEffect.Broken)
                updateHud()
                finish()
                return
            }
            MeteorTapResult.TimeUp -> {
                timeUp()
                return
            }
        }
        // 첫 탭(또는 쉬었다 누른 탭)으로 시간이 흐르기 시작했다. 탭 제한에 걸린 탭이어도 엔진은 시작했으므로 맞춘다.
        if (game.phase == MeteorPhase.PLAYING && phase is MeteorScreenPhase.Ready) setPhase(MeteorScreenPhase.Playing)
        updateHud()
    }

    private fun timeUp() {
        soundManager.play(SoundEffect.Fail)
        hapticManager.perform(HapticType.BUMP)
        _effects.tryEmit(MeteorEffect.TimeUp)
        updateHud()
        finish()
    }

    /**
     * 결정: 하는 중 → 쉬는 팝업. 쉬었다 이어 하려고 기다리는 중에 뒤로 가기·일시정지를 누르면 팝업을 다시 띄운다
     * (그만하기를 고를 수 있게). 앱이 화면 밖으로 간 것만으로는 기다리는 중에 팝업을 띄우지 않는다(시간이 안 흐르므로).
     */
    private fun pause(userRequested: Boolean) {
        when (val p = phase) {
            MeteorScreenPhase.Playing -> {
                game.pause(clock.elapsedRealtimeMillis())
                if (game.phase == MeteorPhase.TIME_UP) timeUp() else setPhase(MeteorScreenPhase.Paused)
            }
            is MeteorScreenPhase.Ready -> if (userRequested && p.isResume) setPhase(MeteorScreenPhase.Paused)
            else -> Unit
        }
    }

    /** [계속하기]: 다음 탭부터 시간이 다시 흐른다(쉬는 동안의 시간은 세지 않는다). */
    private fun resume() {
        if (phase != MeteorScreenPhase.Paused) return
        game.resume()
        setPhase(MeteorScreenPhase.Ready(isResume = true))
    }

    /**
     * 판을 끝내고 한 번만 정산한다. 정산(DB 쓰기)은 앱 스코프에서 해서 화면을 떠나도 취소되지 않는다.
     * [GameConfig.Meteor.FINISH_PAUSE_MILLIS] 동안 부서지는(또는 시간 끝) 연출을 보여 준 뒤 결과 팝업을 띄운다.
     */
    private fun finish() {
        if (phase is MeteorScreenPhase.Finishing || phase is MeteorScreenPhase.Result) return
        val run = game.result()
        setPhase(MeteorScreenPhase.Finishing(broken = run.broken))
        val settlement = applicationScope.async { runCatching { settleMeteorGame(run) }.getOrNull() }
        viewModelScope.launch {
            delay(GameConfig.Meteor.FINISH_PAUSE_MILLIS)
            setPhase(MeteorScreenPhase.Result(run, settlement.await()))
        }
    }

    private fun retry() {
        game = MeteorGame()
        session.update { Session(runId = it.runId + 1) }
    }

    /** 숫자 표시는 바뀔 때만 내보낸다 → 프레임마다 화면을 다시 구성하지 않는다. */
    private fun updateHud() {
        val remaining = game.remainingMillis
        val seconds = MeteorUiState.secondsCeil(remaining)
        val warning = game.hasStarted && game.phase != MeteorPhase.BROKEN &&
            remaining <= GameConfig.Meteor.TIMER_WARNING_MILLIS
        val durability = game.remainingDurability
        val crack = game.crackStage
        val s = session.value
        if (s.secondsLeft != seconds || s.isTimerWarning != warning ||
            s.remainingDurability != durability || s.crackStage != crack
        ) {
            session.update {
                it.copy(secondsLeft = seconds, isTimerWarning = warning, remainingDurability = durability, crackStage = crack)
            }
        }
    }

    private fun setPhase(phase: MeteorScreenPhase) = session.update { it.copy(phase = phase) }

    private data class Session(
        val phase: MeteorScreenPhase = MeteorScreenPhase.Ready(isResume = false),
        val runId: Int = 0,
        val remainingDurability: Int = GameConfig.Meteor.DURABILITY,
        val crackStage: CrackStage = CrackStage.NONE,
        val secondsLeft: Int = MeteorUiState.secondsCeil(GameConfig.Meteor.TIME_LIMIT_MILLIS),
        val isTimerWarning: Boolean = false,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val EFFECT_BUFFER = 16
    }
}
