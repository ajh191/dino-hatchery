package com.dinohatchery.domain.logic

import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.RunnerReward
import com.dinohatchery.domain.model.RunnerRunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-GAME-001 보상: 10m 당 골드 1 + 코인 1개당 골드 5, 500m 이상 부화 망치 1개. */
class RunnerRewardCalculatorTest {

    private fun reward(meters: Int, coins: Int) = RunnerRewardCalculator.calculate(RunnerRunResult(meters, coins))

    @Test
    fun `거리 골드는 10m 단위로 버림한다`() {
        assertEquals(0L, reward(9, 0).distanceGold)
        assertEquals(1L, reward(10, 0).distanceGold)
        assertEquals(12L, reward(129, 0).distanceGold)
    }

    @Test
    fun `코인 1개당 골드 5`() {
        assertEquals(35L, reward(0, 7).coinGold)
    }

    @Test
    fun `합계는 거리 골드 더하기 코인 골드다`() {
        val r = reward(123, 7)
        assertEquals(RunnerReward(distanceGold = 12, coinGold = 35, bonus = null), r)
        assertEquals(47L, r.totalGold)
        assertEquals(listOf<Reward>(Reward.Gold(47)), r.rewards)
    }

    @Test
    fun `500m 부터 부화 망치 1개를 더 받는다`() {
        assertEquals(null, reward(499, 0).bonus)
        assertEquals(Reward.Item(ItemType.HATCH_HAMMER, 1), reward(500, 0).bonus)
        assertEquals(listOf(Reward.Gold(52), Reward.Item(ItemType.HATCH_HAMMER, 1)), reward(520, 0).rewards)
    }

    @Test
    fun `거리 보상 배율(DISTANCE_BONUS)은 거리 골드에만 곱하고 버린다`() {
        val r = RunnerRewardCalculator.calculate(RunnerRunResult(distanceMeters = 95, coins = 2, distanceRewardScale = 1.5))
        assertEquals(14L, r.distanceGold) // 95 × 1.5 / 10 = 14.25
        assertEquals(10L, r.coinGold)
        assertEquals(18L, RunnerRewardCalculator.calculate(RunnerRunResult(120, 0, distanceRewardScale = 1.5)).distanceGold)
        // 부화 망치 보너스는 실제로 달린 거리로만 본다.
        assertEquals(null, RunnerRewardCalculator.calculate(RunnerRunResult(400, 0, distanceRewardScale = 1.5)).bonus)
    }

    @Test
    fun `특별 아이템(알) 골드는 합계에 더한다`() {
        val r = RunnerRewardCalculator.calculate(RunnerRunResult(distanceMeters = 100, coins = 1, bonusGold = 40))
        assertEquals(40L, r.itemGold)
        assertEquals(10L + 5L + 40L, r.totalGold)
        assertEquals(listOf<Reward>(Reward.Gold(55)), r.rewards)
    }

    @Test
    fun `아무것도 못 했으면 지급할 보상이 없다`() {
        assertTrue(reward(5, 0).rewards.isEmpty())
    }

    @Test
    fun `음수 기록은 0 으로 본다`() {
        assertEquals(RunnerReward(0, 0, null), reward(-10, -3))
    }
}
