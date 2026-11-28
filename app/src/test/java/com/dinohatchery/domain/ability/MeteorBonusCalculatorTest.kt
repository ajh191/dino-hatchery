package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.config.GameConfig.Ability.Meteor as Cfg
import com.dinohatchery.domain.ability.MeteorBonusType.BITE
import com.dinohatchery.domain.ability.MeteorBonusType.HELPER
import com.dinohatchery.domain.ability.MeteorBonusType.POWER
import com.dinohatchery.domain.ability.MeteorBonusType.REWARD
import com.dinohatchery.domain.ability.MeteorBonusType.TIME
import com.dinohatchery.domain.logic.meteor.MeteorGame
import com.dinohatchery.domain.logic.meteor.MeteorPhase
import com.dinohatchery.domain.logic.meteor.MeteorRewardCalculator
import com.dinohatchery.domain.logic.meteor.MeteorTapResult
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 명세 12-4: 운석 부수기 보너스. 종류마다 + 전설 강화 + 실패 보상은 그대로. */
class MeteorBonusCalculatorTest {

    private fun calc(type: MeteorBonusType, legendary: Boolean = false) = MeteorBonusCalculator(MeteorBonus(type, legendary))

    private fun MeteorBonusCalculator.taps(n: Int) = List(n) { damageForTap() }

    @Test
    fun `보너스가 없으면 탭 1번 피해 1, 15초, 자동 탭 없음, 보상 그대로`() {
        val c = MeteorBonusCalculator(null)
        assertEquals(List(10) { 1 }, c.taps(10))
        assertEquals(GameConfig.Meteor.TIME_LIMIT_MILLIS, c.timeLimitMillis)
        assertNull(c.helperIntervalMillis)
        assertEquals(200L, c.successGold(200))
    }

    @Test
    fun `POWER 는 5번째 탭마다 추가 피해 10, 전설은 20`() {
        assertEquals(listOf(1, 1, 1, 1, 11, 1, 1, 1, 1, 11), calc(POWER).taps(10))
        assertEquals(listOf(1, 1, 1, 1, 21), calc(POWER, legendary = true).taps(5))
    }

    @Test
    fun `BITE 는 1점5배 - 소수점을 쌓았다가 정수가 될 때 적용해 1 2 1 2`() {
        val c = calc(BITE)
        val damage = c.taps(10)
        assertEquals(listOf(1, 2, 1, 2, 1, 2, 1, 2, 1, 2), damage)
        assertEquals(15, damage.sum()) // 10 × 1.5
    }

    @Test
    fun `BITE 전설은 2배`() {
        assertEquals(List(6) { 2 }, calc(BITE, legendary = true).taps(6))
    }

    @Test
    fun `TIME 은 제한 시간 3초 더, 전설은 5초 더`() {
        assertEquals(18_000L, calc(TIME).timeLimitMillis)
        assertEquals(20_000L, calc(TIME, legendary = true).timeLimitMillis)
        assertEquals(Cfg.TIME_EXTRA_MILLIS, calc(TIME).extraTimeMillis)
    }

    @Test
    fun `REWARD 는 성공 골드 50퍼센트 더, 전설은 100퍼센트 더`() {
        assertEquals(300L, calc(REWARD).successGold(200))
        assertEquals(400L, calc(REWARD, legendary = true).successGold(200))
    }

    @Test
    fun `HELPER 는 1초마다 자동 탭`() {
        assertEquals(Cfg.HELPER_TAP_INTERVAL_MILLIS, calc(HELPER).helperIntervalMillis)
        assertNull(calc(POWER).helperIntervalMillis)
    }

    @Test
    fun `다른 보너스 값은 0 이다 - 공룡 하나에 보너스 하나`() {
        val c = calc(TIME)
        assertEquals(0, c.powerExtraDamage)
        assertEquals(100, c.damagePercent)
        assertEquals(0, c.rewardBonusPercent)
        assertNull(c.helperIntervalMillis)
    }

    // ─── 운석 게임에서 ───

    @Test
    fun `운석 게임 - POWER 면 탭 수가 줄어든다`() {
        // 120 단단함: 5탭마다 15 → 40탭이면 부서진다(보통 120탭).
        val game = MeteorGame(bonus = calc(POWER))
        var now = 0L
        var taps = 0
        while (!game.isOver) {
            game.tap(now)
            taps++
            now += TAP_GAP
        }
        assertEquals(MeteorPhase.BROKEN, game.phase)
        assertEquals(40, taps)
    }

