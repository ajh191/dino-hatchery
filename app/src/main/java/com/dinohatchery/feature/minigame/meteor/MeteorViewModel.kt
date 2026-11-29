package com.dinohatchery.feature.minigame.meteor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.core.designsystem.component.toGainUi
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusCalculator
import com.dinohatchery.domain.ability.MeteorPoint
import com.dinohatchery.domain.ability.MeteorWeakSpot
import com.dinohatchery.domain.logic.meteor.MeteorGame
import com.dinohatchery.domain.logic.meteor.MeteorPhase
import com.dinohatchery.domain.logic.meteor.MeteorTapResult
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.MiniGame
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.usecase.ObservePlayCharacterUseCase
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 3.3 운석 부수기 (FN-GAME-002) + 플레이 공룡의 운석 보너스 (명세 12-4).
 *
 * 흐름: 운석 탭 → [MeteorGame.tap](1초 20회 제한·시간 반영) → 효과음·진동·연출 → 단단함 0 이면 성공.
 * 화면 프레임마다 [onFrame] → [MeteorGame.advance](HELPER 자동 탭 포함) → 15초(+TIME)가 지나면 실패.
 * 끝나면 [SettleMeteorGameUseCase] 로 한 번만 정산 → 결과 팝업(3.4).
 *
 * 결정: 시간은 단조 시계(Clock.elapsedRealtimeMillis)로 잰다(탭 제한 D-044 와 같은 시계). 게임은 ViewModel 이 들고 있어
 * 화면 구성이 바뀌어도 이어지고, 진행 중인 판은 저장하지 않는다(러너 D-083 과 같음).
 * 보너스는 [MeteorBonusCalculator] 하나로 게임에 넘긴다 → 이 화면에도 보너스 종류별 if 문이 없다. 공룡 정보가
 * 첫 탭보다 늦게 도착하면 아직 시작 전인 판을 그 공룡 보너스로 새로 만든다(러너와 같은 방식).
 */
