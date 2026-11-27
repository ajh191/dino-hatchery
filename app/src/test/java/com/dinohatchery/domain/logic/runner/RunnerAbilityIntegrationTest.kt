package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Ability.Runner as Cfg
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.config.GameConfig.Runner.Size
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.ClearTarget
import com.dinohatchery.domain.ability.RunnerAbility
import com.dinohatchery.domain.ability.RunnerAbilityEngine
import com.dinohatchery.domain.ability.RunnerAbilityParams
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.ability.RunnerAbilityType.BONUS_ITEM
import com.dinohatchery.domain.ability.RunnerAbilityType.CHARGE
import com.dinohatchery.domain.ability.RunnerAbilityType.CLEAR_SCREEN
import com.dinohatchery.domain.ability.RunnerAbilityType.COIN_BONUS
import com.dinohatchery.domain.ability.RunnerAbilityType.DIG
import com.dinohatchery.domain.ability.RunnerAbilityType.DISTANCE_BONUS
import com.dinohatchery.domain.ability.RunnerAbilityType.DOUBLE_JUMP
import com.dinohatchery.domain.ability.RunnerAbilityType.GLIDE
import com.dinohatchery.domain.ability.RunnerAbilityType.HIGH_JUMP
import com.dinohatchery.domain.ability.RunnerAbilityType.IGNORE_OBSTACLE
import com.dinohatchery.domain.ability.RunnerAbilityType.MAGNET
import com.dinohatchery.domain.ability.RunnerAbilityType.REACH
import com.dinohatchery.domain.ability.RunnerAbilityType.REVIVE
import com.dinohatchery.domain.ability.RunnerAbilityType.SAND_SHIELD
import com.dinohatchery.domain.ability.RunnerAbilityType.SLIDE_COIN
import com.dinohatchery.domain.ability.RunnerAbilityType.SLOW_TIME
import com.dinohatchery.domain.ability.RunnerAbilityType.SMALL_BODY
import com.dinohatchery.domain.ability.RunnerAbilityType.SMASH_FRONT
import com.dinohatchery.domain.ability.RunnerAbilityType.START_SHIELD
import com.dinohatchery.domain.ability.RunnerAbilityType.STOMP
import com.dinohatchery.domain.ability.RunnerAbilityType.TIMED_SHIELD
import com.dinohatchery.domain.ability.RunnerAbilityType.WARNING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 러닝 게임 루프(RunnerEngine)가 능력 엔진의 답대로 월드를 바꾸는지 (명세 12-6).
 * 게임 루프에는 능력별 if 문이 없으므로, 능력 종류마다 "월드에서 실제로 그렇게 되는지" 를 여기서 확인한다.
 */
class RunnerAbilityIntegrationTest {

    private val dt = Physics.STEP_SECONDS

    private fun engine(vararg abilities: RunnerAbility, autoSpawn: Boolean = false, seed: Int = 1) =
        RunnerEngine(Random(seed), autoSpawn = autoSpawn, abilityEngine = RunnerAbilityEngine(abilities.toList(), Random(seed)))

    private fun ability(type: RunnerAbilityType, params: RunnerAbilityParams = RunnerAbilityParams()) = RunnerAbility(type, params)

    private fun RunnerEngine.run(seconds: Double, beforeStep: RunnerEngine.() -> Unit = {}) {
        repeat((seconds / dt).roundToInt()) {
            if (isOver) return
            beforeStep()
            step(dt)
        }
    }

    private fun RunnerEngine.ahead(meters: Double) = player.box.right + meters

    // ─── 보호막·부활 ───

    @Test
    fun `보호막이 있으면 나무에 부딪혀도 나무만 날아가고 계속 달린다`() {
        val e = engine(ability(START_SHIELD))
        val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.run(2.0)

        assertFalse(e.isOver)
        assertEquals(ObstacleState.KNOCKED, tree.state)
        assertEquals(0, e.abilities.shields)
        val events = e.drainEvents()
        assertTrue(RunnerEvent.SHIELD_BREAK in events)
        assertTrue(e.effects.isNotEmpty() || events.contains(RunnerEvent.SMASH))

        e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.run(2.0)
        assertTrue(e.isOver)
    }

