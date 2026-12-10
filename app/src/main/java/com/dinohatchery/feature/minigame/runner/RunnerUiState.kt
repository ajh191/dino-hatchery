package com.dinohatchery.feature.minigame.runner

import com.dinohatchery.domain.logic.runner.ObstacleHintAction
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.model.RunnerSettlement

/** 공룡 러닝 한 판의 진행 단계. */
sealed interface RunnerPhase {
    /** 시작 전 안내. 화면을 누르면 달리기 시작. */
    data object Ready : RunnerPhase

    /** 일시정지에서 [계속하기] 를 누른 뒤 3, 2, 1. */
    data class Countdown(val secondsLeft: Int) : RunnerPhase

    data object Playing : RunnerPhase

    /** 일시정지(직접 멈춤, 앱이 백그라운드로 감, 뒤로 가기). */
    data object Paused : RunnerPhase

    /** 부딪혔거나 그만했다. 화면은 멈춰 있고 보상을 정산하는 중. */
    data object Finishing : RunnerPhase

    /**
     * 3.4 게임 결과 팝업.
     * @param settlement 정산 결과. null 이면 저장에 실패했다(보상 없음, 다시하기 안내).
     */
    data class Result(val run: RunnerRunResult, val settlement: RunnerSettlement?) : RunnerPhase
}

/**
 * 플레이 공룡의 러닝 능력 표시 정보 (명세 12-2). 한 판 동안 바뀌지 않는다.
 * @param name 능력 이름(예: "꼬리 가시"). 버튼·아이콘의 읽어 주는 이름에 쓴다.
 * @param activeType 능력 버튼으로 쓰는 액티브. null 이면 패시브만 → 버튼 대신 작은 아이콘.
 */
data class RunnerAbilityHud(
    val name: String,
    /** 아이가 읽는 한 줄 설명(처음 플레이할 때의 안내 말풍선). */
    val description: String = "",
    val activeType: RunnerAbilityType?,
    val passiveTypes: List<RunnerAbilityType>,
    /** BONUS_ITEM 공룡의 특별 아이템(아이콘을 나뭇잎·알로 그린다). */
    val bonusItem: BonusItemKind? = null,
)

/**
 * 공룡 러닝 화면 상태. 자주 바뀌는 그림(공룡·장애물 위치, 쿨타임 둘레)은 여기 넣지 않는다 → 아래 값이 바뀔 때만 다시 그린다.
 * @param runId 다시하기를 할 때마다 바뀐다. 멈춰 있는 화면을 새 판으로 다시 그리는 신호.
 */
data class RunnerUiState(
    val phase: RunnerPhase = RunnerPhase.Ready,
    val runId: Int = 0,
    val distanceMeters: Int = 0,
    val coins: Int = 0,
    val bestScore: Long = 0,
    /** 플레이 공룡 id(= 도트 그림 id). 불러오기 전에는 null(공룡을 그리지 않음). */
    val characterSpeciesId: String? = null,
    /** 플레이 공룡의 능력. 불러오기 전이나 능력 정보가 없으면 null. */
    val ability: RunnerAbilityHud? = null,
    /** 능력 버튼을 누르면 바로 쓸 수 있다(쿨타임이 다 찼다). */
    val abilityReady: Boolean = false,
    /** 지속형 액티브가 켜져 있다(돌진·자석·느리게·땅굴·보호막). */
    val abilityRunning: Boolean = false,
    /** 왼쪽 위에 아이콘 개수로 보여 주는 남은 보호막·부활 수. */
    val shields: Int = 0,
    val revives: Int = 0,
    /** 이 공룡으로 처음 플레이할 때 한 번만 보이는 능력 안내 말풍선(명세 12-2). 시작 전에만 true. */
    val showAbilityTip: Boolean = false,
    /** 첫 장애물 손가락 안내(R-6, D-322): 장애물이 다가오는 동안 손가락을 올려 둘 버튼. 달리는 중에만, 처음 피해 넘기기 전까지. */
    val obstacleHint: ObstacleHintAction? = null,
    /** 16-2 이번 판으로 오른 호감도(결과 팝업 한 줄). 정산 직후 채워진다. */
    val affectionGains: List<AffectionGainUi> = emptyList(),
) {
    /** 일시정지 버튼을 보여 줄 때. */
    val canPause: Boolean get() = phase == RunnerPhase.Playing || phase is RunnerPhase.Countdown

    /** [점프]·[슬라이딩] 버튼을 누를 수 있을 때. 시작 전에는 어느 버튼이든 누르면 시작한다. */
    val canControl: Boolean get() = phase == RunnerPhase.Ready || phase == RunnerPhase.Playing

    /** 능력 버튼을 누를 수 있을 때(달리는 중에만). */
    val canUseAbility: Boolean get() = phase == RunnerPhase.Playing && abilityReady
}

/** 화면 → ViewModel. */
sealed interface RunnerUiEvent {
    /** [점프] 버튼. 시작 전이면 달리기 시작(점프는 하지 않음). */
    data object Jump : RunnerUiEvent

    /** [점프] 버튼에서 손을 뗐다(활공 GLIDE 는 누르고 있는 동안만). */
    data object JumpReleased : RunnerUiEvent

    /** [슬라이딩] 버튼을 눌렀다 → 누르고 있는 동안 숙인다. 시작 전이면 달리기 시작(숙이지는 않음). */
    data object SlidePressed : RunnerUiEvent

    /** [슬라이딩] 버튼에서 손을 뗐다(또는 팝업이 떠서 손가락이 취소됐다). */
    data object SlideReleased : RunnerUiEvent

    /** 능력 버튼(명세 12-2). 점프·슬라이딩과 따로 받는다 — 시작 전·쿨타임 중에는 아무 일도 없다. */
    data object AbilityPressed : RunnerUiEvent

    data object PauseClicked : RunnerUiEvent
    data object ResumeClicked : RunnerUiEvent

    /** 일시정지 팝업의 [그만하기]: 여기까지 달린 만큼 정산한다. */
    data object QuitClicked : RunnerUiEvent

    data object RetryClicked : RunnerUiEvent

    /** 앱이 백그라운드로 갔다(ON_PAUSE) → 자동 일시정지. */
    data object AppPaused : RunnerUiEvent

    /** 게임 화면 폭(px)이 정해졌다 → 보이는 땅 길이에 맞춰 장애물이 화면 밖에서 나타나게 한다(결정 D-209). */
    data class ViewSized(val widthPx: Int) : RunnerUiEvent
}