    @Test
    fun `운석 게임 - TIME 이면 18초에 끝난다`() {
        val game = MeteorGame(bonus = calc(TIME))
        game.tap(0)
        var now = 0L
        while (game.phase == MeteorPhase.PLAYING) {
            now += STEP
            game.advance(now)
        }
        assertEquals(MeteorPhase.TIME_UP, game.phase)
        assertTrue("$now", now in 18_000L..18_000L + STEP)
        assertEquals(18_000L, game.result().timeLimitMillis)
    }

    @Test
    fun `운석 게임 - HELPER 는 1초마다 대신 두드리고 사람 탭 제한과 따로 센다`() {
        val game = MeteorGame(bonus = calc(HELPER))
        game.tap(0) // 시작(1)
        var now = 0L
        while (now < 5_000) {
            now += STEP
            game.advance(now)
        }
        assertEquals(5, game.drainHelperHits()) // 1, 2, 3, 4, 5초
        assertEquals(120 - 1 - 5, game.remainingDurability)
        assertEquals(0, game.drainHelperHits())
    }

    @Test
    fun `운석 게임 - HELPER 혼자서도 부술 수 있고 부순 시각은 그 자동 탭`() {
        val game = MeteorGame(durability = 3, bonus = calc(HELPER))
        game.tap(0) // 1
        var now = 0L
        while (!game.isOver) {
            now += STEP
            game.advance(now)
        }
        assertEquals(MeteorPhase.BROKEN, game.phase)
        assertEquals(2_000L, game.result().playedMillis)
    }

    @Test
    fun `운석 게임 - 사람 탭 직전에 자동 탭이 부쉈으면 그 탭은 부순 것으로 알린다`() {
        val game = MeteorGame(durability = 2, bonus = calc(HELPER))
        game.tap(0)
        var now = 0L
        while (now < 990) {
            now += 10
            game.advance(now)
        }
        // 다음 사람 탭에서 시간이 1초를 지나며 자동 탭이 먼저 부순다.
        assertEquals(MeteorTapResult.Broken, game.tap(1_050))
    }

    @Test
    fun `운석 게임 - 시간이 끝나는 순간의 자동 탭은 세지 않는다`() {
        val game = MeteorGame(bonus = calc(HELPER))
        game.tap(0)
        var now = 0L
        while (!game.isOver) {
            now += STEP
            game.advance(now)
        }
        assertEquals(14, game.drainHelperHits()) // 1~14초, 15초(끝)는 빼고
    }

    // ─── 보상 ───

    @Test
    fun `REWARD 는 성공 골드만 늘리고 실패 보상 30 은 그대로`() {
        val success = MeteorRunResult(broken = true, durability = 120, remainingDurability = 0, playedMillis = 10_000, rewardBonusPercent = 50)
        val failure = MeteorRunResult(broken = false, durability = 120, remainingDurability = 9, playedMillis = 15_000, rewardBonusPercent = 100)
        assertEquals(Reward.Gold(300), MeteorRewardCalculator.calculate(success, Random(0)).base)
        assertEquals(Reward.Gold(30), MeteorRewardCalculator.calculate(failure, Random(0)).base)
    }

    @Test
    fun `운석 게임 결과에 보너스의 보상 퍼센트가 실린다`() {
        val game = MeteorGame(durability = 1, bonus = calc(REWARD, legendary = true))
        game.tap(0)
        assertEquals(100, game.result().rewardBonusPercent)
    }

    @Test
    fun `30종 모두 보너스 계산기가 만들어지고 표의 종류대로 값이 하나만 켜진다`() {
        for ((id, a) in TestAssets.abilities) {
            val c = MeteorBonusCalculator(a.meteorBonus)
            val active = listOf(
                c.powerExtraDamage > 0,
                c.damagePercent != 100,
                c.extraTimeMillis > 0,
                c.rewardBonusPercent > 0,
                c.helperIntervalMillis != null,
            ).count { it }
            assertEquals(id, 1, active)
            val strong = a.meteorBonus.legendary
            when (a.meteorBonus.type) {
                POWER -> assertEquals(id, if (strong) 20 else 10, c.powerExtraDamage)
                BITE -> assertEquals(id, if (strong) 200 else 150, c.damagePercent)
                TIME -> assertEquals(id, if (strong) 5_000L else 3_000L, c.extraTimeMillis)
                REWARD -> assertEquals(id, if (strong) 100 else 50, c.rewardBonusPercent)
                HELPER -> assertTrue(id, c.helperIntervalMillis != null)
            }
        }
    }

    private companion object {
        /** 1초 20회 제한에 걸리지 않는 탭 간격. */
        const val TAP_GAP = 110L
        const val STEP = 16L
    }
}
