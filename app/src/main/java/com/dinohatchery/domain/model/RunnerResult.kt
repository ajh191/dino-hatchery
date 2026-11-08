package com.dinohatchery.domain.model

/** 공룡 러닝 한 판의 기록 (FN-GAME-001). 결정: 점수 = 달린 거리(m). 최고 기록도 거리로 저장한다. */
data class RunnerRunResult(
    val distanceMeters: Int,
    val coins: Int,
) {
    val score: Long get() = distanceMeters.toLong()
}

/**
 * 한 판의 보상: 거리 10m 당 골드 1 + 코인 1개당 골드 5, 500m 이상이면 부화 망치 1개.
 * @param bonus 거리 보너스(부화 망치). 받지 못했으면 null.
 */
data class RunnerReward(
    val distanceGold: Long,
    val coinGold: Long,
    val bonus: Reward.Item?,
) {
    val totalGold: Long get() = distanceGold + coinGold

    /** 실제로 지급할 보상(0 인 것은 뺀다). */
    val rewards: List<Reward>
        get() = buildList {
            if (totalGold > 0) add(Reward.Gold(totalGold))
            bonus?.let(::add)
        }
}

/** 정산 결과: 지급한 보상 + 최고 기록. [isNewBest] 면 이번 판이 최고 기록을 새로 세웠다. */
data class RunnerSettlement(
    val run: RunnerRunResult,
    val reward: RunnerReward,
    val bestScore: Long,
    val isNewBest: Boolean,
)
