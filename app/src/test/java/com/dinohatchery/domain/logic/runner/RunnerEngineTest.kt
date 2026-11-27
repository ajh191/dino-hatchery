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

    /** 공룡 그림 앞쪽 끝에서 [meters] 앞의 월드 x. */
    private fun RunnerEngine.ahead(meters: Double) = player.box.right + meters

    /** 공룡을 완전히 지나갔다. */
    private fun RunnerEngine.passed(o: Obstacle) = o.x + o.kind.width < player.box.left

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
        assertEquals(listOf(RunnerEvent.JUMP, RunnerEvent.LAND), e.drainEvents())
    }

    @Test
    fun `공중에서 누르면 다시 뛰지 않는다`() {
        val e = engine()
        e.jump()
        e.run(0.2)
        e.jump() // 착지까지 0.5초 남음 → 기억했다가 잊어버린다
        e.run(1.0)

        assertEquals(listOf(RunnerEvent.JUMP, RunnerEvent.LAND), e.drainEvents())
        assertTrue(e.player.isOnGround)
    }

    @Test
    fun `착지 직전에 누른 점프는 착지하자마자 뛴다`() {
        val e = engine()
        e.jump()
        e.run(0.62) // 착지 약 0.07초 전
        e.jump()
        e.run(0.15)

        assertEquals(listOf(RunnerEvent.JUMP, RunnerEvent.LAND, RunnerEvent.JUMP), e.drainEvents())
        assertFalse(e.player.isOnGround)
    }

    @Test
    fun `슬라이딩 버튼을 짧게 눌렀다 떼면 바로 일어난다`() {
        val e = engine()
        e.pressSlide()
        e.step(dt)
        assertTrue(e.player.isSliding)
        assertEquals(RunnerPose.SLIDE, e.player.pose)

        e.releaseSlide()
        e.step(dt)
        assertFalse("떼자마자 일어나요(최소 시간 없음)", e.player.isSliding)
        assertTrue(e.player.pose == RunnerPose.RUN_A || e.player.pose == RunnerPose.RUN_B)
        assertEquals("슬라이딩 소리는 시작할 때 한 번", listOf(RunnerEvent.SLIDE), e.drainEvents())
    }

    @Test
    fun `꾹 누르고 있는 동안 슬라이딩 소리는 한 번만 난다`() {
        val e = engine()
        e.pressSlide()
        e.run(2.0)
        assertEquals(listOf(RunnerEvent.SLIDE), e.drainEvents())
    }

    @Test
    fun `슬라이딩 버튼을 꾹 누르고 있으면 뗄 때까지 계속 숙인다`() {
        val e = engine()
        e.pressSlide()

        e.run(2.0)
        assertTrue(e.player.isSliding)

        e.releaseSlide()
        e.step(dt)
        assertFalse("떼자마자 일어나요", e.player.isSliding)
    }

    @Test
    fun `슬라이딩 중에는 점프할 수 없고 일어난 뒤에 저절로 뛰지도 않는다`() {
        val e = engine()
        e.pressSlide()
        e.run(0.2)
        e.drainEvents()
        e.jump()
        e.step(dt)

        assertTrue(e.player.isSliding)
        assertTrue(e.player.isOnGround)
        assertEquals(0.0, e.player.y, 0.0)

        e.releaseSlide()
        e.run(0.3)
        assertTrue("슬라이딩 중 누른 점프는 버려져요", e.player.isOnGround)
        assertTrue(RunnerEvent.JUMP !in e.drainEvents())

        // 일어난 뒤에는 다시 뛸 수 있다.
        e.jump()
        e.step(dt)
        assertFalse(e.player.isOnGround)
    }

    @Test
    fun `슬라이딩 버튼과 점프 버튼을 같이 누르면 숙이는 쪽이 이긴다`() {
        val e = engine()
        e.jump()
        e.pressSlide()
        e.run(0.3)
        assertTrue(e.player.isSliding)
        assertTrue(e.player.isOnGround)
    }

    @Test
    fun `공중에서 슬라이딩을 눌렀다 착지 전에 떼면 착지해도 숙이지 않는다`() {
        val e = engine()
        e.jump()
        e.run(0.15)
        e.pressSlide()
        e.step(dt)
        e.releaseSlide()
        e.run(0.6)
        assertTrue(e.player.isOnGround)
        assertFalse(e.player.isSliding)
    }

    @Test
    fun `공중에서 슬라이딩을 누르면 빨리 내려와 착지하자마자 슬라이딩한다`() {
        val e = engine()
        e.jump()
        e.run(0.15)
        e.pressSlide() // 착지할 때까지 누르고 있다
        var fallSeconds = 0.0
        while (!e.player.isOnGround) {
            e.step(dt)
            fallSeconds += dt
        }

        assertTrue("보통 착지(0.55초 뒤)보다 빨라야 해요: $fallSeconds", fallSeconds < 0.3)
        assertTrue(e.player.isSliding)
        assertEquals(listOf(RunnerEvent.JUMP, RunnerEvent.LAND, RunnerEvent.SLIDE), e.drainEvents())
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
    fun `공룡이 뛰면 익룡이 따라 올라왔다가 착지하면 제 높이로 돌아온다`() {
        val e = engine()
        val altitude = e.character.pterosaurAltitude
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(20.0))
        e.jump()
        var highest = 0.0
        e.run(0.35) {
            // 따라오는 속도가 점프 속도보다 빨라서 늦지 않는다.
            assertEquals(altitude + player.y, ptero.bottom, 1e-9)
            highest = max(highest, ptero.bottom)
        }
        assertTrue("꼭대기까지 따라 올라왔다: $highest", highest > altitude + 1.5)
        e.run(0.5)
        assertTrue(e.player.isOnGround)
        assertEquals(altitude, ptero.bottom, 1e-9)
        assertFalse("아직 멀리 있다", e.isOver)
    }

    @Test
    fun `익룡에게 점프하면 따라 올라와서 부딪힌다`() {
        val e = engine()
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(1.0))
        e.jump()
        e.run(1.0)
        assertTrue(e.isOver)
        assertEquals(ptero.id, e.crashedObstacleId)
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
                if (player.box.intersects(tree.box)) touchedDrawing = true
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
        // 서 있는 공룡 머리(그림 위 + 먹는 여유)보다 코인 하나만큼 위.
        val highY = engine().player.box.top + Size.COIN_PICKUP_MARGIN + Size.COIN_DIAMETER
        val running = engine()
        running.placeCoin(running.ahead(2.0), highY)
        running.run(1.0)
        assertEquals(0, running.coinsCollected)

        val jumping = engine()
        jumping.placeCoin(jumping.ahead(2.0), highY)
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

    // ─── 도트 프레임(포즈)·히트박스 ───

    @Test
    fun `땅에서는 RUN_A 와 RUN_B 를 번갈아 그리고 빨라지면 더 자주 바뀐다`() {
        val e = engine()
        val poses = ArrayList<RunnerPose>()
        e.run(1.0) { poses += player.pose }
        assertTrue(poses.all { it == RunnerPose.RUN_A || it == RunnerPose.RUN_B })
        // 시작 속도에서는 0.12초(14~15스텝)마다 바뀐다 → 1초에 8번쯤.
        val earlySwitches = poses.zipWithNext().count { (a, b) -> a != b }
        assertTrue("1초에 $earlySwitches 번", earlySwitches in 7..9)

        e.run(100.0) // 최고 속도
        val fast = ArrayList<RunnerPose>()
        e.run(1.0) { fast += player.pose }
        val fastSwitches = fast.zipWithNext().count { (a, b) -> a != b }
        // 최고 속도(2배)에서는 √2 배쯤 자주 바뀐다(약 0.085초).
        assertTrue("최고 속도에서 1초에 $fastSwitches 번", fastSwitches in 10..13)
    }

    @Test
    fun `공중에서는 JUMP, 숙이면 SLIDE 프레임이고 그 프레임 모양으로 부딪힌다`() {
        val e = engine()
        e.jump()
        e.step(dt)
        assertEquals(RunnerPose.JUMP, e.player.pose)
        assertEquals(RunnerCharacter.Fallback.box(RunnerPose.JUMP, e.distance + Size.PLAYER_X, e.player.y), e.player.box)

        val s = engine()
        s.pressSlide()
        s.step(dt)
        assertEquals(RunnerPose.SLIDE, s.player.pose)
        assertTrue("숙이면 낮아진다", s.player.box.top < engine().player.box.top)
    }

    @Test
    fun `히트박스는 지금 프레임 불투명 영역의 가운데 80퍼센트`() {
        val e = engine()
        val box = e.player.box
        val hit = e.player.hitbox
        assertEquals(box.width * 0.8, hit.width, 1e-9)
        assertEquals(box.height * 0.8, hit.height, 1e-9)
        assertEquals((box.left + box.right) / 2, (hit.left + hit.right) / 2, 1e-9)
        assertEquals((box.bottom + box.top) / 2, (hit.bottom + hit.top) / 2, 1e-9)
    }

    @Test
    fun `익룡은 플레이 공룡에 맞춘 높이로 날고 땅 장애물은 땅에 있다`() {
        val e = engine()
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(5.0))
        val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(8.0))
        assertEquals(RunnerCharacter.Fallback.pterosaurAltitude, ptero.bottom, 0.0)
        assertEquals(0.0, tree.bottom, 0.0)
    }

    @Test
    fun `보이는 땅이 넓으면 그 바깥에서 장애물이 나타난다`() {
        val e = RunnerEngine(Random(1))
        e.setViewWidth(13.0)
        while (e.obstacles.isEmpty()) e.step(dt)
        assertEquals(e.distance + 13.0 + Size.OFFSCREEN_MARGIN, e.obstacles.first().x, 1e-9)

        val narrow = RunnerEngine(Random(1))
        narrow.setViewWidth(5.0) // 최소 10m 보다 좁게 알려 와도 10m 밖에서 나온다.
        assertEquals(Size.VIEW_WIDTH, narrow.viewWidth, 0.0)
    }
}