    @Test
    fun `부서져 날아간 장애물은 위로 날아가 사라진다`() {
        val e = engine(ability(START_SHIELD))
        val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(1.0))
        e.run(0.5)
        assertEquals(ObstacleState.KNOCKED, tree.state)
        e.run(2.0)
        assertTrue(tree !in e.obstacles)
    }

    @Test
    fun `부활하면 그 장애물은 통과하고 다음 충돌은 게임 오버`() {
        val e = engine(ability(REVIVE))
        val first = e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.run(2.0)
        assertFalse(e.isOver)
        assertEquals(ObstacleState.PASSED, first.state)
        assertTrue(RunnerEvent.REVIVE in e.drainEvents())
        assertEquals(0, e.abilities.revives)

        e.placeObstacle(ObstacleKind.METEOR, e.ahead(3.0))
        e.run(3.0)
        assertTrue(e.isOver)
    }

    @Test
    fun `시간 보호막이 켜진 동안 연달아 부딪혀도 버틴다`() {
        val e = engine(ability(TIMED_SHIELD))
        e.activateAbility()
        e.placeObstacle(ObstacleKind.TREE, e.ahead(1.5))
        e.placeObstacle(ObstacleKind.METEOR, e.ahead(5.0))
        e.placeObstacle(ObstacleKind.TREE, e.ahead(9.0))
        e.run(Cfg.TIMED_SHIELD_DURATION_SECONDS - 0.5)
        assertFalse(e.isOver)
        assertTrue(e.obstacles.none { it.state == ObstacleState.ACTIVE && it.x > e.distance })
    }

    // ─── 장애물 무시·밟기·슬라이딩 ───

    @Test
    fun `운석 무시 - 트리케라톱스는 운석을 부수고 코인 2개, 나무에는 부딪힌다`() {
        val e = engine(ability(IGNORE_OBSTACLE, RunnerAbilityParams(obstacle = ObstacleKind.METEOR)))
        val meteor = e.placeObstacle(ObstacleKind.METEOR, e.ahead(2.0))
        e.run(1.5)
        assertEquals(ObstacleState.KNOCKED, meteor.state)
        assertEquals(Cfg.IGNORE_OBSTACLE_COINS, e.coinsCollected)

        e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.run(2.0)
        assertTrue(e.isOver)
    }

    @Test
    fun `익룡 무시 - 서 있어도 익룡을 부순다`() {
        val e = engine(ability(IGNORE_OBSTACLE, RunnerAbilityParams(obstacle = ObstacleKind.PTEROSAUR)))
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(2.0))
        e.run(2.0)
        assertFalse(e.isOver)
        assertEquals(ObstacleState.KNOCKED, ptero.state)
    }

    @Test
    fun `밟기 - 떨어지면서 나무 위에 내려앉으면 부수고 코인 5개, 튕겨 오른다`() {
        val e = engine(ability(STOMP))
        e.jump()
        // 꼭대기를 지나 떨어지기 시작할 때 공룡 바로 밑에 나무를 놓는다.
        var prevY = 0.0
        e.run(1.0) {
            if (player.y < prevY && obstacles.isEmpty() && player.y < STOMP_DROP_Y) placeObstacle(ObstacleKind.TREE, player.box.left + STOMP_TREE_OFFSET)
            prevY = player.y
        }
        assertFalse(e.isOver)
        assertEquals(Cfg.STOMP_COINS, e.coinsCollected)
        assertEquals(ObstacleState.KNOCKED, e.obstacles.firstOrNull()?.state ?: ObstacleState.KNOCKED)
        val events = e.drainEvents()
        assertTrue("밟기 소리", RunnerEvent.STOMP in events)
        assertFalse("밟아 부순 것은 SMASH 가 아니라 STOMP", RunnerEvent.SMASH in events)
    }

    @Test
    fun `2단 점프는 공중 점프 이벤트로 알린다`() {
        val e = engine(ability(DOUBLE_JUMP))
        e.jump()
        e.run(0.3)
        e.jump()
        e.run(0.05)
        assertEquals(listOf(RunnerEvent.JUMP, RunnerEvent.DOUBLE_JUMP), e.drainEvents())
    }

    @Test
    fun `활공을 시작하는 순간에만 활공 이벤트`() {
        val e = engine(ability(GLIDE))
        e.jump()
        e.run(3.0)
        assertEquals(1, e.drainEvents().count { it == RunnerEvent.GLIDE })
    }

    @Test
    fun `밟기 능력이 있어도 옆에서 부딪히면 게임 오버`() {
        val e = engine(ability(STOMP))
        e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.run(2.0)
        assertTrue(e.isOver)
    }

    @Test
    fun `밟고 튕겨 오르면 위로 올라간다`() {
        val e = engine(ability(STOMP))
        e.jump()
        var prevY = 0.0
        var bounced = false
        e.run(1.2) {
            if (player.y < prevY && obstacles.isEmpty() && player.y < STOMP_DROP_Y) placeObstacle(ObstacleKind.TREE, player.box.left + STOMP_TREE_OFFSET)
            if (player.y > prevY && obstacles.isNotEmpty()) bounced = true
            prevY = player.y
        }
        assertTrue(bounced)
    }

    @Test
    fun `모래 보호막 - 2초 넘게 숙이고 있으면 보호막이 생기고 나무에 부딪혀도 계속 달린다`() {
        val e = engine(ability(SAND_SHIELD))
        e.pressSlide()
        e.run(1.9)
        assertEquals(0, e.abilities.shields)
        e.run(0.2)
        assertEquals(1, e.abilities.shields)
        assertTrue(RunnerEvent.SHIELD_ON in e.drainEvents())

        e.placeObstacle(ObstacleKind.TREE, e.ahead(1.5))
        e.run(1.5)
        assertFalse(e.isOver)
        assertEquals(0, e.abilities.shields)

        // 짧게 끊어 숙이면 생기지 않는다(계속 숙인 시간만 센다).
        val short = engine(ability(SAND_SHIELD))
        repeat(3) {
            short.pressSlide()
            short.run(1.5)
            short.releaseSlide()
            short.run(0.2)
        }
        assertEquals(0, short.abilities.shields)
    }

    @Test
    fun `물고기 잡기 미끄럼 - 숙이는 동안 코인 2배, 숙이지 않으면 그대로`() {
        val e = engine(ability(SLIDE_COIN))
        e.pressSlide()
        e.step(dt)
        assertTrue(e.player.isSliding)
        val midY = (e.player.box.bottom + e.player.box.top) / 2
        repeat(5) { e.placeCoin(e.ahead(0.5 + it * Size.COIN_SPACING), midY) }
        e.run(1.0)
        assertEquals(10, e.coinsCollected)

        val standing = engine(ability(SLIDE_COIN))
        val standY = (standing.player.box.bottom + standing.player.box.top) / 2
        repeat(5) { standing.placeCoin(standing.ahead(0.5 + it * Size.COIN_SPACING), standY) }
        standing.run(1.0)
        assertEquals(5, standing.coinsCollected)
    }

    // ─── 액티브 ───

    @Test
    fun `꼬리 가시 - 버튼을 누르면 바로 앞 장애물이 날아간다`() {
        val e = engine(ability(SMASH_FRONT))
        val near = e.placeObstacle(ObstacleKind.TREE, e.ahead(3.0))
        val far = e.placeObstacle(ObstacleKind.METEOR, e.ahead(7.0))
        e.activateAbility()
        e.step(dt)
        assertEquals(ObstacleState.KNOCKED, near.state)
        assertEquals(ObstacleState.ACTIVE, far.state)
        assertTrue(RunnerEvent.ABILITY_USE in e.drainEvents())

        // 쿨타임 중에는 다시 눌러도 아무 일도 없다.
        e.activateAbility()
        e.step(dt)
        assertEquals(ObstacleState.ACTIVE, far.state)
    }

    @Test
    fun `꼬리 가시 - 앞에 장애물이 없을 때 누르면 기다렸다가 다음 장애물이 나타나는 순간 쳐 낸다`() {
        val e = engine(ability(SMASH_FRONT))
        e.activateAbility()
        e.run(1.0)
        assertFalse(e.abilities.isReady) // 쿨타임은 시작됐다

        // 화면 오른쪽 밖에서 막 나타나는 장애물도 바로 쳐 낸다.
        val next = e.placeObstacle(ObstacleKind.TREE, e.distance + e.viewWidth + Size.OFFSCREEN_MARGIN)
        e.step(dt)
        assertEquals(ObstacleState.KNOCKED, next.state)

        // 한 번만: 그다음 장애물은 그대로다.
        val after = e.placeObstacle(ObstacleKind.METEOR, e.ahead(4.0))
        e.run(0.2)
        assertEquals(ObstacleState.ACTIVE, after.state)
    }

    @Test
    fun `능력 버튼은 점프가 아니다`() {
        val e = engine(ability(SMASH_FRONT))
        e.activateAbility()
        e.run(0.2)
        assertTrue(e.player.isOnGround)
        assertFalse(RunnerEvent.JUMP in e.drainEvents())
    }

    @Test
    fun `돌진 - 켜져 있는 동안 부딪힌 장애물을 부수고 하나당 코인 3개`() {
        val e = engine(ability(CHARGE, RunnerAbilityParams(durationSeconds = 3.0, cooldownSeconds = 15.0)))
        e.activateAbility()
        e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(6.0))
        e.run(2.5)
        assertFalse(e.isOver)
        assertEquals(Cfg.CHARGE_COINS * 2, e.coinsCollected)
    }

    @Test
    fun `물보라 질주 - 돌진 중 코인 2배와 코인 보너스는 더해서 계산한다`() {
        val e = engine(
            ability(CHARGE, RunnerAbilityParams(durationSeconds = 4.0, cooldownSeconds = 20.0, coinMultiplier = 2.0)),
            ability(COIN_BONUS, RunnerAbilityParams(percent = 20)),
        )
        e.activateAbility()
        e.step(dt)
        repeat(5) { e.placeCoin(e.ahead(0.5 + it * Size.COIN_SPACING), Size.COIN_ROW_Y) }
        e.run(1.0)
        assertEquals(11, e.coinsCollected) // 5 × 2.2 = 11
    }

    @Test
    fun `코인 보너스 20퍼센트 - 코인 5개를 먹으면 6개`() {
        val e = engine(ability(COIN_BONUS))
        repeat(5) { e.placeCoin(e.ahead(1.0 + it * Size.COIN_SPACING), Size.COIN_ROW_Y) }
        e.run(2.0)
        assertEquals(6, e.coinsCollected)
    }

    @Test
    fun `자석 - 닿지 않는 높은 코인도 끌려와 먹힌다`() {
        val high = 3.2
        val without = engine()
        without.placeCoin(without.ahead(3.0), high)
        without.run(1.5)
        assertEquals(0, without.coinsCollected)

        val e = engine(ability(MAGNET))
        e.placeCoin(e.ahead(3.0), high)
        e.activateAbility()
        e.run(1.5)
        assertEquals(1, e.coinsCollected)
    }

    @Test
    fun `느리게 - 켜져 있는 동안 땅이 절반 속도로 지나간다`() {
        val normal = engine()
        normal.run(2.0)
        val slow = engine(ability(RunnerAbilityType.SLOW_TIME, RunnerAbilityParams(durationSeconds = 5.0, speedPercent = 50, cooldownSeconds = 20.0)))
        slow.activateAbility()
        slow.run(2.0)
        assertEquals(normal.distance / 2, slow.distance, 0.1)
    }

    @Test
    fun `느리게 - 슬로 모션이라 점프도 함께 느려지고, 점프 한 번에 넘는 땅 길이는 그대로다`() {
        fun RunnerEngine.jumpGround(): Pair<Double, Double> {
            jump()
            step(dt)
            val start = distance
            var air = dt
            while (!player.isOnGround) {
                step(dt)
                air += dt
            }
            return (distance - start) to air
        }
        val (normalGround, normalAir) = engine().jumpGround()
        val slow = engine(ability(RunnerAbilityType.SLOW_TIME, RunnerAbilityParams(durationSeconds = 5.0, speedPercent = 50, cooldownSeconds = 20.0)))
        slow.activateAbility()
        slow.step(dt)
        val (slowGround, slowAir) = slow.jumpGround()
        assertEquals(normalAir * 2, slowAir, 0.03) // 실제 시간으로 두 배 오래 떠 있다
        assertEquals(normalGround, slowGround, 0.1) // 넘는 땅은 같다 → 긴 공룡도 나무를 넘는다
    }

    @Test
    fun `느리게 - 능력 시간은 실제 초로 센다`() {
        val slow = engine(ability(RunnerAbilityType.SLOW_TIME, RunnerAbilityParams(durationSeconds = 5.0, speedPercent = 50, cooldownSeconds = 20.0)))
        slow.activateAbility()
        slow.run(5.1)
        assertNull(slow.abilities.runningType)
    }

    @Test
    fun `땅굴 - 3초 동안 장애물을 통과하고 끝나면 보물 코인 10개`() {
        val e = engine(ability(DIG))
        e.activateAbility()
        val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(8.0))
        e.run(Cfg.DIG_DURATION_SECONDS + 0.1)
        assertFalse(e.isOver)
        assertEquals(ObstacleState.PASSED, tree.state)
        assertEquals(ObstacleState.PASSED, ptero.state)
        assertEquals(Cfg.DIG_TREASURE_COINS, e.coinsCollected)
    }

    @Test
    fun `왕의 포효 - 화면 안 장애물이 모두 날아가고 그 자리에 코인이 생긴다`() {
        val e = engine(ability(CLEAR_SCREEN, RunnerAbilityParams(target = ClearTarget.ALL, cooldownSeconds = 25.0)))
        e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(4.0))
        val offscreen = e.placeObstacle(ObstacleKind.METEOR, e.distance + e.viewWidth + Size.OFFSCREEN_MARGIN + 2.0)
        e.activateAbility()
        e.step(dt)
        assertEquals(2, e.obstacles.count { it.state == ObstacleState.KNOCKED })
        assertEquals(ObstacleState.ACTIVE, offscreen.state) // 화면 밖은 그대로
        assertEquals(2, e.coins.size)
        assertTrue(e.effects.any { it.kind == com.dinohatchery.domain.ability.AbilityFx.ROAR })
    }

    @Test
    fun `거인의 발구름 - 땅 장애물만 날아가고 익룡은 남는다`() {
        val e = engine(ability(CLEAR_SCREEN, RunnerAbilityParams(target = ClearTarget.GROUND, cooldownSeconds = 20.0)))
        val tree = e.placeObstacle(ObstacleKind.TREE, e.ahead(2.0))
        val ptero = e.placeObstacle(ObstacleKind.PTEROSAUR, e.ahead(4.0))
        e.activateAbility()
        e.step(dt)
        assertEquals(ObstacleState.KNOCKED, tree.state)
        assertEquals(ObstacleState.ACTIVE, ptero.state)
    }

    // ─── 점프·몸 ───

    private fun RunnerEngine.apexAfterJump(holdSeconds: Double = 0.0, secondJumpAt: Double? = null): Pair<Double, Double> {
        jump()
        var apex = 0.0
        var t = 0.0
        var secondDone = false
        step(dt)
        while (!player.isOnGround && t < 5.0) {
            if (t >= holdSeconds) releaseJump()
            if (secondJumpAt != null && !secondDone && t >= secondJumpAt) {
                jump()
                secondDone = true
            }
            step(dt)
            t += dt
            apex = max(apex, player.y)
        }
        return apex to t
    }

    @Test
    fun `높이 뛰기 - 점프 높이가 25퍼센트 높다`() {
        val (normal, _) = engine().apexAfterJump()
        val (high, _) = engine(ability(HIGH_JUMP)).apexAfterJump()
        assertEquals(normal * 1.25, high, 0.03)
    }

    @Test
    fun `2단 점프 - 공중에서 한 번 더 뛰어 더 오래 더 높이 난다`() {
        val (single, singleAir) = engine().apexAfterJump(secondJumpAt = 0.3)
        val (double, doubleAir) = engine(ability(DOUBLE_JUMP)).apexAfterJump(secondJumpAt = 0.3)
        assertTrue(double > single + 0.5)
        assertTrue(doubleAir > singleAir + 0.3)
    }

    @Test
    fun `활공 - 점프 버튼을 누르고 있으면 천천히 내려오고 떼면 보통으로 떨어진다`() {
        val (_, normalAir) = engine(ability(GLIDE)).apexAfterJump(holdSeconds = 0.0)
        val (_, glideAir) = engine(ability(GLIDE)).apexAfterJump(holdSeconds = 5.0)
        val (_, noAbilityAir) = engine().apexAfterJump(holdSeconds = 5.0)
        assertEquals(noAbilityAir, normalAir, 0.02)
        assertTrue("$glideAir", glideAir > normalAir + 0.8)
    }

    @Test
    fun `꼬마 몸집 - 히트박스가 25퍼센트 작다`() {
        val normal = engine().player.hitbox
        val small = engine(ability(SMALL_BODY)).player.hitbox
        assertEquals(normal.width * 0.75, small.width, 1e-9)
        assertEquals(normal.height * 0.75, small.height, 1e-9)
        assertEquals((normal.left + normal.right) / 2, (small.left + small.right) / 2, 1e-9)
    }

    @Test
    fun `긴 목 - 높이 떠 있는 코인을 서서도 먹는다`() {
        val high = 3.0
        val normal = engine()
        normal.placeCoin(normal.ahead(2.0), high)
        normal.run(1.0)
        assertEquals(0, normal.coinsCollected)

        val reach = engine(ability(REACH, RunnerAbilityParams(multiplier = 2.0)))
        reach.placeCoin(reach.ahead(2.0), high)
        reach.run(1.0)
        assertEquals(1, reach.coinsCollected)
    }

    @Test
    fun `최고 달리기 선수 - 정산용 거리 보상 배율은 1점5`() {
        assertEquals(1.5, engine(ability(DISTANCE_BONUS)).distanceRewardScale, 0.0)
        assertEquals(1.0, engine().distanceRewardScale, 0.0)
    }

    // ─── 특별 아이템·경고 ───

    @Test
    fun `나뭇잎을 먹으면 보호막이 하나 생긴다`() {
        val e = engine(ability(BONUS_ITEM, RunnerAbilityParams(item = BonusItemKind.LEAF)))
        e.placeBonusItem(BonusItemKind.LEAF, e.ahead(1.0), Size.BONUS_ITEM_Y)
        e.run(1.0)
        assertEquals(1, e.abilities.shields)
        val events = e.drainEvents()
        assertTrue(RunnerEvent.BONUS_ITEM in events)
        assertTrue("보호막이 생기는 소리", RunnerEvent.SHIELD_ON in events)
    }

    @Test
    fun `알을 먹으면 정산 때 골드 20`() {
        val e = engine(ability(BONUS_ITEM, RunnerAbilityParams(item = BonusItemKind.EGG)))
        e.placeBonusItem(BonusItemKind.EGG, e.ahead(1.0), Size.BONUS_ITEM_Y)
        e.run(1.0)
        assertEquals(Cfg.BONUS_EGG_GOLD, e.bonusGold)
    }

    @Test
    fun `특별 아이템은 그 능력을 가진 공룡을 골랐을 때만 나온다`() {
        val leaf = engine(ability(BONUS_ITEM, RunnerAbilityParams(item = BonusItemKind.LEAF)), autoSpawn = true, seed = 3)
        var leafSeen = 0
        leaf.run(90.0) {
            autoPilot()
            leafSeen = max(leafSeen, bonusItems.size)
        }
        assertTrue(leafSeen > 0)

        val others = listOf(
            engine(autoSpawn = true, seed = 3),
            engine(ability(COIN_BONUS), autoSpawn = true, seed = 3),
            engine(ability(SMASH_FRONT), autoSpawn = true, seed = 3),
        )
        for (e in others) {
            var seen = 0
            e.run(90.0) {
                autoPilot()
                seen += bonusItems.size
            }
            assertEquals(0, seen)
        }
    }

    @Test
    fun `경고 - 장애물이 나오기 전에 그 종류를 알려 주고, 능력이 없으면 알려 주지 않는다`() {
        val e = engine(ability(WARNING), autoSpawn = true)
        var warned: ObstacleKind? = null
        e.run(3.0) { if (upcomingObstacle != null && obstacles.isEmpty()) warned = upcomingObstacle }
        assertTrue(warned != null)
        assertEquals(warned, e.obstacles.first().kind)

        val plain = engine(autoSpawn = true)
        var any = false
        plain.run(10.0) {
            autoPilot()
            if (upcomingObstacle != null) any = true
        }
        assertFalse(any)
    }

    @Test
    fun `능력이 없으면 예전처럼 한 번 부딪히면 끝난다`() {
        val e = engine()
        e.placeObstacle(ObstacleKind.METEOR, e.ahead(2.0))
        e.run(2.0)
        assertTrue(e.isOver)
        assertNull(e.upcomingObstacle)
        assertEquals(0, e.abilities.shields)
    }
}

/** 밟기 시험: 떨어지기 시작해 이 높이(m)보다 낮아지면 공룡 앞쪽 발밑에 나무를 놓는다(착지할 때 딱 밑에 오도록). */
private const val STOMP_DROP_Y = 1.2
private const val STOMP_TREE_OFFSET = 0.6
