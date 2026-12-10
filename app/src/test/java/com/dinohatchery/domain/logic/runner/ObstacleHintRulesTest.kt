package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner.Hint
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 첫 장애물 손가락 안내 규칙 (R-6, D-322). */
class ObstacleHintRulesTest {
    private val dt = Physics.STEP_SECONDS

    /** 장애물을 직접 놓는 엔진. */
    private fun engine() = RunnerEngine(Random(1), autoSpawn = false)

    private fun RunnerEngine.timeToReach(o: Obstacle) = (o.x - player.box.right) / (speed + o.kind.ownSpeed)

    /** 닿기까지 [seconds] 남을 때까지 달린다. */
    private fun RunnerEngine.runUntilTimeToReach(o: Obstacle, seconds: Double) {
        while (timeToReach(o) > seconds) step(dt)
    }

    private fun RunnerEngine.run(seconds: Double) = repeat((seconds / dt).toInt()) { if (!isOver) step(dt) }

    /**
     * 해냄이 될 때까지(최대 2초) 달린다. 지나간 장애물은 화면 왼쪽 밖에서 곧 지워지므로
     * 화면은 프레임마다 확인한다(RunnerViewModel.updateObstacleHint).
     */
    private fun RunnerEngine.runUntilCleared(): Boolean {
        repeat((2.0 / dt).toInt()) {
            if (isOver) return false
            if (ObstacleHintRules.clearedObstacle(this)) return true
            step(dt)
        }
        return false
    }

    @Test
    fun `장애물이 없으면 안내하지 않는다`() {
        assertNull(ObstacleHintRules.hintFor(engine()))
    }

    @Test
    fun `땅 장애물은 닿기 직전에만 점프 버튼을 가리킨다`() {
        listOf(ObstacleKind.TREE, ObstacleKind.METEOR).forEach { kind ->
            val e = engine()
            val o = e.placeObstacle(kind, e.player.box.right + 15.0)
            assertNull("$kind 가 멀리 있을 때", ObstacleHintRules.hintFor(e))

            e.runUntilTimeToReach(o, Hint.LEAD_SECONDS)
            assertEquals(kind.name, ObstacleHintAction.JUMP, ObstacleHintRules.hintFor(e))
        }
    }

    @Test
    fun `익룡은 슬라이딩 버튼을 가리킨다`() {
        val e = engine()
        val o = e.placeObstacle(ObstacleKind.PTEROSAUR, e.player.box.right + 15.0)

        e.runUntilTimeToReach(o, Hint.LEAD_SECONDS)

        assertEquals(ObstacleHintAction.SLIDE, ObstacleHintRules.hintFor(e))
    }

    @Test
    fun `손가락을 보고 반응해 누르면 넘을 수 있고 넘은 뒤에는 해냄이다`() {
        // 아이 반응 0.5~0.8초 → 닿기 0~0.3초 전에 누른다(LEAD_SECONDS 를 정한 근거).
        listOf(0.5, 0.65, 0.75).forEach { reaction ->
            listOf(ObstacleKind.TREE, ObstacleKind.METEOR).forEach { kind ->
                val e = engine()
                val o = e.placeObstacle(kind, e.player.box.right + 15.0)
                while (ObstacleHintRules.hintFor(e) == null) e.step(dt)
                e.run(reaction)
                assertFalse("$kind 반응 $reaction 초: 아직 안 넘었다", ObstacleHintRules.clearedObstacle(e))

                e.jump()

                assertTrue("$kind 반응 $reaction 초에 못 넘었어요", e.runUntilCleared())
                assertNull(ObstacleHintRules.hintFor(e))
                assertEquals(ObstacleState.ACTIVE, o.state)
            }
        }
    }

    @Test
    fun `부딪히면 안내도 해냄도 없다`() {
        val e = engine()
        e.placeObstacle(ObstacleKind.TREE, e.player.box.right + 2.0)

        e.run(1.5)

        assertTrue(e.isOver)
        assertNull(ObstacleHintRules.hintFor(e))
        assertFalse(ObstacleHintRules.clearedObstacle(e))
    }

    @Test
    fun `첫 장애물을 넘은 뒤에도 다음 장애물이 다가오면 그 버튼을 가리킨다`() {
        val e = engine()
        e.placeObstacle(ObstacleKind.TREE, e.player.box.right + 1.2)
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.player.box.right + 25.0)
        e.jump()
        assertTrue(e.runUntilCleared())

        e.runUntilTimeToReach(ptero, Hint.LEAD_SECONDS)

        assertEquals(ObstacleHintAction.SLIDE, ObstacleHintRules.hintFor(e))
    }
}
