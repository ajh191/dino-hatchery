package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.domain.model.RunnerReward
import com.dinohatchery.domain.model.RunnerRunResult

/** 공룡 러닝 보상 계산 (FN-GAME-001). 거리 골드는 10m 단위로 버림한다(9m = 0골드). */
object RunnerRewardCalculator {

    fun calculate(run: RunnerRunResult): RunnerReward {
        val meters = run.distanceMeters.coerceAtLeast(0)
        val coins = run.coins.coerceAtLeast(0)
        return RunnerReward(
            distanceGold = (meters / Runner.METERS_PER_GOLD).toLong(),
            coinGold = coins.toLong() * Runner.GOLD_PER_COIN,
            bonus = if (meters >= Runner.HATCH_HAMMER_BONUS_DISTANCE_METERS) Runner.HATCH_HAMMER_BONUS else null,
        )
    }
}
