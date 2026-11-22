package com.dinohatchery.feature.mission

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dinohatchery.R
import com.dinohatchery.domain.model.DailyMissionBoard
import com.dinohatchery.domain.model.MissionType

/**
 * 6.0 일일 미션 화면 상태 (FN-ECON-002).
 * @param board 오늘의 미션 3개 + 보너스. null 이면 불러오는 중(또는 못 불러옴).
 * @param diamond 화면 위 다이아 보유량(받은 다이아가 날아가는 곳). null 이면 불러오는 중.
 * @param claimingKey 지금 받는 중인 칸(연타 방지). 미션은 slot, 보너스는 [BONUS_KEY].
 */
data class MissionUiState(
    val isLoading: Boolean = true,
    val board: DailyMissionBoard? = null,
    val diamond: Long? = null,
    val claimingKey: Int? = null,
    val dialog: MissionDialog? = null,
) {
    companion object {
        /** 보너스 칸의 키(미션 slot 0..2 와 겹치지 않는다). */
        const val BONUS_KEY = -1
    }
}

sealed interface MissionDialog {
    /** 저장 오류 등으로 받지 못했다(선물은 그대로). */
    data object ClaimFailed : MissionDialog

    /** 받으려는 사이 자정이 지나 새 미션이 왔다. */
    data object DayChanged : MissionDialog
}

sealed interface MissionUiEvent {
    data class ClaimMission(val slot: Int) : MissionUiEvent
    data object ClaimBonus : MissionUiEvent
    data object DismissDialog : MissionUiEvent
}

/** 받기에 성공했다 → 받은 칸에서 다이아가 재화로 날아가는 연출. [key] = slot 또는 [MissionUiState.BONUS_KEY]. */
data class MissionClaimEffect(val key: Int, val diamonds: Long)

@StringRes
fun MissionType.labelRes(): Int = when (this) {
    MissionType.HATCH_EGG -> R.string.mission_hatch_egg
    MissionType.TAP_EGG -> R.string.mission_tap_egg
    MissionType.RUN_DISTANCE -> R.string.mission_run_distance
    MissionType.RUN_COINS -> R.string.mission_run_coins
    MissionType.METEOR_SUCCESS -> R.string.mission_meteor_success
    MissionType.QUIZ_CORRECT -> R.string.mission_quiz_correct
    MissionType.EXPEDITION -> R.string.mission_expedition
    MissionType.DEX_DETAIL -> R.string.mission_dex_detail
    MissionType.ABILITY_USE -> R.string.mission_ability_use
}

/** 미션 아이콘. [colored] 면 그림 색 그대로(tint 없음), 아니면 글자색으로 칠한다. */
data class MissionIcon(@param:DrawableRes val res: Int, val colored: Boolean)

fun MissionType.icon(): MissionIcon = when (this) {
    MissionType.HATCH_EGG, MissionType.TAP_EGG -> MissionIcon(R.drawable.ic_tab_hatchery, colored = false)
    MissionType.RUN_DISTANCE, MissionType.ABILITY_USE -> MissionIcon(R.drawable.ic_game_runner, colored = true)
    MissionType.RUN_COINS -> MissionIcon(R.drawable.ic_gold, colored = true)
    MissionType.METEOR_SUCCESS -> MissionIcon(R.drawable.ic_game_meteor, colored = true)
    MissionType.QUIZ_CORRECT -> MissionIcon(R.drawable.ic_quiz, colored = false)
    MissionType.EXPEDITION -> MissionIcon(R.drawable.ic_expedition_forest, colored = true)
    MissionType.DEX_DETAIL -> MissionIcon(R.drawable.ic_tab_dex, colored = false)
}
