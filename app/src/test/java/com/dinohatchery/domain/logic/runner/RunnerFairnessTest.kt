package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.config.GameConfig.Runner.Speed
import com.dinohatchery.core.designsystem.dino.DinoSprites
import com.dinohatchery.core.designsystem.dino.GridDinoFrameBounds
import com.dinohatchery.feature.minigame.runner.runnerCharacter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 완료 기준: 30종 중 아무 공룡으로 해도 충돌 판정이 공정하다 (명세 11-2, 결정 D-210·D-212).
 * 공룡 모양은 실제 도트 프레임(코드 격자)의 불투명 픽셀 영역에서 만든다.
 */
class RunnerFairnessTest {

    private val dt = Physics.STEP_SECONDS

    private val characters: Map<String, RunnerCharacter> = DinoSprites.all.associate { sprite ->
        sprite.speciesId to requireNotNull(GridDinoFrameBounds.runnerCharacter(sprite.speciesId)) { sprite.speciesId }
    }

    private fun engine(character: RunnerCharacter) = RunnerEngine(Random(1), autoSpawn = false, character = character)

    private fun RunnerEngine.run(seconds: Double, beforeStep: RunnerEngine.(step: Int) -> Unit = {}) {
        repeat((seconds / dt).roundToInt()) { i ->
            beforeStep(i)
            step(dt)
        }
    }

    private fun RunnerEngine.passed(o: Obstacle) = o.x + o.kind.width < player.box.left

    @Test
    fun `30종 모두 러닝 모양을 만들 수 있고 발은 땅에 닿는다`() {
        assertEquals(30, characters.size)
        characters.forEach { (id, c) ->
            listOf(RunnerPose.RUN_A, RunnerPose.RUN_B, RunnerPose.SLIDE).forEach { pose ->
                assertEquals("$id $pose 발 높이", 0.0, c.box(pose, 0.0, 0.0).bottom, 1e-9)
            }
            assertTrue("$id 점프하면 다리를 모아 발이 떠 있다", c.box(RunnerPose.JUMP, 0.0, 0.0).bottom > 0.0)
            assertTrue("$id 숙이면 낮아진다", c.box(RunnerPose.SLIDE, 0.0, 0.0).top < c.box(RunnerPose.RUN_A, 0.0, 0.0).top)
        }
    }

    @Test
    fun `30종 모두 서 있으면 익룡에 부딪히고 숙이면 밑으로 지나간다`() {
        characters.forEach { (id, c) ->
            val standing = engine(c)
            standing.placeObstacle(ObstacleKind.PTEROSAUR, standing.player.box.right + 1.0)
            standing.run(1.5)
            assertTrue("$id: 서 있는데 익룡을 지나쳤어요", standing.isOver)

            val sliding = engine(c)
            val ptero = sliding.placeObstacle(ObstacleKind.PTEROSAUR, sliding.player.box.right + 1.0)
            sliding.pressSlide()
            sliding.run(1.5)
            assertFalse("$id: 숙였는데 익룡에 부딪혔어요", sliding.isOver)
            assertTrue(sliding.passed(ptero))

            // 같은 여유: 숙인 히트박스 위 ↔ 익룡 히트박스 아래 = 익룡 히트박스 아래 ↔ 선 히트박스 위.
            val pteroHitBottom = ptero.box.shrink(com.dinohatchery.core.config.GameConfig.Runner.HITBOX_INSET_PERCENT).bottom
            val slideGap = pteroHitBottom - c.hitbox(RunnerPose.SLIDE, 0.0, 0.0).top
            assertTrue("$id 숙였을 때 여유 ${"%.2f".format(slideGap)}m", slideGap >= MIN_PTEROSAUR_GAP_METERS)
        }
    }

    /**
     * 결정(D-220): 익룡은 숙여야만 피한다. 미리 뛰든, 닿기 직전에 뛰든, 어느 순간에 점프해도 부딪힌다.
     * (점프 → 착지 → 그대로 서 있기도 포함: 그때는 서 있어서 부딪힌다.)
     */
    @Test
    fun `30종 모두 익룡은 언제 점프해도 부딪힌다`() {
        characters.forEach { (id, c) ->
            (0 until PTERO_JUMP_SEARCH_STEPS).forEach { delay ->
                val e = engine(c)
                val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.player.box.right + OBSTACLE_START_METERS)
                e.run(2.0) { step -> if (step == delay) jump() }
                assertTrue("$id: ${delay}스텝에 뛰었는데 익룡을 지나쳤어요", e.isOver)
                assertEquals(id, ptero.id, e.crashedObstacleId)
            }
        }
    }

    /**
     * 점프 타이밍 여유: 나무·운석을 넘을 수 있는 "누르는 순간" 의 폭. 공룡 그림이 길수록 좁아지고,
     * 장애물이 가장 천천히 다가오는 시작 속도에서 가장 좁다 → 시작 속도로 잰다.
     */
    @Test
    fun `30종 모두 나무와 운석을 넘는 점프 타이밍 여유가 충분하다`() {
        val windows = characters.mapValues { (_, c) ->
            listOf(ObstacleKind.TREE, ObstacleKind.METEOR).associateWith { kind -> jumpWindowSeconds(c, kind) }
        }
        windows.forEach { (id, byKind) ->
            byKind.forEach { (kind, window) ->
                assertTrue("$id $kind 점프 여유 ${"%.3f".format(window)}초", window >= MIN_JUMP_WINDOW_SECONDS)
            }
        }
        println(
            "점프 여유(초) 가장 좁은 공룡: " +
                windows.entries.minBy { it.value.values.min() }.let { "${it.key} ${it.value}" },
        )
    }

    private fun jumpWindowSeconds(c: RunnerCharacter, kind: ObstacleKind): Double {
        val okSteps = (0 until WINDOW_SEARCH_STEPS).count { delay ->
            val e = engine(c)
            val o = e.placeObstacle(kind, e.player.box.right + OBSTACLE_START_METERS)
            e.run(2.0) { step -> if (step == delay) jump() }
            !e.isOver && e.passed(o)
        }
        return okSteps * dt
    }

    /** 늘 같은 반응으로 피하는 로봇이 어떤 공룡으로도 2분(최고 속도 포함) 동안 부딪히지 않는다. */
    @Test
    fun `30종 모두 잘 피하면 2분 동안 계속 달릴 수 있다`() {
        characters.forEach { (id, c) ->
            (1..3).forEach { seed ->
                val e = RunnerEngine(Random(seed), character = c)
                e.run(120.0) { autoPilot() }
                assertFalse("$id 씨앗 $seed: ${e.elapsedSeconds}초에 부딪혔어요", e.isOver)
                assertEquals(Speed.MAX, e.speed, 0.0)
            }
        }
    }

    private companion object {
        /** 아이가 누르는 순간이 이만큼 어긋나도 넘을 수 있어야 한다. */
        const val MIN_JUMP_WINDOW_SECONDS = 0.2
        const val MIN_PTEROSAUR_GAP_METERS = 0.08
        const val OBSTACLE_START_METERS = 3.0

        /** 장애물이 공룡에 닿기까지(약 0.5초) + 넉넉히. */
        const val WINDOW_SEARCH_STEPS = 120

        /**
         * 익룡(3m 앞)이 닿기 한참 전(뛰었다 착지)부터 닿은 뒤(약 0.43초 + 공룡 길이만큼)까지 모든 스텝에서 뛰어 본다.
         * 서 있다가 먼저 부딪혀 끝난 판에서는 점프가 무시된다.
         */
        const val PTERO_JUMP_SEARCH_STEPS = 120
    }
}
