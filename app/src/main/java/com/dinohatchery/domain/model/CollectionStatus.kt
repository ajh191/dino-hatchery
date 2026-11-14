package com.dinohatchery.domain.model

/**
 * 컬렉션 보상 하나의 지금 상태 (FN-DOCK-004, 2.3.1 "조건 / 진행도(3/5) / [보상 받기] 또는 [수령 완료]").
 *
 * @param current 조건에 맞는 공룡 중 모은 종 수. [target] 을 넘지 않는다("7 / 5" 로 보이지 않게).
 * @param target 모아야 하는 종 수.
 * @param claimed 이미 보상을 받았다(다시 받을 수 없다).
 */
data class CollectionStatus(
    val def: CollectionRewardDef,
    val current: Int,
    val target: Int,
    val claimed: Boolean,
) {
    /** 결정(D-154): 목표가 0 인 컬렉션(카탈로그에 맞는 공룡이 없음)은 공짜로 받지 않도록 끝나지 않은 것으로 본다. */
    val isComplete: Boolean get() = target > 0 && current >= target

    /** [보상 받기] 를 누를 수 있다. */
    val canClaim: Boolean get() = isComplete && !claimed
}

/** 컬렉션 보상 받기 결과. */
sealed interface ClaimCollectionResult {
    /** 받았다. [reward] 는 이미 지갑·알 목록에 들어가 있다. */
    data class Claimed(val reward: Reward) : ClaimCollectionResult

    /** 아직 조건을 다 채우지 못했다(화면이 오래된 상태를 보고 눌렀을 때). */
    data object NotReady : ClaimCollectionResult

    /** 이미 받았다(중복 수령 불가). */
    data object AlreadyClaimed : ClaimCollectionResult

    /** GameConfig 에 없는 보상 id. */
    data object NotFound : ClaimCollectionResult
}
