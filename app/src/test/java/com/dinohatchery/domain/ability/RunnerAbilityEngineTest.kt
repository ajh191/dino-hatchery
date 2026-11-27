package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig.Ability.Runner as Cfg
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
import com.dinohatchery.domain.logic.runner.ObstacleKind
import com.dinohatchery.domain.logic.runner.ObstacleKind.METEOR
import com.dinohatchery.domain.logic.runner.ObstacleKind.PTEROSAUR
import com.dinohatchery.domain.logic.runner.ObstacleKind.TREE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 명세 12-3·12-6: 러닝 능력 엔진. 능력 종류마다 최소 1개 + 쿨타임·일시정지·코인 배율 합산·충돌 순서. */
class RunnerAbilityEngineTest {

    private fun engine(vararg abilities: RunnerAbility, random: Random = Random(0)) =
        RunnerAbilityEngine(abilities.toList(), random)

    private fun ability(type: RunnerAbilityType, params: RunnerAbilityParams = RunnerAbilityParams()) = RunnerAbility(type, params)

    /** [seconds] 동안 작은 스텝으로 시간을 흘린다(게임 루프처럼). */
    private fun RunnerAbilityEngine.run(seconds: Double) {
        val dt = 1.0 / 120
        repeat((seconds / dt).toInt()) { tick(dt) }
    }

    private val fromAbove = CollisionContact(fromAbove = true)

    // ─── 능력 없음 ───

    @Test
    fun `능력이 없으면 모든 배율이 1 이고 충돌하면 게임 오버, 버튼은 무시한다`() {
        val e = engine()
        assertEquals(1.0, e.coinMultiplier(), 0.0)
        assertEquals(1.0, e.jumpHeightScale(), 0.0)
        assertEquals(1.0, e.hitboxScale(), 0.0)
        assertEquals(1.0, e.gameSpeedScale(), 0.0)
        assertEquals(1.0, e.coinPickupRadiusScale(), 0.0)
        assertEquals(1.0, e.distanceRewardScale(), 0.0)
        assertEquals(1.0, e.coinPickupBoxScale(), 0.0)
        assertEquals(0.0, e.coinMagnetRadius(), 0.0)
        assertFalse(e.canDoubleJump())
        assertFalse(e.showsObstacleWarning())
        assertFalse(e.shouldSpawnBonusItem())
        assertFalse(e.glide(0.1, wantsGlide = true))
        assertFalse(e.activate())
        assertNull(e.activeType)
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
    }

    @Test
    fun `같은 능력을 두 번 가지거나 액티브가 두 개면 만들 수 없다`() {
        assertThrows(IllegalArgumentException::class.java) { engine(ability(COIN_BONUS), ability(COIN_BONUS)) }
        assertThrows(IllegalArgumentException::class.java) { engine(ability(MAGNET), ability(DIG)) }
    }

    // ─── 패시브 ───

    @Test
    fun `COIN_BONUS 는 코인 가치를 20퍼센트 올린다`() {
        assertEquals(1.2, engine(ability(COIN_BONUS)).coinMultiplier(), 1e-9)
        assertEquals(1.5, engine(ability(COIN_BONUS, RunnerAbilityParams(percent = 50))).coinMultiplier(), 1e-9)
    }

    @Test
    fun `코인 배율이 여러 개면 곱하지 않고 더한다 - 20퍼센트와 2배는 2점2배`() {
        val e = engine(
            ability(CHARGE, RunnerAbilityParams(durationSeconds = 4.0, cooldownSeconds = 20.0, coinMultiplier = 2.0)),
            ability(COIN_BONUS, RunnerAbilityParams(percent = 20)),
        )
        assertEquals(1.2, e.coinMultiplier(), 1e-9)

        assertTrue(e.activate())
        assertEquals(2.2, e.coinMultiplier(), 1e-9) // 1.2 × 2 = 2.4 가 아니다

        e.run(4.1)
        assertEquals(1.2, e.coinMultiplier(), 1e-9)
    }

