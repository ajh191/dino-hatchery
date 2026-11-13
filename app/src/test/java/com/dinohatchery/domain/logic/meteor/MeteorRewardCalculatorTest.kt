package com.dinohatchery.domain.logic.meteor

import com.dinohatchery.domain.logic.RewardRoller
import com.dinohatchery.domain.model.ChanceReward
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MeteorReward
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.FixedRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeteorRewardCalculatorTest {

    private val success = MeteorRunResult(broken = true, durability = 120, remainingDurability = 0, playedMillis = 12_000)
    private val failure = MeteorRunResult(broken = false, durability = 120, remainingDurability = 33, playedMillis = 15_000)
    private val hammer = Reward.Item(ItemType.HATCH_HAMMER, 1)

    @Test
    fun `성공하고 보너스에 당첨되면 골드 200 과 부화 망치 1개`() {
        // FixedRandom(29).nextInt(100) = 29 < 30 → 당첨(경계).
        assertEquals(MeteorReward(Reward.Gold(200), hammer), MeteorRewardCalculator.calculate(success, FixedRandom(29)))
    }

    @Test
    fun `성공했지만 보너스에 꽝이면 골드 200 만`() {
        // 30 은 30% 밖(0~29 만 당첨).
        assertEquals(MeteorReward(Reward.Gold(200), null), MeteorRewardCalculator.calculate(success, FixedRandom(30)))
    }

    @Test
    fun `실패하면 무엇을 뽑든 골드 30 만`() {
        assertEquals(MeteorReward(Reward.Gold(30), null), MeteorRewardCalculator.calculate(failure, FixedRandom(0)))
        assertEquals(listOf<Reward>(Reward.Gold(30)), MeteorRewardCalculator.calculate(failure, FixedRandom(0)).rewards)
    }

    @Test
    fun `30% 보너스는 0~99 중 정확히 30개에서 당첨된다`() {
        val wins = (0 until 100).count { roll -> MeteorRewardCalculator.calculate(success, FixedRandom(roll)).bonus != null }

        assertEquals(30, wins)
    }

    @Test
    fun `확률 0% 는 절대 안 나오고 100% 는 늘 나온다`() {
        val never = ChanceReward(0, hammer)
        val always = ChanceReward(100, hammer)

        (0 until 100).forEach { roll ->
            assertNull(RewardRoller.roll(never, FixedRandom(roll)))
            assertEquals(hammer, RewardRoller.roll(always, FixedRandom(roll)))
        }
    }
}
