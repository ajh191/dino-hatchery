package com.dinohatchery.feature.minigame.runner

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
 * 공룡 러닝 화면 상태. 자주 바뀌는 그림(공룡·장애물 위치)은 여기 넣지 않는다 → 아래 HUD 숫자가 바뀔 때만 다시 그린다.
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
) {
    /** 일시정지 버튼을 보여 줄 때. */
    val canPause: Boolean get() = phase == RunnerPhase.Playing || phase is RunnerPhase.Countdown

    /** [점프]·[슬라이딩] 버튼을 누를 수 있을 때. 시작 전에는 어느 버튼이든 누르면 시작한다. */
    val canControl: Boolean get() = phase == RunnerPhase.Ready || phase == RunnerPhase.Playing
}

/** 화면 → ViewModel. */
sealed interface RunnerUiEvent {
    /** [점프] 버튼. 시작 전이면 달리기 시작(점프는 하지 않음). */
    data object Jump : RunnerUiEvent

    /** [슬라이딩] 버튼을 눌렀다 → 누르고 있는 동안 숙인다. 시작 전이면 달리기 시작(숙이지는 않음). */
    data object SlidePressed : RunnerUiEvent

    /** [슬라이딩] 버튼에서 손을 뗐다(또는 팝업이 떠서 손가락이 취소됐다). */
    data object SlideReleased : RunnerUiEvent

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