    @Test
    fun `HIGH_JUMP 는 점프 높이를 25퍼센트 올린다`() {
        assertEquals(1.25, engine(ability(HIGH_JUMP)).jumpHeightScale(), 1e-9)
        assertEquals(1.2, engine(ability(HIGH_JUMP, RunnerAbilityParams(percent = 20))).jumpHeightScale(), 1e-9)
    }

    @Test
    fun `DOUBLE_JUMP 는 공중에서 한 번 더 뛰고 착지하면 다시 채워진다`() {
        val e = engine(ability(DOUBLE_JUMP))
        assertTrue(e.canDoubleJump())
        e.onAirJump()
        assertFalse(e.canDoubleJump())
        e.onLanded()
        assertTrue(e.canDoubleJump())
    }

    @Test
    fun `GLIDE 는 누르고 있는 동안 최대 1점5초 활공하고 착지하면 다시 채워진다`() {
        val e = engine(ability(GLIDE))
        val dt = 0.1
        var glided = 0.0
        while (e.glide(dt, wantsGlide = true)) glided += dt
        assertEquals(Cfg.GLIDE_MAX_SECONDS, glided, dt + 1e-9)
        assertFalse(e.isGliding)

        e.onLanded()
        assertTrue(e.glide(dt, wantsGlide = true))
        assertTrue(e.isGliding)
        assertFalse(e.glide(dt, wantsGlide = false)) // 손을 떼면 활공하지 않는다
        assertEquals(Cfg.GLIDE_FALL_SPEED, e.glideFallSpeed, 0.0)
    }

    @Test
    fun `SMALL_BODY 는 충돌 범위를 25퍼센트 줄인다`() {
        assertEquals(0.75, engine(ability(SMALL_BODY)).hitboxScale(), 1e-9)
    }

    @Test
    fun `START_SHIELD 2개면 두 번까지 버티고 세 번째에 게임 오버`() {
        val e = engine(ability(START_SHIELD, RunnerAbilityParams(count = 2)))
        assertEquals(2, e.shields)

        assertEquals(CollisionOutcome.ShieldUsed, e.onCollision(TREE))
        assertEquals(1, e.shields)
        assertEquals(CollisionOutcome.ShieldUsed, e.onCollision(METEOR))
        assertEquals(0, e.shields)
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
        assertEquals(listOf(AbilityEvent.ShieldBroken, AbilityEvent.ShieldBroken), e.drainEvents())
    }

    @Test
    fun `START_SHIELD 기본은 1개`() {
        assertEquals(Cfg.START_SHIELD_COUNT, engine(ability(START_SHIELD)).shields)
    }

    @Test
    fun `REVIVE 는 한 번만 - 1초 무적 동안은 통과하고 그 뒤 충돌은 게임 오버`() {
        val e = engine(ability(REVIVE))
        assertEquals(1, e.revives)

        assertEquals(CollisionOutcome.Revived, e.onCollision(TREE))
        assertEquals(0, e.revives)
        assertTrue(e.isInvincible)
        assertEquals(CollisionOutcome.Ignore, e.onCollision(METEOR))

        e.run(Cfg.REVIVE_INVINCIBLE_SECONDS + 0.05)
        assertFalse(e.isInvincible)
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
        assertEquals(listOf(AbilityEvent.Revived), e.drainEvents())
    }

    @Test
    fun `REACH 는 공중 코인을 먹는 범위를 N배로`() {
        assertEquals(2.0, engine(ability(REACH)).coinPickupRadiusScale(), 0.0)
        assertEquals(3.0, engine(ability(REACH, RunnerAbilityParams(multiplier = 3.0))).coinPickupRadiusScale(), 0.0)
    }

    @Test
    fun `IGNORE_OBSTACLE 은 그 장애물만 부수고 코인 2개, 다른 장애물은 그대로 부딪힌다`() {
        val e = engine(ability(IGNORE_OBSTACLE, RunnerAbilityParams(obstacle = METEOR)))
        assertEquals(CollisionOutcome.Break(Cfg.IGNORE_OBSTACLE_COINS), e.onCollision(METEOR))
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
    }

