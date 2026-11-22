package com.dinohatchery.domain.model

/**
 * 공룡 러닝 한 판의 기록 (FN-GAME-001). 결정: 점수 = 달린 거리(m). 최고 기록도 거리로 저장한다.
 * @param distanceRewardScale 거리 보상 배율(DISTANCE_BONUS 능력, 명세 12-3). 점수·부화 망치 보너스 거리에는 쓰지 않는다.
 * @param bonusGold 특별 아이템(알, BONUS_ITEM 능력)으로 받은 골드.
 */
data class RunnerRunResult(
    val distanceMeters: Int,
    val coins: Int,
    val distanceRewardScale: Double = 1.0,
    val bonusGold: Long = 0,
) {
    val score: Long get() = distanceMeters.toLong()
}

/**
 * 한 판의 보상: 거리 10m 당 골드 1(× 거리 보상 배율) + 코인 1개당 골드 5 + 특별 아이템 골드, 500m 이상이면 부화 망치 1개.
 * @param bonus 거리 보너스(부화 망치). 받지 못했으면 null.
 * @param itemGold 특별 아이템(알)으로 받은 골드.
 */
data class RunnerReward(
    val distanceGold: Long,
    val coinGold: Long,
    val bonus: Reward.Item?,
    val itemGold: Long = 0,
) {
    val totalGold: Long get() = distanceGold + coinGold + itemGold

    /** 실제로 지급할 보상(0 인 것은 뺀다). */
    val rewards: List<Reward>
        get() = buildList {
            if (totalGold > 0) add(Reward.Gold(totalGold))
            bonus?.let(::add)
        }
}

/**
 * 정산 결과: 지급한 보상 + 최고 기록. [isNewBest] 면 이번 판이 최고 기록을 새로 세웠다.
 * @param milestones 이번 판에 처음 달성해서 다이아를 받은 기록 단계(FN-ECON-003). 거리 순.
 */
data class RunnerSettlement(
    val run: RunnerRunResult,
    val reward: RunnerReward,
    val bestScore: Long,
    val isNewBest: Boolean,
    val milestones: List<RunMilestone> = emptyList(),
) {
    val milestoneDiamonds: Long get() = milestones.sumOf { it.diamonds }
}
