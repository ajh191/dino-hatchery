package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.config.GameConfig.Runner.Size
import com.dinohatchery.core.config.GameConfig.Runner.Speed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class RunnerEngineTest {

    private val dt = Physics.STEP_SECONDS

    /** 장애물·코인을 직접 놓는 엔진. */
    private fun engine() = RunnerEngine(Random(1), autoSpawn = false)

    private fun RunnerEngine.run(seconds: Double, beforeStep: RunnerEngine.() -> Unit = {}) {
        repeat((seconds / dt).roundToInt()) {
            beforeStep()
            step(dt)
        }
    }

    /** 공룡 앞쪽 끝에서 [meters] 앞의 월드 x. */
    private fun RunnerEngine.ahead(meters: Double) = distance + Size.PLAYER_X + Size.PLAYER_WIDTH + meters

    /** 공룡을 완전히 지나갔다. */
    private fun RunnerEngine.passed(o: Obstacle) = o.x + o.kind.width < distance + Size.PLAYER_X

    // ─── 달리기 ───

    @Test
    fun `처음에는 땅에 서서 시작 속도로 달린다`() {
        val e = engine()
        assertTrue(e.player.isOnGround)
        assertEquals(Speed.START, e.speed, 0.0)

        e.run(1.0)

        // 거리 = ∫(6 + 0.08t)dt (0~1초) = 6.04m
        assertEquals(6.04, e.distance, 0.01)
        assertEquals(6, e.distanceMeters)
    }

    @Test
    fun `속도는 점점 빨라지다가 최고 속도에서 멈춘다`() {
        val e = engine()
        e.run(10.0)
        assertEquals(Speed.START + Speed.GAIN_PER_SECOND * 10, e.speed, 0.01)

        e.run(100.0)
        assertEquals(Speed.MAX, e.speed, 0.0)
    }

    // ─── 점프·슬라이딩 ───

    @Test
    fun `점프는 약 1점6m 까지 오르고 약 0점7초 뒤에 내려온다`() {
        val e = engine()
        e.jump()
        e.step(dt)
        var apex = 0.0
        var airSeconds = dt
        while (!e.player.isOnGround) {
            apex = max(apex, e.player.y)
            e.step(dt)
            airSeconds += dt
        }

        assertEquals(1.59, apex, 0.05)
        assertEquals(0.7, airSeconds, 0.03)
        assertEquals(listOf(RunnerEvent.JUMP), e.drainEvents())
    }

    @Test
    fun `공중에서 누르면 다시 뛰지 않는다`() {
        val e = engine()
        e.jump()
        e.run(0.2)
        e.jump() // 착지까지 0.5초 남음 → 기억했다가 잊어버린다
        e.run(1.0)

        assertEquals(listOf(RunnerEvent.JUMP), e.drainEvents())
        assertTrue(e.player.isOnGround)
    }

    @Test
    fun `착지 직전에 누른 점프는 착지하자마자 뛴다`() {
        val e = engine()
        e.jump()
        e.run(0.62) // 착지 약 0.07초 전
        e.jump()
        e.run(0.15)

        assertEquals(listOf(RunnerEvent.JUMP, RunnerEvent.JUMP), e.drainEvents())
        assertFalse(e.player.isOnGround)
    }

    @Test
    fun `슬라이딩 버튼을 짧게 눌러도 0점6초 동안 몸을 낮춘다`() {
        val e = engine()
        e.pressSlide()
        e.step(dt)
        e.releaseSlide()
        assertTrue(e.player.isSliding)
        assertEquals(Size.PLAYER_SLIDE_HEIGHT, e.player.height, 0.0)

        e.run(0.55)
        assertTrue(e.player.isSliding)
        e.run(0.1)
        assertFalse(e.player.isSliding)
        assertEquals(Size.PLAYER_HEIGHT, e.player.height, 0.0)
    }

    @Test
    fun `슬라이딩 버튼을 꾹 누르고 있으면 뗄 때까지 계속 숙인다`() {
        val e = engine()
        e.pressSlide()

        e.run(2.0) // 최소 시간(0.6초)보다 훨씬 오래
        assertTrue(e.player.isSliding)

        e.releaseSlide()
        e.step(dt)
        assertFalse("0.6초가 지났으면 떼자마자 일어나요", e.player.isSliding)
    }

    @Test
    fun `0점6초 전에 떼면 0점6초까지 채우고 일어난다`() {
        val e = engine()
        e.pressSlide()
        e.run(0.2)
        e.releaseSlide()

        e.run(0.35) // 누른 지 0.55초
        assertTrue(e.player.isSliding)
        e.run(0.1) // 누른 지 0.65초
        assertFalse(e.player.isSliding)
    }

    @Test
    fun `슬라이딩 중에 점프하면 일어나서 뛰고 계속 누르고 있으면 착지한 뒤 다시 숙인다`() {
        val e = engine()
        e.pressSlide()
        e.run(0.2)
        e.jump()
        e.step(dt)

        assertFalse("공중에서는 숙이지 않아요", e.player.isSliding)
        assertTrue(e.player.y > 0)

        e.run(1.0) // 착지(약 0.7초)
        assertTrue(e.player.isOnGround)
        assertTrue("버튼을 아직 누르고 있으니 다시 숙여요", e.player.isSliding)
    }

    @Test
    fun `공중에서 슬라이딩을 누르면 빨리 내려와 착지하자마자 슬라이딩한다`() {
        val e = engine()
        e.jump()
        e.run(0.15)
        e.pressSlide()
        e.releaseSlide() // 짧게 눌러도 착지 후 0.6초 숙인다
        var fallSeconds = 0.0
        while (!e.player.isOnGround) {
            e.step(dt)
            fallSeconds += dt
        }

        assertTrue("보통 착지(0.55초 뒤)보다 빨라야 해요: $fallSeconds", fallSeconds < 0.3)
        assertTrue(e.player.isSliding)
    }

    // ─── 충돌 ───

    @Test
    fun `가만히 서 있으면 나무에 부딪혀 끝난다`() {
        val e = engine()
        val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))

        e.run(1.0)

        assertTrue(e.isOver)
        assertEquals(tree.id, e.crashedObstacleId)
        assertTrue(RunnerEvent.CRASH in e.drainEvents())
    }

    @Test
    fun `점프하면 나무와 굴러오는 운석을 넘는다`() {
        listOf(ObstacleKind.TREE, ObstacleKind.METEOR).forEach { kind ->
            val e = engine()
            val obstacle = e.placeObstacle(kind, e.ahead(1.2))
            e.jump()

            e.run(1.5)

            assertFalse("$kind 에 부딪혔어요", e.isOver)
            assertTrue("$kind 를 지나가야 해요", e.passed(obstacle))
        }
    }

    @Test
    fun `서 있으면 익룡에 부딪히고 슬라이딩하면 밑으로 지나간다`() {
        val standing = engine()
        standing.placeObstacle(ObstacleKind.PTEROSAUR, standing.ahead(1.0))
        standing.run(1.0)
        assertTrue(standing.isOver)

        val sliding = engine()
        val ptero = sliding.placeObstacle(ObstacleKind.PTEROSAUR, sliding.ahead(1.0))
        sliding.pressSlide()
        sliding.run(1.0)
        assertFalse(sliding.isOver)
        assertTrue(sliding.passed(ptero))
    }

    @Test
    fun `히트박스가 그림보다 작아서 살짝 스치는 것은 봐준다`() {
        // 점프를 조금씩 늦게 해 보면서 "그림은 닿았지만 부딪히지 않은" 판이 있는지 찾는다.
        val forgiven = (0..40).any { delaySteps ->
            val e = engine()
            val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(1.0))
            var touchedDrawing = false
            var stepIndex = 0
            e.run(1.5) {
                if (stepIndex++ == delaySteps) jump()
                val left = distance + Size.PLAYER_X
                val drawn = Box(left, player.y, left + player.width, player.y + player.height)
                if (drawn.intersects(tree.box)) touchedDrawing = true
            }
            touchedDrawing && !e.isOver
        }
        assertTrue("그림끼리 닿아도 히트박스가 안 닿으면 계속 달려야 해요", forgiven)
    }

    @Test
    fun `그만하면 부딪히지 않고 끝나고 더 움직이지 않는다`() {
        val e = engine()
        e.run(1.0)
        e.end()
        val distance = e.distance

        e.run(1.0)

        assertTrue(e.isOver)
        assertNull(e.crashedObstacleId)
        assertEquals(distance, e.distance, 0.0)
    }

    // ─── 코인 ───

    @Test
    fun `땅 위 코인은 달리기만 해도 먹고 한 번만 센다`() {
        val e = engine()
        e.placeCoin(e.ahead(1.0), Size.COIN_ROW_Y)
        e.placeCoin(e.ahead(1.0 + Size.COIN_SPACING), Size.COIN_ROW_Y)

        e.run(1.0)
        assertEquals(2, e.coinsCollected)
        assertEquals(listOf(RunnerEvent.COIN, RunnerEvent.COIN), e.drainEvents())

        e.run(1.0)
        assertEquals(2, e.coinsCollected)
        assertTrue(e.drainEvents().isEmpty())
    }

    @Test
    fun `높이 떠 있는 코인은 점프해야 먹는다`() {
        val running = engine()
        running.placeCoin(running.ahead(2.0), Size.COIN_ARC_HIGH_Y)
        running.run(1.0)
        assertEquals(0, running.coinsCollected)

        val jumping = engine()
        jumping.placeCoin(jumping.ahead(2.0), Size.COIN_ARC_HIGH_Y)
        jumping.jump()
        jumping.run(1.0)
        assertEquals(1, jumping.coinsCollected)
    }

    // ─── 장애물 배치 ───

    @Test
    fun `첫 장애물은 종류와 상관없이 약 3초에 공룡에 닿는다`() {
        ObstacleKind.entries.forEach { kind ->
            // 그 종류가 첫 장애물로 나오는 씨앗을 찾는다(엔진 안 배치기도 같은 순서로 뽑는다).
            val seed = (0 until 1_000).first { RunnerSpawner(Random(it)).first().kind == kind }
            val e = RunnerEngine(Random(seed))
            e.run(10.0)

            assertTrue(e.isOver)
            // 운석·익룡은 땅보다 빨리 다가오지만 "닿는 시각" 으로 배치해서 똑같이 약 3초에 닿는다.
            assertEquals("$kind 가 닿은 시각", 3.05, e.elapsedSeconds, 0.15)
        }
    }

    /**
     * 공정성: 늘 같은 반응 속도로 피하는 로봇이 2분(최고 속도 포함) 동안 한 번도 안 부딪힌다
     * → 어떤 씨앗에서도 피할 수 없는 장애물 조합이 나오지 않는다. 코인도 먹을 수 있다.
     */
    @Test
    fun `잘 피하면 2분 동안 계속 달릴 수 있다`() {
        (1..8).forEach { seed ->
            val e = RunnerEngine(Random(seed))
            e.run(120.0) { autoPilot() }

            assertFalse("씨앗 $seed: ${e.elapsedSeconds}초에 부딪혔어요", e.isOver)
            assertTrue("씨앗 $seed: 코인을 하나도 못 먹었어요", e.coinsCollected > 0)
            assertEquals(Speed.MAX, e.speed, 0.0)
        }
    }

    /** 다음 장애물이 0.12~0.15초 뒤에 닿을 때 점프하거나 슬라이딩하는 로봇. */
    private fun RunnerEngine.autoPilot() {
        val front = distance + Size.PLAYER_X + Size.PLAYER_WIDTH
        val next = obstacles.filter { it.x + it.kind.width > distance + Size.PLAYER_X }.minByOrNull { it.x } ?: return
        val timeToReach = (next.x - front) / (speed + next.kind.ownSpeed)
        when (next.kind) {
            // 익룡이 다가오면 슬라이딩 버튼을 꾹 누르고, 다 지나갈 때까지 누르고 있다.
            ObstacleKind.PTEROSAUR -> if (timeToReach < BOT_SLIDE_SECONDS && !player.isSliding) pressSlide()
            ObstacleKind.TREE, ObstacleKind.METEOR -> {
                releaseSlide()
                if (timeToReach < BOT_JUMP_SECONDS && player.isOnGround) jump()
            }
        }
    }

    // ─── 상자 ───

    @Test
    fun `상자를 줄이면 사방으로 같은 비율만큼 작아진다`() {
        val box = Box(left = 0.0, bottom = 0.0, right = 2.0, top = 1.0).shrink(10)
        assertEquals(Box(0.2, 0.1, 1.8, 0.9), box)
    }

    @Test
    fun `모서리가 딱 닿기만 한 상자는 겹치지 않는다`() {
        val a = Box(0.0, 0.0, 1.0, 1.0)
        assertFalse(a.intersects(Box(1.0, 0.0, 2.0, 1.0)))
        assertTrue(a.intersects(Box(0.99, 0.0, 2.0, 1.0)))
    }

    private companion object {
        const val BOT_JUMP_SECONDS = 0.12
        const val BOT_SLIDE_SECONDS = 0.15
    }
}