    @Test
    fun `IGNORE_OBSTACLE 익룡 - 딜로포사우루스는 익룡에 부딪혀도 괜찮다`() {
        val e = engine(ability(IGNORE_OBSTACLE, RunnerAbilityParams(obstacle = PTEROSAUR)))
        assertEquals(CollisionOutcome.Break(2), e.onCollision(PTEROSAUR))
        assertEquals(CollisionOutcome.GameOver, e.onCollision(METEOR))
    }

    @Test
    fun `STOMP 는 위에서 밟으면 부수고 코인 5개와 함께 튕겨 오른다`() {
        val e = engine(ability(STOMP))
        assertEquals(CollisionOutcome.Break(Cfg.STOMP_COINS, bounce = true), e.onCollision(TREE, fromAbove))
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
    }

    @Test
    fun `SAND_SHIELD 는 2초 넘게 슬라이딩하면 모래 보호막 1개, 깨지면 15초 뒤에야 다시 생긴다`() {
        val e = engine(ability(SAND_SHIELD))
        e.onSlideHeld(Cfg.SAND_SHIELD_SLIDE_SECONDS)
        assertEquals(0, e.shields) // "넘게" 이므로 딱 2초는 아직
        e.onSlideHeld(Cfg.SAND_SHIELD_SLIDE_SECONDS + 0.1)
        assertEquals(1, e.shields)
        assertEquals(listOf(AbilityEvent.SandShieldGained), e.drainEvents())
        e.onSlideHeld(5.0)
        assertEquals(Cfg.SAND_SHIELD_MAX, e.shields) // 최대 1개

        assertEquals(CollisionOutcome.ShieldUsed, e.onCollision(TREE))
        assertEquals(0, e.shields)
        e.onSlideHeld(5.0)
        assertEquals(0, e.shields) // 다시 생기기까지 15초
        e.run(Cfg.SAND_SHIELD_RECHARGE_SECONDS - 1.0)
        e.onSlideHeld(5.0)
        assertEquals(0, e.shields)
        e.run(1.1)
        e.onSlideHeld(5.0)
        assertEquals(1, e.shields)
    }

    @Test
    fun `SAND_SHIELD 가 없으면 오래 슬라이딩해도 보호막이 생기지 않고, 슬라이딩은 무적이 아니다`() {
        val e = engine(ability(SLIDE_COIN))
        e.onSlideHeld(10.0)
        assertEquals(0, e.shields)
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
    }

    @Test
    fun `SLIDE_COIN 은 슬라이딩하는 동안만 코인 2배와 줍는 범위 1점5배`() {
        val e = engine(ability(SLIDE_COIN))
        assertEquals(1.0, e.coinMultiplier(), 0.0)
        assertEquals(1.0, e.coinPickupBoxScale(), 0.0)
        e.onSlideHeld(0.1)
        assertEquals(2.0, e.coinMultiplier(), 1e-9)
        assertEquals(1.5, e.coinPickupBoxScale(), 0.0)
        e.onSlideHeld(0.0)
        assertEquals(1.0, e.coinMultiplier(), 0.0)
        assertEquals(1.0, e.coinPickupBoxScale(), 0.0)
    }

    @Test
    fun `SLIDE_COIN 은 다른 코인 배율과 더한다 - 20퍼센트와 2배면 2점2배`() {
        val e = engine(ability(SLIDE_COIN), ability(COIN_BONUS, RunnerAbilityParams(percent = 20)))
        e.onSlideHeld(0.5)
        assertEquals(2.2, e.coinMultiplier(), 1e-9)
    }

    @Test
    fun `일시정지 중에는 슬라이딩 시간을 받지 않는다`() {
        val e = engine(ability(SAND_SHIELD), ability(SLIDE_COIN))
        e.pause()
        e.onSlideHeld(5.0)
        assertEquals(0, e.shields)
        assertEquals(1.0, e.coinMultiplier(), 0.0)
    }

    @Test
    fun `DISTANCE_BONUS 는 거리 보상 1점5배`() {
        assertEquals(1.5, engine(ability(DISTANCE_BONUS)).distanceRewardScale(), 0.0)
    }

