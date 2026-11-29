package com.dinohatchery.domain.mission

import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.runner.RunnerEvent
import com.dinohatchery.domain.model.AffectionChange
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Snack
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [FN-ECON-002] 게임에서 일어난 일. 기능 코드(부화·러닝·운석·퀴즈·탐험·도감·능력)는 이것만 보내고,
 * 미션 진행은 [MissionProgressTracker] 가 이벤트로 센다(기능 코드 안에 미션 로직을 넣지 않는다).
 */
sealed interface GameEvent {
    /** 알이 부화했다. */
    data object EggHatched : GameEvent

    /** 아이가 알을 [count] 번 두드렸다(디바운스 저장 때 모아서 보낸다 — 탭마다 DB 쓰기 금지). */
    data class EggTapped(val count: Int) : GameEvent

    /**
     * 러닝 한 판이 끝났다. [distanceMeters] 는 실제로 달린 거리(보상 배율 없음).
     * [speciesId] = 함께 뛴 공룡(16절 호감도 +1). 모르면 null.
     */
    data class RunFinished(val distanceMeters: Int, val coins: Int, val speciesId: String? = null) : GameEvent

    /** 운석 부수기 한 판이 끝났다. [speciesId] = 함께 한 공룡(16절 호감도 +1). 모르면 null. */
    data class MeteorFinished(val success: Boolean, val speciesId: String? = null) : GameEvent

    /** 탐험에서 돌아와 [보상 받기] 를 눌렀다. [dinoIds] = 함께 간 공룡(16절 호감도 마리마다 +2). */
    data class ExpeditionClaimed(val dinoIds: List<String>) : GameEvent

    /** 오늘의 퀴즈 한 문제를 풀었다. */
    data class QuizAnswered(val correct: Boolean) : GameEvent

    /** 탐험대를 보냈다. */
    data object ExpeditionStarted : GameEvent

    /** 도감에서 공룡 상세를 열었다. */
    data object DexDetailViewed : GameEvent

    /** 러닝에서 액티브 능력을 썼다. */
    data object AbilityUsed : GameEvent

    // ─── 아래는 소리·연출용 순간 이벤트 (명세 14절). 미션 진행에는 쓰지 않는다. ───
    // 결정(D-258): 기능 코드는 "무슨 일이 일어났는지" 만 보내고, 어떤 소리를 낼지는 SoundEffectsListener 한 곳에서 정한다.

    /**
     * 알을 한 번 두드렸다(아이 손 또는 자동 망치 한 박자). 탭마다 보낸다 — 저장·미션과 상관없는 순간 이벤트.
     * @param newCrackStage 이번 탭으로 균열 단계가 바뀌었으면 새 단계, 아니면 null.
     */
    data class EggHit(val byAutoHammer: Boolean, val newCrackStage: CrackStage?) : GameEvent

    /** 부화 결과 팝업이 열렸다(알이 깨지는 순간). */
    data class HatchRevealed(val grade: EggGrade, val speciesId: String, val isNew: Boolean) : GameEvent

    /** 부화 결과 팝업을 닫았다 → 이어지던 공개 소리(울음·[NEW!] 징글)를 그만한다. */
    data object HatchRevealClosed : GameEvent

    /** 부화대에 알을 올렸다. */
    data object EggPlaced : GameEvent

    /** 가속 아이템을 썼다. */
    data class BoostItemUsed(val type: ItemType) : GameEvent

    /** 공룡을 만졌다·골랐다(도감 상세 그림, 캐릭터 선택, 탐험대 고르기) → 울음소리. */
    data class DinoTouched(val speciesId: String) : GameEvent

    /** 러닝 게임 안에서 일어난 일. [abilityType] 은 [RunnerEvent.ABILITY_USE] 일 때 쓴 능력. */
    data class RunnerAction(val event: RunnerEvent, val abilityType: RunnerAbilityType? = null) : GameEvent

    /**
     * 운석을 두드렸다. [byHelper] = HELPER 보너스로 공룡이 대신 두드림.
     * [weakSpot] = 약점을 눌렀다(WEAK_SPOT), [comboStageUp] = 콤보 단계가 올랐다(COMBO 10·20번째 탭).
     */
    data class MeteorHit(
        val crackStageChanged: Boolean,
        val byHelper: Boolean = false,
        val weakSpot: Boolean = false,
        val comboStageUp: Boolean = false,
    ) : GameEvent

    /** FINISHER 마무리 구간이 시작됐다(운석이 반짝인다). */
    data object MeteorFinisherStarted : GameEvent

    /** 운석이 부서졌다(성공 순간). */
    data object MeteorBroken : GameEvent

    /** 운석 부수기 마지막 3초, 1초마다. */
    data class MeteorTimerTick(val secondsLeft: Int) : GameEvent

    /** 미니게임 결과 팝업이 떴다. */
    data class MiniGameResultShown(val game: MiniGame, val success: Boolean, val milestone: Boolean = false) : GameEvent

    /** 오늘의 미션 하나가 막 완료됐다(받기 전). */
    data object MissionCompleted : GameEvent

    /** [받기]·[보상 받기] 로 보상을 받았다. 골드·다이아 소리는 지갑이 늘어난 것을 보고 따로 낸다. */
    data class RewardClaimed(val source: RewardSource) : GameEvent

    /** 상점에서 알·아이템을 샀다. */
    data object ShopPurchased : GameEvent

    /**
     * 16절 호감도가 반영됐다(점수가 오르지 않은 쓰다듬기도 포함: 하트 5). 단계가 오르면 [AffectionChange.levelUps] 가 있다
     * → 축하 팝업(AffectionCelebrationHost)·결과 화면 "더 친해졌어요!"·소리가 이것을 본다. 다이아는 이미 지급돼 있다.
     */
    data class AffectionGained(val source: AffectionSource, val changes: List<AffectionChange>) : GameEvent

    /** 식성에 맞지 않는 간식이라 먹지 않았다(간식·호감도 그대로). */
    data class SnackRefused(val speciesId: String, val snack: Snack) : GameEvent
}

enum class MiniGame { RUNNER, METEOR }

/** 보상을 받은 곳 (받기 소리 + 곳마다 다른 징글). */
enum class RewardSource { MISSION, MISSION_BONUS, COLLECTION, EXPEDITION }

/**
 * 게임 이벤트 통로 (앱 전체에 하나). 보내는 쪽은 기다리지 않는다(버퍼에 넣고 바로 돌아간다).
 *
 * 결정(D-234): 받는 쪽(MissionEventCollector)은 앱이 켜질 때(DinoHatcheryApp) 구독을 시작한다.
 * 구독자가 없을 때 보낸 이벤트는 버린다(SharedFlow) — 미션 진행은 덤이라 게임을 막지 않는다.
 */
@Singleton
class GameEventBus @Inject constructor() {
    private val _events = MutableSharedFlow<GameEvent>(
        extraBufferCapacity = BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    fun send(event: GameEvent) {
        _events.tryEmit(event)
    }

    private companion object {
        // 결정(D-258): 탭·코인처럼 순간 이벤트가 많아져 64 → 256. 받는 쪽은 상관없는 이벤트를 바로 넘긴다.
        const val BUFFER = 256
    }
}
