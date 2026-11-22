package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newObserveRunGoal
import com.dinohatchery.testutil.newSettleRunnerGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-ECON-003 러닝 기록 달성 보상 (정산에 연결). */
class RunMilestoneSettleTest {

    private val data = FakeGameData().seedNewUser()
    private val bus = GameEventBus()
    private val settle = newSettleRunnerGame(data, bus)
    private val diamond get() = data.walletState.value.diamond

    @Test
    fun `한 번에 여러 단계를 넘으면 모두 준다`() = runTest {
        val settlement = settle(RunnerRunResult(distanceMeters = 1_234, coins = 0))
        assertEquals(listOf("run_500", "run_1000"), settlement.milestones.map { it.id })
        assertEquals(30L, settlement.milestoneDiamonds)
        assertEquals(GameConfig.NewUser.DIAMOND + 30, diamond)
    }

    @Test
    fun `기록 단계는 1번만 지급한다`() = runTest {
        settle(RunnerRunResult(distanceMeters = 600, coins = 0))
        val again = settle(RunnerRunResult(distanceMeters = 900, coins = 0))
        assertTrue(again.milestones.isEmpty())
        assertEquals(GameConfig.NewUser.DIAMOND + 10, diamond)

        val farther = settle(RunnerRunResult(distanceMeters = 2_500, coins = 0))
        assertEquals(listOf("run_1000", "run_2000"), farther.milestones.map { it.id })
        assertEquals(GameConfig.NewUser.DIAMOND + 60, diamond)

        assertTrue(settle(RunnerRunResult(distanceMeters = 3_000, coins = 0)).milestones.isEmpty())
        assertEquals(GameConfig.NewUser.DIAMOND + 60, diamond)
    }

    @Test
    fun `거리 보상 배율은 기록 판정에 쓰지 않는다`() = runTest {
        // 갈리미무스(DISTANCE_BONUS 1.5배): 400m × 1.5 = 600 이지만 실제로는 400m 다.
        val settlement = settle(RunnerRunResult(distanceMeters = 400, coins = 0, distanceRewardScale = 1.5))
        assertTrue(settlement.milestones.isEmpty())
        assertEquals(GameConfig.NewUser.DIAMOND, diamond)
    }

    @Test
    fun `보상이 생기기 전에 이미 넘은 기록은 다음 판에서 한 번만 받는다`() = runTest {
        data.recordsState.value = mapOf(com.dinohatchery.domain.model.MiniGameType.RUNNER to 1_050L) // 예전 최고 기록
        val short = settle(RunnerRunResult(distanceMeters = 80, coins = 0))
        assertEquals(listOf("run_500", "run_1000"), short.milestones.map { it.id })
        assertTrue(settle(RunnerRunResult(distanceMeters = 80, coins = 0)).milestones.isEmpty())
        assertEquals(GameConfig.NewUser.DIAMOND + 30, diamond)
    }

    @Test
    fun `정산이 실패하면 기록 달성도 되돌린다`() = runTest {
        data.failRecordSubmit = true
        runCatching { settle(RunnerRunResult(distanceMeters = 700, coins = 0)) }
        data.failRecordSubmit = false
        assertTrue(data.milestonesState.value.isEmpty())
        assertEquals(GameConfig.NewUser.DIAMOND, diamond)
        assertEquals(listOf("run_500"), settle(RunnerRunResult(distanceMeters = 700, coins = 0)).milestones.map { it.id })
    }

    @Test
    fun `정산하면 실제 거리와 코인으로 미션 이벤트를 보낸다`() = runTest {
        val events = mutableListOf<GameEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { bus.events.collect { events += it } }
        settle(RunnerRunResult(distanceMeters = 321, coins = 9, distanceRewardScale = 1.5))
        assertEquals(listOf<GameEvent>(GameEvent.RunFinished(distanceMeters = 321, coins = 9)), events)
    }

    @Test
    fun `로비의 다음 목표는 달성하면 다음 단계로 넘어간다`() = runTest {
        val goal = newObserveRunGoal(data)
        assertEquals("run_500", goal().first().next?.id)
        settle(RunnerRunResult(distanceMeters = 1_100, coins = 0))
        val after = goal().first()
        assertEquals("run_2000", after.next?.id)
        assertEquals(1_100L, after.bestMeters)
        settle(RunnerRunResult(distanceMeters = 2_000, coins = 0))
        assertNull(goal().first().next)
    }
}