    @Test
    fun `BONUS_ITEM 나뭇잎은 보호막 1개를 주고 최대 3개까지`() {
        val e = engine(ability(BONUS_ITEM, RunnerAbilityParams(item = BonusItemKind.LEAF)))
        assertEquals(BonusItemKind.LEAF, e.bonusItemKind)
        repeat(5) { e.onBonusItemCollected(BonusItemKind.LEAF) }
        assertEquals(Cfg.MAX_SHIELDS, e.shields)
        assertEquals(CollisionOutcome.ShieldUsed, e.onCollision(TREE))
    }

    @Test
    fun `BONUS_ITEM 알은 골드 20을 준다`() {
        val e = engine(ability(BONUS_ITEM, RunnerAbilityParams(item = BonusItemKind.EGG)))
        e.onBonusItemCollected(BonusItemKind.EGG)
        e.onBonusItemCollected(BonusItemKind.EGG)
        assertEquals(Cfg.BONUS_EGG_GOLD * 2, e.bonusGold)
        assertEquals(0, e.shields)
    }

    @Test
    fun `BONUS_ITEM 은 가끔 나오고, 그 능력이 없는 공룡에게는 절대 안 나온다`() {
        val withItem = engine(ability(BONUS_ITEM, RunnerAbilityParams(item = BonusItemKind.EGG)), random = Random(42))
        val spawned = (1..2_000).count { withItem.shouldSpawnBonusItem() }
        val expected = 2_000 * Cfg.BONUS_ITEM_CHANCE_PERCENT / 100
        assertTrue("$spawned", spawned in expected - 100..expected + 100)

        val without = engine(ability(COIN_BONUS), random = Random(42))
        assertNull(without.bonusItemKind)
        assertTrue((1..2_000).none { without.shouldSpawnBonusItem() })
    }

    @Test
    fun `WARNING 은 다음 장애물을 1초 전에 알려 준다`() {
        val e = engine(ability(WARNING))
        assertTrue(e.showsObstacleWarning())
        assertEquals(Cfg.WARNING_LEAD_SECONDS, e.warningLeadSeconds, 0.0)
        assertFalse(engine(ability(COIN_BONUS)).showsObstacleWarning())
    }

    @Test
    fun `패시브만 있으면 버튼을 눌러도 아무 일도 없다`() {
        val e = engine(ability(DOUBLE_JUMP))
        assertFalse(e.isReady)
        assertFalse(e.activate())
        assertTrue(e.drainActions().isEmpty())
        assertEquals(1.0, e.cooldownProgress, 0.0)
    }

    // ─── 액티브 ───

    @Test
    fun `SMASH_FRONT 는 앞 장애물 쳐 내기를 시키고 8초 쿨타임`() {
        val e = engine(ability(SMASH_FRONT))
        assertTrue(e.isReady)
        assertTrue(e.activate())
        assertEquals(listOf(AbilityAction.KnockFrontObstacle), e.drainActions())
        assertEquals(AbilityEvent.Activated(SMASH_FRONT, null), e.drainEvents().single())
        assertNull(e.runningType) // 순간 능력
    }

    @Test
    fun `쿨타임 중 activate 는 무시하고, 쿨타임이 끝나면 Ready 와 함께 다시 쓸 수 있다`() {
        val e = engine(ability(SMASH_FRONT))
        e.activate()
        e.drainEvents()
        e.drainActions()

        e.run(Cfg.SMASH_FRONT_COOLDOWN_SECONDS - 0.5)
        assertFalse(e.isReady)
        assertFalse(e.activate())
        assertTrue(e.drainActions().isEmpty())
        assertTrue(e.drainEvents().isEmpty())

        e.run(0.6)
        assertEquals(listOf(AbilityEvent.Ready), e.drainEvents())
        assertTrue(e.activate())
    }

