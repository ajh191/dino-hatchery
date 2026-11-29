package com.dinohatchery.feature.minigame.meteor

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.ability.MeteorWeakSpot
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.MeteorSettlement

/** 운석 부수기 화면의 진행 단계. */
sealed interface MeteorScreenPhase {
    /**
     * 운석을 누르기를 기다린다. 시간이 흐르지 않는다.
     * @param isResume 쉬었다가 이어 하는 중(안내 문구가 "이어서 해요").
     */
    data class Ready(val isResume: Boolean) : MeteorScreenPhase

    data object Playing : MeteorScreenPhase

    /** 쉬는 팝업(직접 멈춤·뒤로 가기·앱이 화면 밖으로 감). */
    data object Paused : MeteorScreenPhase

    /** 부쉈거나 시간이 끝났다. 연출을 보여 주며 보상을 정산하는 중. */
    data class Finishing(val broken: Boolean) : MeteorScreenPhase

    /**
     * 3.4 게임 결과 팝업.
     * @param settlement 정산 결과. null 이면 저장에 실패했다(보상 없음, 다시하기 안내).
     */
    data class Result(val run: MeteorRunResult, val settlement: MeteorSettlement?) : MeteorScreenPhase
}

/**
 * 운석 부수기 화면 상태. 바뀔 때만 내보낸다(초 단위 타이머·탭마다 줄어드는 단단함).
 * 부드럽게 줄어드는 시간 막대는 여기 넣지 않고 화면이 그릴 때 직접 읽는다(D-082 와 같은 방식).
 *
 * @param runId 다시하기를 할 때마다 바뀐다. 운석 그림·연출을 새 판으로 되돌리는 신호.
 * @param secondsLeft 남은 시간(초, 올림). 15 → 1, 끝나면 0.
 * @param isTimerWarning 마지막 3초 강조(FN-GAME-002).
 */
data class MeteorUiState(
    val phase: MeteorScreenPhase = MeteorScreenPhase.Ready(isResume = false),
    val runId: Int = 0,
    val durability: Int = GameConfig.Meteor.DURABILITY,
    val remainingDurability: Int = GameConfig.Meteor.DURABILITY,
    val crackStage: CrackStage = CrackStage.NONE,
    val secondsLeft: Int = secondsCeil(GameConfig.Meteor.TIME_LIMIT_MILLIS),
    val isTimerWarning: Boolean = false,
    /** 가장 빨리 부순 시간(ms). null 이면 아직 부순 적 없음. */
    val bestClearMillis: Long? = null,
    /** 함께하는 플레이 공룡(명세 12-2). 불러오기 전에는 null. */
    val characterSpeciesId: String? = null,
    val characterName: String? = null,
    /** 그 공룡의 운석 보너스(명세 12-4). 능력 정보가 없으면 null. */
    val meteorBonus: MeteorBonus? = null,
    /** 이 판의 제한 시간(TIME 보너스면 더 길다). 시작 안내 문구에 쓴다. */
    val timeLimitMillis: Long = GameConfig.Meteor.TIME_LIMIT_MILLIS,
    /** 혼자 쉬지 않고 두드려 부수는 데 필요한 탭 수(COMBO·FINISHER·BITE 면 더 적다). 시작 안내 문구에 쓴다. */
    val tapsToBreak: Int = GameConfig.Meteor.DURABILITY / GameConfig.Meteor.DAMAGE_PER_TAP,
    /** 지금 운석 위에 보이는 약점(WEAK_SPOT). 없으면 null. */
    val weakSpot: MeteorWeakSpot? = null,
    /** 지금 콤보 수(COMBO). 0.4초 넘게 쉬면 0. */
    val combo: Int = 0,
    /** 마무리 구간(FINISHER): 운석이 반짝이고 피해가 커진다. */
    val isFinisherActive: Boolean = false,
    /** 16-2 이번 판으로 오른 호감도(결과 팝업 한 줄). 정산 직후 채워진다. */
    val affectionGains: List<AffectionGainUi> = emptyList(),
) {
    /** 공룡이 1초마다 함께 두드려 주는 보너스(HELPER)라 운석 옆에 공룡을 그린다. */
    val hasHelper: Boolean get() = meteorBonus?.type == MeteorBonusType.HELPER

    /** "콤보 12!" 를 보여 줄 때. */
    val showsCombo: Boolean get() = combo >= GameConfig.Ability.Meteor.COMBO_DISPLAY_MIN

    /** 운석을 두드릴 수 있을 때. */
    val canTap: Boolean get() = phase is MeteorScreenPhase.Ready || phase == MeteorScreenPhase.Playing

    /** 일시정지 버튼을 보여 줄 때. */
    val canPause: Boolean get() = phase == MeteorScreenPhase.Playing

    val isBroken: Boolean
        get() = (phase as? MeteorScreenPhase.Finishing)?.broken == true ||
            (phase as? MeteorScreenPhase.Result)?.run?.broken == true

    companion object {
        private const val MILLIS_PER_SECOND = 1_000L

        /** 남은 시간을 초로 올림: 14,001ms → 15, 0ms → 0. */
        fun secondsCeil(millis: Long): Int = ((millis.coerceAtLeast(0) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
    }
}

/** 화면 → ViewModel. */
sealed interface MeteorUiEvent {
    /**
     * 운석에 손가락이 닿았다(멀티터치는 손가락마다 한 번). [x]·[y] 는 운석 영역 안 위치(px, 연출용).
     * [fx]·[fy] 는 같은 위치를 운석 칸 한 변에 대한 비율(0..1)로 — 약점(WEAK_SPOT)에 맞았는지 볼 때 쓴다.
     */
    data class MeteorTapped(val x: Float, val y: Float, val fx: Float = CENTER, val fy: Float = CENTER) : MeteorUiEvent {
        private companion object {
            const val CENTER = 0.5f
        }
    }

    /** 일시정지 버튼·뒤로 가기. */
    data object PauseClicked : MeteorUiEvent

    /** 앱이 화면 밖으로 갔다(ON_PAUSE) → 하던 중이면 자동으로 쉰다. */
    data object AppPaused : MeteorUiEvent

    data object ResumeClicked : MeteorUiEvent
    data object RetryClicked : MeteorUiEvent
}

/** ViewModel → 화면 일회성 연출. 받아들인 탭에만 보낸다(알 D-057 과 같은 규칙). */
sealed interface MeteorEffect {
    /** 한 번 맞았다. [strong] 이면 균열 단계가 바뀌었거나 약점을 눌렀다(크게 흔들림). [weakSpot] 이면 금빛 반짝이가 튄다. */
    data class Hit(val x: Float, val y: Float, val strong: Boolean, val weakSpot: Boolean = false) : MeteorEffect

    /** 부서졌다 → 조각이 사방으로 튄다. */
    data object Broken : MeteorEffect

    /** 시간이 다 됐다 → 운석이 도리도리 흔들린다. */
    data object TimeUp : MeteorEffect

    /** HELPER: 공룡이 대신 한 번 두드렸다 → 공룡이 폴짝 + 운석 아래쪽이 맞는다. [strong] 이면 균열 단계가 바뀌었다. */
    data class HelperHit(val strong: Boolean) : MeteorEffect
}
