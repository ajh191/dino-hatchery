package com.dinohatchery.feature.expedition.setup

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ExpeditionRewardPreview
import com.dinohatchery.domain.model.ExpeditionStartError

/** 탐험 준비 화면의 공룡 카드 한 장 (보유 공룡만, 도감 순). */
data class SetupDinoUi(
    val speciesId: String,
    val name: String,
    val imageRes: String,
    val grade: EggGrade,
    /** 다른 탐험에 가 있다 → 흑백, 누를 수 없음. */
    val isAway: Boolean,
    val isSelected: Boolean,
    /** 지금 누르면 고를 수 있다(이미 골랐거나 아직 자리가 남음). */
    val canSelect: Boolean,
)

sealed interface ExpeditionSetupDialog {
    /** 저장 직전 확인에서 막혔거나(다른 곳에서 상태가 바뀜) 저장에 실패했다. [error] 가 null 이면 저장 실패. */
    data class StartFailed(val error: ExpeditionStartError?) : ExpeditionSetupDialog
}

/**
 * 4.2.1 탐험 준비: 함께 갈 친구(1~3마리) → 시간(1/4/8시간) → 받을 선물 미리보기 → [탐험 출발!].
 *
 * @param maxSelectable 지금 고를 수 있는 최대 수: 3마리, 그리고 1마리는 집에 남긴다(D-151).
 * @param preview 고른 수(0마리면 1마리 기준)와 시간으로 계산한 선물.
 * @param isDestinationBusy 이 탐험지에 이미 탐험대가 가 있다(오래된 화면에서 들어왔을 때).
 */
data class ExpeditionSetupUiState(
    val destinationId: String,
    val isLoading: Boolean = true,
    val dinos: List<SetupDinoUi> = emptyList(),
    val selectedIds: List<String> = emptyList(),
    val maxSelectable: Int = 0,
    val durationHours: Int = GameConfig.Expedition.DEFAULT_DURATION_HOURS,
    val durations: List<Int> = GameConfig.Expedition.DURATION_HOURS,
    val preview: ExpeditionRewardPreview? = null,
    val isDestinationBusy: Boolean = false,
    val isStarting: Boolean = false,
    val dialog: ExpeditionSetupDialog? = null,
) {
    val selectedCount: Int get() = selectedIds.size

    /** 보낼 수 있는 친구가 아예 없다(집에 1마리는 남겨야 해서) → 안내만 보여 준다. */
    val hasNoDinoToSend: Boolean get() = !isLoading && maxSelectable <= 0

    val canStart: Boolean
        get() = !isLoading && !isStarting && !isDestinationBusy &&
            selectedCount in GameConfig.Expedition.MIN_DINOS..maxSelectable
}

sealed interface ExpeditionSetupUiEvent {
    data class DinoClicked(val speciesId: String) : ExpeditionSetupUiEvent
    data class DurationSelected(val hours: Int) : ExpeditionSetupUiEvent
    data object StartClicked : ExpeditionSetupUiEvent
    data object DismissDialog : ExpeditionSetupUiEvent
}

/** ViewModel → 화면 일회성 동작. */
sealed interface ExpeditionSetupEffect {
    /** 출발했다 → (처음이면 알림 권한을 묻고) 탐험 화면으로 돌아간다. */
    data class Started(val askNotificationPermission: Boolean) : ExpeditionSetupEffect
}