    @Test
    fun `쿨타임 둘레는 방금 쓴 순간 0 에서 다 차면 1`() {
        val e = engine(ability(SMASH_FRONT))
        assertEquals(1.0, e.cooldownProgress, 0.0)
        e.activate()
        assertEquals(0.0, e.cooldownProgress, 1e-9)
        e.run(Cfg.SMASH_FRONT_COOLDOWN_SECONDS / 2)
        assertEquals(0.5, e.cooldownProgress, 0.01)
        e.run(Cfg.SMASH_FRONT_COOLDOWN_SECONDS)
        assertEquals(1.0, e.cooldownProgress, 0.0)
    }

    @Test
    fun `CHARGE 는 3초 동안 부딪힌 장애물을 부수고 코인 3개, 끝나면 다시 부딪힌다`() {
        val e = engine(ability(CHARGE, RunnerAbilityParams(durationSeconds = 3.0, cooldownSeconds = 15.0)))
        assertTrue(e.activate())
        assertEquals(CHARGE, e.runningType)
        assertEquals(CollisionOutcome.Break(Cfg.CHARGE_COINS), e.onCollision(TREE))
        assertEquals(CollisionOutcome.Break(Cfg.CHARGE_COINS), e.onCollision(PTEROSAUR))
        assertEquals(1.0, e.runningProgress, 0.01)

        e.run(3.05)
        assertNull(e.runningType)
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
        assertFalse(e.isReady) // 쿨타임 15초는 아직
        assertTrue(e.drainEvents().any { it is AbilityEvent.Ended && it.type == CHARGE })
    }

    @Test
    fun `MAGNET 은 5초 동안만 코인을 끌어당긴다`() {
        val e = engine(ability(MAGNET))
        assertEquals(0.0, e.coinMagnetRadius(), 0.0)
        e.activate()
        assertEquals(Cfg.MAGNET_RADIUS, e.coinMagnetRadius(), 0.0)
        e.run(Cfg.MAGNET_DURATION_SECONDS + 0.05)
        assertEquals(0.0, e.coinMagnetRadius(), 0.0)
    }

    @Test
    fun `SLOW_TIME 은 정해진 시간 동안 게임 속도를 N퍼센트로`() {
        val e = engine(ability(SLOW_TIME, RunnerAbilityParams(durationSeconds = 4.0, speedPercent = 60, cooldownSeconds = 18.0)))
        e.activate()
        assertEquals(0.6, e.gameSpeedScale(), 1e-9)
        e.run(3.9)
        assertEquals(0.6, e.gameSpeedScale(), 1e-9)
        e.run(0.2)
        assertEquals(1.0, e.gameSpeedScale(), 0.0)
    }

    @Test
    fun `DIG 는 3초 동안 모든 장애물을 통과하고 끝날 때 보물 코인 10개`() {
        val e = engine(ability(DIG))
        e.activate()
        assertEquals(AbilityFx.DIRT, (e.drainEvents().single() as AbilityEvent.Activated).fx)
        ObstacleKind.entries.forEach { assertEquals(CollisionOutcome.Ignore, e.onCollision(it)) }
        assertTrue(e.drainActions().isEmpty())

        e.run(Cfg.DIG_DURATION_SECONDS + 0.05)
        assertEquals(listOf(AbilityAction.AddCoins(Cfg.DIG_TREASURE_COINS)), e.drainActions())
        assertEquals(AbilityEvent.Ended(DIG, AbilityFx.DIRT), e.drainEvents().single())
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
    }

    @Test
    fun `CLEAR_SCREEN 은 화면 정리를 시킨다 - 전부 또는 땅 장애물만`() {
        val all = engine(ability(CLEAR_SCREEN, RunnerAbilityParams(target = ClearTarget.ALL, cooldownSeconds = 25.0)))
        all.activate()
        assertEquals(listOf(AbilityAction.ClearObstacles(groundOnly = false)), all.drainActions())
        assertEquals(AbilityFx.ROAR, (all.drainEvents().single() as AbilityEvent.Activated).fx)

        val ground = engine(ability(CLEAR_SCREEN, RunnerAbilityParams(target = ClearTarget.GROUND, cooldownSeconds = 20.0)))
        ground.activate()
        assertEquals(listOf(AbilityAction.ClearObstacles(groundOnly = true)), ground.drainActions())
    }

