package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

/**
 * 8단계 완료 기준: 운석 부수기 성공/실패 보상이 정확히 지급된다.
 * 성공 = 골드 200 + 30% 부화 망치 1개, 실패 = 골드 30. 기록 = 가장 빨리 부순 시간.
 */
class SettleMeteorGameUseCaseTest {

    private val data = FakeGameData().seedNewUser() // 골드 1,000 / 다이아 50 / 부화 망치 0

    private fun settle(bonusRoll: Int) = SettleMeteorGameUseCase(
        transactionRunner = data.transactionRunner,
        grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, Random(0)),
        miniGameRecordRepository = data.miniGameRecordRepository,
        random = FixedRandom(bonusRoll),
        gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
    )

    private val gold get() = data.walletState.value.gold
    private val diamond get() = data.walletState.value.diamond
    private val hammers get() = data.itemsState.value.getValue(ItemType.HATCH_HAMMER)
    private val eggs get() = data.eggsState.value.size

    private fun broken(clearMillis: Long) =
        MeteorRunResult(broken = true, durability = 120, remainingDurability = 0, playedMillis = clearMillis)

    private val timeUp = MeteorRunResult(broken = false, durability = 120, remainingDurability = 17, playedMillis = 15_000)

    @Test
    fun `부수고 보너스에 당첨되면 골드 200 과 부화 망치 1개가 정확히 들어온다`() = runTest {
        val eggsBefore = eggs

        val settlement = settle(bonusRoll = 0)(broken(12_300))

        assertEquals(GameConfig.NewUser.GOLD + 200, gold)
        assertEquals(1, hammers)
        assertEquals(GameConfig.NewUser.DIAMOND, diamond)
        assertEquals(eggsBefore, eggs)
        assertEquals(GameConfig.Meteor.SUCCESS_REWARD, settlement.reward.base)
        assertEquals(GameConfig.Meteor.SUCCESS_BONUS.reward, settlement.reward.bonus)
    }

    @Test
    fun `부쉈지만 보너스에 꽝이면 골드 200 만 들어온다`() = runTest {
        val settlement = settle(bonusRoll = 30)(broken(12_300))

        assertEquals(GameConfig.NewUser.GOLD + 200, gold)
        assertEquals(0, hammers)
        assertNull(settlement.reward.bonus)
    }

    @Test
    fun `시간이 다 되면 골드 30 만 들어오고 부화 망치는 없다`() = runTest {
        val settlement = settle(bonusRoll = 0)(timeUp) // 보너스 뽑기가 당첨이어도 실패 판에는 없다

        assertEquals(GameConfig.NewUser.GOLD + 30, gold)
        assertEquals(0, hammers)
        assertEquals(GameConfig.NewUser.DIAMOND, diamond)
        assertNull(settlement.reward.bonus)
    }

    @Test
    fun `처음 부순 기록이 최고 기록이 된다`() = runTest {
        val settlement = settle(bonusRoll = 99)(broken(13_400))

        assertTrue(settlement.isNewBest)
        assertEquals(13_400L, settlement.bestClearMillis)
        assertEquals(13_400L, data.recordsState.value[MiniGameType.METEOR])
    }

    @Test
    fun `더 빨리 부수면 기록을 바꾸고 더 늦으면 그대로 둔다`() = runTest {
        val use = settle(bonusRoll = 99)
        use(broken(13_400))

        val faster = use(broken(12_100))
        assertTrue(faster.isNewBest)
        assertEquals(12_100L, faster.bestClearMillis)

        val slower = use(broken(14_000))
        assertFalse(slower.isNewBest)
        assertEquals(12_100L, slower.bestClearMillis)
        assertEquals(12_100L, data.recordsState.value[MiniGameType.METEOR])
        assertEquals(GameConfig.NewUser.GOLD + 200 * 3, gold) // 기록과 상관없이 판마다 보상
    }

    @Test
    fun `못 부순 판은 기록을 남기지 않는다`() = runTest {
        val first = settle(bonusRoll = 99)(timeUp)
        assertFalse(first.isNewBest)
        assertNull(first.bestClearMillis)
        assertNull(data.recordsState.value[MiniGameType.METEOR])

        settle(bonusRoll = 99)(broken(13_000))
        val afterBest = settle(bonusRoll = 99)(timeUp)
        assertFalse(afterBest.isNewBest)
        assertEquals(13_000L, afterBest.bestClearMillis)
    }

    @Test
    fun `저장에 실패하면 골드와 부화 망치도 되돌린다`() = runTest {
        data.failRecordSubmit = true

        try {
            settle(bonusRoll = 0)(broken(12_000))
            fail("저장 실패가 그대로 전달돼야 해요")
        } catch (expected: IllegalStateException) {
            // 트랜잭션이 되돌려졌다.
        }

        assertEquals(GameConfig.NewUser.GOLD, gold)
        assertEquals(0, hammers)
        assertNull(data.recordsState.value[MiniGameType.METEOR])
    }

    @Test
    fun `운석 기록은 러너 기록과 섞이지 않는다`() = runTest {
        data.miniGameRecordRepository.submit(MiniGameType.RUNNER, 500)

        settle(bonusRoll = 99)(broken(12_000))

        assertEquals(500L, data.recordsState.value[MiniGameType.RUNNER])
        assertEquals(12_000L, data.recordsState.value[MiniGameType.METEOR])
    }
}
