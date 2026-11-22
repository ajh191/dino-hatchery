package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunMilestoneRulesTest {

    private val all = GameConfig.RunMilestones.ALL

    @Test
    fun `넘은 단계를 모두 거리 순으로 준다`() {
        assertEquals(listOf("run_500", "run_1000"), RunMilestoneRules.newlyReached(1_234, emptySet()).map { it.id })
        assertEquals(all.map { it.id }, RunMilestoneRules.newlyReached(5_000, emptySet()).map { it.id })
    }

    @Test
    fun `딱 그 거리면 달성이고 1m 모자라면 아니다`() {
        assertEquals(listOf("run_500"), RunMilestoneRules.newlyReached(500, emptySet()).map { it.id })
        assertTrue(RunMilestoneRules.newlyReached(499, emptySet()).isEmpty())
    }

    @Test
    fun `이미 받은 단계는 다시 주지 않는다`() {
        assertEquals(listOf("run_1000"), RunMilestoneRules.newlyReached(1_500, setOf("run_500")).map { it.id })
        assertTrue(RunMilestoneRules.newlyReached(1_500, setOf("run_500", "run_1000")).isEmpty())
    }

    @Test
    fun `다음 목표는 가장 가까운 못 받은 단계다`() {
        val goal = RunMilestoneRules.goal(bestMeters = 700, achievedIds = setOf("run_500"))
        assertEquals("run_1000", goal.next?.id)
        assertEquals(0.7f, goal.progress, 0.0001f)
    }

    @Test
    fun `모두 받으면 다음 목표가 없고 막대는 가득 찬다`() {
        val goal = RunMilestoneRules.goal(bestMeters = 2_345, achievedIds = all.map { it.id }.toSet())
        assertNull(goal.next)
        assertEquals(1f, goal.progress, 0f)
    }

    @Test
    fun `기록 달성 보상 합계는 60다이아다`() {
        assertEquals(60L, all.sumOf { it.diamonds })
        assertEquals(listOf(500 to 10L, 1_000 to 20L, 2_000 to 30L), all.map { it.distanceMeters to it.diamonds })
    }
}
