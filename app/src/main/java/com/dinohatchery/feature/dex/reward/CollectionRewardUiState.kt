package com.dinohatchery.feature.dex.reward

import com.dinohatchery.domain.model.CollectionCondition
import com.dinohatchery.domain.model.CollectionStatus
import com.dinohatchery.domain.model.Reward

/** 컬렉션 보상 카드의 버튼 상태 (FN-DOCK-004). */
enum class CollectionRewardState {
    /** 아직 모으는 중: [보상 받기] 를 누를 수 없다. */
    IN_PROGRESS,

    /** 다 모았다: [보상 받기] 를 누를 수 있다. */
    CLAIMABLE,

    /** 이미 받았다: "받았어요"(명세의 [수령 완료]). 다시 받을 수 없다. */
    CLAIMED,
}

/** 2.3.1 컬렉션 보상 카드 한 장: 이름 / 조건 / 진행도(3/5) / 선물 / 버튼. */
data class CollectionRewardCardUi(
    val rewardId: String,
    val condition: CollectionCondition,
    val reward: Reward,
    val current: Int,
    val target: Int,
    val state: CollectionRewardState,
) {
    val progressFraction: Float get() = if (target <= 0) 0f else current.toFloat() / target
}

fun CollectionStatus.toCardUi(): CollectionRewardCardUi = CollectionRewardCardUi(
    rewardId = def.id,
    condition = def.condition,
    reward = def.reward,
    current = current,
    target = target,
    state = when {
        claimed -> CollectionRewardState.CLAIMED
        isComplete -> CollectionRewardState.CLAIMABLE
        else -> CollectionRewardState.IN_PROGRESS
    },
)

/** 도감 보상 화면 팝업. */
sealed interface CollectionRewardDialog {
    /** 받았다 → 받은 선물(카운트업). 알이면 "내 알 목록에 넣었어요". */
    data class Claimed(val rewardId: String, val reward: Reward) : CollectionRewardDialog

    /** 화면이 오래된 상태를 보고 눌렀는데 아직 다 모으지 못했다. */
    data object NotReady : CollectionRewardDialog

    /** 저장에 실패했다(선물도 그대로). */
    data object Failed : CollectionRewardDialog
}

/**
 * 2.3 도감 보상 화면 상태.
 * @param claimingId 받는 중인 보상. 이 동안 다른 [보상 받기] 입력은 무시한다(연타 방지).
 */
data class CollectionRewardUiState(
    val isLoading: Boolean = true,
    val cards: List<CollectionRewardCardUi> = emptyList(),
    val dialog: CollectionRewardDialog? = null,
    val claimingId: String? = null,
) {
    val claimableCount: Int get() = cards.count { it.state == CollectionRewardState.CLAIMABLE }
}

sealed interface CollectionRewardUiEvent {
    data class ClaimClicked(val rewardId: String) : CollectionRewardUiEvent
    data object DismissDialog : CollectionRewardUiEvent
}
