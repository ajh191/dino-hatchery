package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.testutil.recordEvents
import com.dinohatchery.testutil.FakeGameData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

class SettleRunnerGameUseCaseTest {

    private val data = FakeGameData().seedNewUser() // 골드 1,000 / 다이아 50 / 부화 망치 0
    private val settle = SettleRunnerGameUseCase(
        transactionRunner = data.transactionRunner,
        grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, Random(0)),
        miniGameRecordRepository = data.miniGameRecordRepository,
        milestoneRepository = data.milestoneRepository,
        gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
        clock = data.clock,
    )

    @Test
    fun `함께 뛴 공룡을 정산 이벤트에 실어 보낸다(16절 호감도 +1)`() = runTest {
        val bus = com.dinohatchery.domain.mission.GameEventBus()
        val events = recordEvents(bus)
        val withBus = SettleRunnerGameUseCase(
            transactionRunner = data.transactionRunner,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, Random(0)),
            miniGameRecordRepository = data.miniGameRecordRepository,
            milestoneRepository = data.milestoneRepository,
            gameEventBus = bus,
            clock = data.clock,
        )

        withBus(RunnerRunResult(distanceMeters = 30, coins = 1), speciesId = "velociraptor")

        assertEquals(
            listOf(com.dinohatchery.domain.mission.GameEvent.RunFinished(30, 1, speciesId = "velociraptor")),
            events.filterIsInstance<com.dinohatchery.domain.mission.GameEvent.RunFinished>(),
        )
    }

    private val gold get() = data.walletState.value.gold
    private val hammers get() = data.itemsState.value.getValue(ItemType.HATCH_HAMMER)

    @Test
    fun `달린 거리와 코인만큼 골드를 정확히 지급한다`() = runTest {
        val settlement = settle(RunnerRunResult(distanceMeters = 123, coins = 7))

        assertEquals(47L, settlement.reward.totalGold) // 12 + 35
        assertEquals(GameConfig.NewUser.GOLD + 47, gold)
        assertEquals(GameConfig.NewUser.DIAMOND, data.walletState.value.diamond)
        assertEquals(0, hammers)
    }

    @Test
    fun `500m 넘게 달리면 부화 망치도 아이템에 넣는다`() = runTest {
        settle(RunnerRunResult(distanceMeters = 512, coins = 0))

        assertEquals(GameConfig.NewUser.GOLD + 51, gold)
        assertEquals(1, hammers)
    }

    @Test
    fun `처음 달린 기록은 최고 기록이 된다`() = runTest {
        val settlement = settle(RunnerRunResult(distanceMeters = 123, coins = 0))

        assertTrue(settlement.isNewBest)
        assertEquals(123L, settlement.bestScore)
        assertEquals(123L, data.recordsState.value[MiniGameType.RUNNER])
    }

    @Test
    fun `최고 기록보다 못 달려도 보상은 받고 기록은 그대로다`() = runTest {
        settle(RunnerRunResult(distanceMeters = 300, coins = 0))

        val second = settle(RunnerRunResult(distanceMeters = 100, coins = 2))

        assertFalse(second.isNewBest)
        assertEquals(300L, second.bestScore)
        assertEquals(300L, data.recordsState.value[MiniGameType.RUNNER])
        assertEquals(GameConfig.NewUser.GOLD + 30 + 20, gold)
    }

    @Test
    fun `기록 저장이 실패하면 골드도 지급하지 않는다`() = runTest {
        data.failRecordSubmit = true

        try {
            settle(RunnerRunResult(distanceMeters = 600, coins = 10))
            fail("저장 실패가 그대로 전달돼야 해요")
        } catch (expected: IllegalStateException) {
            // 트랜잭션이 되돌려졌다.
        }

        assertEquals(GameConfig.NewUser.GOLD, gold)
        assertEquals(0, hammers)
        assertEquals(null, data.recordsState.value[MiniGameType.RUNNER])
    }

    @Test
    fun `거의 못 달렸으면 재화는 그대로다`() = runTest {
        val settlement = settle(RunnerRunResult(distanceMeters = 5, coins = 0))

        assertEquals(0L, settlement.reward.totalGold)
        assertEquals(GameConfig.NewUser.GOLD, gold)
    }
}