@HiltViewModel
class MeteorViewModel @Inject constructor(
    private val settleMeteorGame: SettleMeteorGameUseCase,
    miniGameRecordRepository: MiniGameRecordRepository,
    observePlayCharacter: ObservePlayCharacterUseCase,
    private val abilityCatalog: AbilityCatalogRepository,
    private val gameEventBus: GameEventBus,
    private val hapticManager: HapticManager,
    private val clock: Clock,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    dinosaurCatalog: DinosaurCatalogRepository,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    /** 플레이 공룡: 디버그 메뉴에서 고른 공룡(보유하지 않아도), 아니면 고른 플레이 캐릭터(결정 D-223과 같음). */
    private val character = savedStateHandle.get<String>(MeteorRoute.DEBUG_SPECIES_ID_KEY)
        ?.let { id -> flow { emit(dinosaurCatalog.get(id)) } }
        ?: observePlayCharacter()

    /** 플레이 공룡의 운석 보너스. 불러오기 전에는 없음. */
    private var bonus: MeteorBonus? = null

    private var game = newGame()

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
            characterSpeciesId = s.characterSpeciesId,
            characterName = s.characterName,
            meteorBonus = s.meteorBonus,
            timeLimitMillis = s.timeLimitMillis,
            tapsToBreak = s.tapsToBreak,
            weakSpot = s.weakSpot,
            combo = s.combo,
            isFinisherActive = s.isFinisherActive,
            affectionGains = s.affectionGains,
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

    init {
        // 16-2 함께 놀기: 정산 뒤 AffectionTracker 가 호감도를 올리면 결과 팝업에 "○○와 더 친해졌어요! ♥ +1".
        viewModelScope.launch {
            gameEventBus.events.filterIsInstance<GameEvent.AffectionGained>()
                .filter { it.source == AffectionSource.METEOR }
                .collect { event ->
                    session.update { s ->
                        s.copy(affectionGains = event.changes.map { it.toGainUi(s.characterName ?: it.speciesId) })
                    }
                }
        }
        viewModelScope.launch {
            character.distinctUntilChanged().collect { species ->
                bonus = species?.let { runCatching { abilityCatalog.get(it.id) }.getOrNull()?.meteorBonus }
                session.update {
                    it.copy(characterSpeciesId = species?.id, characterName = species?.nameKo, meteorBonus = bonus)
                }
                // 아직 첫 탭 전이면 새 보너스로 판을 다시 만든다.
                if (!game.hasStarted && phase == MeteorScreenPhase.Ready(isResume = false)) {
                    game = newGame(session.value.runId)
                    session.update { it.withGame(game) }
                }
            }
        }
    }

    fun onEvent(event: MeteorUiEvent) {
        when (event) {
            is MeteorUiEvent.MeteorTapped -> tap(event)
            MeteorUiEvent.PauseClicked -> pause(userRequested = true)
            MeteorUiEvent.AppPaused -> pause(userRequested = false)
            MeteorUiEvent.ResumeClicked -> resume()
            MeteorUiEvent.RetryClicked -> if (phase is MeteorScreenPhase.Result) retry()
        }
    }

    /** 화면 프레임마다 한 번(하는 중일 때만): 흐른 시간을 반영하고(공룡의 자동 탭 포함) 끝났으면 끝낸다. */
    fun onFrame() {
        if (phase != MeteorScreenPhase.Playing) return
        val crackBefore = game.crackStage
        val timeUp = game.advance(clock.elapsedRealtimeMillis())
        playHelperHits(crackBefore)
        when {
            game.phase == MeteorPhase.BROKEN -> broken()
            timeUp -> timeUp()
            else -> updateHud()
        }
    }

    private fun tap(event: MeteorUiEvent.MeteorTapped) {
        if (phase !is MeteorScreenPhase.Ready && phase != MeteorScreenPhase.Playing) return
        val crackBefore = game.crackStage
        val result = game.tap(clock.elapsedRealtimeMillis(), MeteorPoint(event.fx, event.fy))
        // 탭 직전 시간을 반영하며 공룡이 두드린 것부터 보여 준다.
        playHelperHits(crackBefore)
        when (result) {
            MeteorTapResult.Ignored -> Unit
            is MeteorTapResult.Hit -> {
                gameEventBus.send(
                    GameEvent.MeteorHit(
                        crackStageChanged = result.crackStageChanged,
                        weakSpot = result.weakSpotHit,
                        comboStageUp = result.comboStageUp,
                    ),
                )
                val strong = result.crackStageChanged || result.weakSpotHit
                hapticManager.perform(if (strong) HapticType.CRACK else HapticType.TAP)
                _effects.tryEmit(MeteorEffect.Hit(x = event.x, y = event.y, strong = strong, weakSpot = result.weakSpotHit))
            }
            MeteorTapResult.Broken -> {
                broken()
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

    /** HELPER: 공룡이 자동으로 두드린 만큼 연출(공룡 폴짝 + 운석이 맞음). 마지막 것만 균열 변화를 알린다. */
    private fun playHelperHits(crackBefore: CrackStage) {
        val hits = game.drainHelperHits()
        if (hits == 0) return
        val strong = game.crackStage != crackBefore
        repeat(hits) { i -> _effects.tryEmit(MeteorEffect.HelperHit(strong = strong && i == hits - 1)) }
        if (game.phase == MeteorPhase.BROKEN) return
        gameEventBus.send(GameEvent.MeteorHit(crackStageChanged = strong, byHelper = true))
    }

    private fun broken() {
        gameEventBus.send(GameEvent.MeteorBroken)
        hapticManager.perform(HapticType.HATCH)
        _effects.tryEmit(MeteorEffect.Broken)
        updateHud()
        finish()
    }

    private fun timeUp() {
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
                val crackBefore = game.crackStage
                game.pause(clock.elapsedRealtimeMillis())
                playHelperHits(crackBefore)
                when (game.phase) {
                    MeteorPhase.TIME_UP -> timeUp()
                    MeteorPhase.BROKEN -> broken()
                    else -> setPhase(MeteorScreenPhase.Paused)
                }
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
        // 함께 한 공룡을 정산에 실어 보낸다 → 호감도 +1(16-2, AffectionTracker).
        // 결정(D-300, 사용자 요청): 시간 안에 못 부순 판은 공룡을 싣지 않는다 → 호감도·결과 한 줄 없음(실패 보상 골드 30 은 그대로).
        val partner = if (run.broken) session.value.characterSpeciesId else null
        session.update { it.copy(affectionGains = emptyList()) }
        val settlement = applicationScope.async { runCatching { settleMeteorGame(run, partner) }.getOrNull() }
        viewModelScope.launch {
            delay(GameConfig.Meteor.FINISH_PAUSE_MILLIS)
            setPhase(MeteorScreenPhase.Result(run, settlement.await()))
            gameEventBus.send(GameEvent.MiniGameResultShown(MiniGame.METEOR, success = run.broken))
        }
    }

    /** 결정(D-285): 약점 위치는 시드 고정 + 판 번호 → 다시하기마다 자리가 바뀌고, 같은 판은 늘 같다(테스트 가능). */
    private fun newGame(runId: Int = 0): MeteorGame =
        MeteorGame(bonus = MeteorBonusCalculator(bonus, GameConfig.Ability.Meteor.WEAK_SPOT_SEED + runId))

    private fun retry() {
        game = newGame(session.value.runId + 1)
        session.update {
            Session(
                runId = it.runId + 1,
                characterSpeciesId = it.characterSpeciesId,
                characterName = it.characterName,
                meteorBonus = it.meteorBonus,
            ).withGame(game)
        }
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
        // 마지막 3초: 1초마다 째깍 (명세 14-4 timer_tick, FN-GAME-002 타이머 강조와 함께).
        if (warning && seconds > 0 && (seconds != s.secondsLeft || !s.isTimerWarning)) {
            gameEventBus.send(GameEvent.MeteorTimerTick(seconds))
        }
        val weakSpot = game.weakSpot
        val combo = game.combo
        val finisher = game.isFinisherActive && game.phase != MeteorPhase.BROKEN
        // FINISHER: 마무리 구간이 시작되는 순간 한 번 알린다(운석 반짝 + 효과음).
        if (finisher && !s.isFinisherActive) gameEventBus.send(GameEvent.MeteorFinisherStarted)
        if (s.secondsLeft != seconds || s.isTimerWarning != warning ||
            s.remainingDurability != durability || s.crackStage != crack ||
            s.weakSpot != weakSpot || s.combo != combo || s.isFinisherActive != finisher
        ) {
            session.update {
                it.copy(
                    secondsLeft = seconds,
                    isTimerWarning = warning,
                    remainingDurability = durability,
                    crackStage = crack,
                    weakSpot = weakSpot,
                    combo = combo,
                    isFinisherActive = finisher,
                )
            }
        }
    }

    private fun setPhase(phase: MeteorScreenPhase) = session.update { it.copy(phase = phase) }

    /** 새 판의 제한 시간·필요한 탭 수를 화면에 맞춘다. */
    private fun Session.withGame(game: MeteorGame): Session = copy(
        remainingDurability = game.remainingDurability,
        secondsLeft = MeteorUiState.secondsCeil(game.remainingMillis),
        timeLimitMillis = game.timeLimitMillis,
        tapsToBreak = tapsToBreak(game.durability),
        weakSpot = game.weakSpot,
        combo = 0,
        isFinisherActive = false,
    )

    /**
     * 혼자 쉬지 않고 두드려서 부수는 데 필요한 탭 수. 새 계산기로 콤보가 이어지는 간격으로 세어 본다
     * → COMBO·FINISHER·BITE 가 그대로 반영된다. 약점(WEAK_SPOT)은 맞힐지 모르므로 세지 않는다.
     */
    private fun tapsToBreak(durability: Int): Int {
        val calculator = MeteorBonusCalculator(bonus)
        var remaining = durability
        while (remaining > 0) {
            remaining -= calculator.damageForTap(
                playedMillis = calculator.tapCount * ESTIMATE_TAP_GAP_MILLIS,
                remainingDurability = remaining,
                durability = durability,
            ).damage
        }
        return calculator.tapCount
    }

    private data class Session(
        val phase: MeteorScreenPhase = MeteorScreenPhase.Ready(isResume = false),
        val runId: Int = 0,
        val remainingDurability: Int = GameConfig.Meteor.DURABILITY,
        val crackStage: CrackStage = CrackStage.NONE,
        val secondsLeft: Int = MeteorUiState.secondsCeil(GameConfig.Meteor.TIME_LIMIT_MILLIS),
        val isTimerWarning: Boolean = false,
        val characterSpeciesId: String? = null,
        val characterName: String? = null,
        val meteorBonus: MeteorBonus? = null,
        val timeLimitMillis: Long = GameConfig.Meteor.TIME_LIMIT_MILLIS,
        val tapsToBreak: Int = GameConfig.Meteor.DURABILITY / GameConfig.Meteor.DAMAGE_PER_TAP,
        val weakSpot: MeteorWeakSpot? = null,
        val combo: Int = 0,
        val isFinisherActive: Boolean = false,
        val affectionGains: List<AffectionGainUi> = emptyList(),
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val EFFECT_BUFFER = 16

        /** [tapsToBreak] 를 셀 때의 탭 간격(콤보가 이어지는 0.4초보다 짧게). */
        const val ESTIMATE_TAP_GAP_MILLIS = GameConfig.Ability.Meteor.COMBO_WINDOW_MILLIS / 2
    }
}