    @Test
    fun `TIMED_SHIELD 는 5초 동안 몇 번이든 막고 그 뒤에는 게임 오버`() {
        val e = engine(ability(TIMED_SHIELD))
        e.activate()
        repeat(3) { assertEquals(CollisionOutcome.ShieldUsed, e.onCollision(TREE)) }
        assertTrue(e.drainEvents().none { it == AbilityEvent.ShieldBroken }) // 개수 보호막이 아니라 깨지지 않는다
        e.run(Cfg.TIMED_SHIELD_DURATION_SECONDS + 0.05)
        assertEquals(CollisionOutcome.GameOver, e.onCollision(TREE))
    }

    @Test
    fun `켜져 있는 동안 버튼을 다시 눌러도 무시한다`() {
        val e = engine(ability(MAGNET))
        assertTrue(e.activate())
        assertFalse(e.activate())
    }

    // ─── 일시정지 ───

    @Test
    fun `일시정지 중에는 쿨타임과 지속시간이 흐르지 않고 버튼도 무시한다`() {
        val e = engine(ability(CHARGE, RunnerAbilityParams(durationSeconds = 3.0, cooldownSeconds = 15.0)))
        e.activate()
        e.run(1.0)
        val cooldown = e.cooldownProgress
        val running = e.runningProgress

        e.pause()
        assertTrue(e.isPaused)
        e.run(30.0)
        assertEquals(cooldown, e.cooldownProgress, 0.0)
        assertEquals(running, e.runningProgress, 0.0)
        assertEquals(CHARGE, e.runningType)

        e.resume()
        e.run(2.1)
        assertNull(e.runningType)
    }

    @Test
    fun `일시정지 중에는 무적 시간도 그대로이고 활공도 하지 않는다`() {
        val e = engine(ability(REVIVE), ability(GLIDE))
        e.onCollision(TREE)
        e.pause()
        e.run(5.0)
        assertTrue(e.isInvincible)
        assertFalse(e.glide(0.1, wantsGlide = true))
    }

    // ─── 충돌 순서 ───

    @Test
    fun `보호막과 부활은 다른 방법이 없을 때만 쓴다`() {
        // 쿵쿵 방패(아르헨티노): 시간 보호막이 켜져 있으면 부활을 아낀다.
        val argentino = engine(ability(TIMED_SHIELD), ability(REVIVE))
        argentino.activate()
        assertEquals(CollisionOutcome.ShieldUsed, argentino.onCollision(TREE))
        assertEquals(1, argentino.revives)

        // 모래 보호막은 다시 생기는 보호막이라 보통 보호막보다 먼저 쓴다.
        val sand = engine(ability(START_SHIELD), ability(SAND_SHIELD))
        sand.onSlideHeld(Cfg.SAND_SHIELD_SLIDE_SECONDS + 0.5)
        assertEquals(2, sand.shields)
        assertEquals(CollisionOutcome.ShieldUsed, sand.onCollision(PTEROSAUR))
        sand.onSlideHeld(Cfg.SAND_SHIELD_SLIDE_SECONDS + 0.5)
        assertEquals(1, sand.shields) // 모래 보호막이 깨져 아직 다시 생기지 않았다

        // 보호막이 있어도 부술 수 있는 장애물이면 보호막을 쓰지 않는다.
        val both = engine(ability(START_SHIELD), ability(IGNORE_OBSTACLE, RunnerAbilityParams(obstacle = METEOR)))
        assertEquals(CollisionOutcome.Break(2), both.onCollision(METEOR))
        assertEquals(1, both.shields)
    }

    @Test
    fun `부활과 보호막이 같이 있으면 보호막부터 쓴다`() {
        val e = engine(ability(START_SHIELD), ability(REVIVE))
        assertEquals(CollisionOutcome.ShieldUsed, e.onCollision(TREE))
        assertEquals(CollisionOutcome.Revived, e.onCollision(TREE))
    }

    @Test
    fun `forAbilities 는 능력 정보가 없으면 능력 없는 엔진을 만든다`() {
        assertTrue(RunnerAbilityEngine.forAbilities(null).abilities.isEmpty())
    }
}
