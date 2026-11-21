package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.domain.model.RunnerReward
import com.dinohatchery.domain.model.RunnerRunResult
import kotlin.math.floor

/**
 * 공룡 러닝 보상 계산 (FN-GAME-001). 거리 골드는 10m 단위로 버림한다(9m = 0골드).
 * 거리 보상 배율(DISTANCE_BONUS, 명세 12-3)은 거리 골드에 곱한 뒤 버린다(95m × 1.5 = 14.25 → 14골드).
 */
object RunnerRewardCalculator {

    fun calculate(run: RunnerRunResult): RunnerReward {
        val meters = run.distanceMeters.coerceAtLeast(0)
        val coins = run.coins.coerceAtLeast(0)
        val scale = run.distanceRewardScale.coerceAtLeast(0.0)
        return RunnerReward(
            distanceGold = floor(meters * scale / Runner.METERS_PER_GOLD + EPSILON).toLong(),
            coinGold = coins.toLong() * Runner.GOLD_PER_COIN,
            bonus = if (meters >= Runner.HATCH_HAMMER_BONUS_DISTANCE_METERS) Runner.HATCH_HAMMER_BONUS else null,
            itemGold = run.bonusGold.coerceAtLeast(0),
        )
    }

    /** 120 × 1.5 / 10 = 17.999… 처럼 정수 바로 아래로 계산돼 1골드 빠지지 않게. */
    private const val EPSILON = 1e-9
}
