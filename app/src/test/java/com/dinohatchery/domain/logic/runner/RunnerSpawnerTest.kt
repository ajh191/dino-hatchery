package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.config.GameConfig.Runner.Spawn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RunnerSpawnerTest {

    private fun plans(seed: Int, count: Int): List<SpawnPlan> {
        val spawner = RunnerSpawner(Random(seed))
        return generateSequence(spawner.first()) { spawner.next(it) }.take(count).toList()
    }

    @Test
    fun `첫 장애물은 정해진 시각에 닿는다`() {
        assertEquals(Spawn.FIRST_OBSTACLE_SECONDS, RunnerSpawner(Random(1)).first().arrivalSeconds, 0.0)
    }

    @Test
    fun `초반 20초는 간격이 넉넉하고 그 뒤는 보통 간격이다`() {
        val easySeconds = Runner.EASY_PHASE_MILLIS / 1_000.0
        (1..5).forEach { seed ->
            val gaps = plans(seed, count = 80).zipWithNext { prev, next -> prev.arrivalSeconds to next.arrivalSeconds - prev.arrivalSeconds }
            val (easy, normal) = gaps.partition { (prevArrival, _) -> prevArrival < easySeconds }
            assertTrue(easy.isNotEmpty() && normal.isNotEmpty())
            easy.forEach { (_, gap) -> assertTrue("초반 간격 $gap", gap in Spawn.EASY_GAP_MIN_SECONDS..Spawn.EASY_GAP_MAX_SECONDS) }
            normal.forEach { (_, gap) -> assertTrue("보통 간격 $gap", gap in Spawn.NORMAL_GAP_MIN_SECONDS..Spawn.NORMAL_GAP_MAX_SECONDS) }
        }
    }

    @Test
    fun `가장 좁은 간격도 점프 체공 시간보다 넉넉하다`() {
        val airSeconds = 2 * Runner.Physics.JUMP_VELOCITY / Runner.Physics.GRAVITY
        assertTrue(Spawn.NORMAL_GAP_MIN_SECONDS > airSeconds + 0.5)
        assertTrue(Spawn.EASY_GAP_MIN_SECONDS > Spawn.NORMAL_GAP_MAX_SECONDS)
    }

    @Test
    fun `세 종류 장애물이 모두 나오고 코인 아치는 나무 위에만 놓는다`() {
        val all = plans(seed = 11, count = 300)

        assertEquals(ObstacleKind.entries.toSet(), all.map { it.kind }.toSet())
        all.filter { it.coins == CoinPattern.Arc }.forEach { assertEquals(ObstacleKind.TREE, it.kind) }
        all.filter { !RunnerSpawner.isEasy(it.arrivalSeconds) }.mapNotNull { it.coins as? CoinPattern.Row }.forEach {
            assertTrue(it.count in Spawn.COIN_ROW_MIN..Spawn.COIN_ROW_MAX)
        }
    }

    @Test
    fun `초반 20초에는 나무 아치가 아니면 늘 긴 코인 줄이 나온다`() {
        val easy = plans(seed = 5, count = 300).filter { RunnerSpawner.isEasy(it.arrivalSeconds) }
        assertTrue(easy.isNotEmpty())
        easy.forEach {
            when (val c = it.coins) {
                CoinPattern.Arc -> assertEquals(ObstacleKind.TREE, it.kind)
                is CoinPattern.Row -> assertTrue(c.count in Spawn.EASY_COIN_ROW_MIN..Spawn.EASY_COIN_ROW_MAX)
                CoinPattern.None -> throw AssertionError("초반에는 코인이 늘 있어야 해요: $it")
            }
        }
    }

    @Test
    fun `같은 씨앗이면 같은 순서로 나온다`() {
        assertEquals(plans(seed = 42, count = 30), plans(seed = 42, count = 30))
    }
}
