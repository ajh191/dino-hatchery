package com.dinohatchery.domain.logic

import com.dinohatchery.domain.model.ChanceReward
import com.dinohatchery.domain.model.Reward
import kotlin.random.Random

/**
 * 확률형 보상 뽑기. 운석 부수기 보너스(FN-GAME-002)·탐험 알(FN-SHOP-003)이 같은 규칙을 쓴다.
 * 0~99 중 하나를 뽑아 [ChanceReward.chancePercent] 보다 작으면 당첨 → 30% 면 정확히 100개 중 30개(0~29)가 당첨이다.
 */
object RewardRoller {
    private const val PERCENT = 100

    /** 당첨이면 보상, 아니면 null. */
    fun roll(chance: ChanceReward, random: Random): Reward? =
        if (random.nextInt(PERCENT) < chance.chancePercent) chance.reward else null
}
