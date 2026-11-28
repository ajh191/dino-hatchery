package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.config.GameConfig.Ability.Meteor as Cfg
import com.dinohatchery.domain.ability.MeteorBonusType.BITE
import com.dinohatchery.domain.ability.MeteorBonusType.COMBO
import com.dinohatchery.domain.ability.MeteorBonusType.FINISHER
import com.dinohatchery.domain.ability.MeteorBonusType.HELPER
import com.dinohatchery.domain.ability.MeteorBonusType.REWARD
import com.dinohatchery.domain.ability.MeteorBonusType.TIME
import com.dinohatchery.domain.ability.MeteorBonusType.WEAK_SPOT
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

    private fun MeteorBonusCalculator.taps(n: Int) = List(n) { damageForTap().damage }

    @Test
    fun `보너스가 없으면 탭 1번 피해 1, 15초, 자동 탭 없음, 보상 그대로`() {
        val c = MeteorBonusCalculator(null)
        assertEquals(List(10) { 1 }, c.taps(10))
        assertEquals(GameConfig.Meteor.TIME_LIMIT_MILLIS, c.timeLimitMillis)
        assertNull(c.helperIntervalMillis)
        assertEquals(200L, c.successGold(200))
    }

    // ─── WEAK_SPOT ───

    @Test
    fun `WEAK_SPOT - 약점은 3초마다 나타나 1점2초 머물고 1점8초 쉰다`() {
        val c = calc(WEAK_SPOT)
        val first = c.weakSpotAt(0)!!
        assertEquals(0, first.index)
        assertEquals(0L, first.startMillis)
        assertEquals(1_200L, first.endMillis)
        assertEquals(first, c.weakSpotAt(1_199))
        assertNull(c.weakSpotAt(1_200))
        assertNull(c.weakSpotAt(2_999))
        assertEquals(1, c.weakSpotAt(3_000)!!.index)
        assertEquals(4, c.weakSpotAt(12_500)!!.index)
        assertNull(c.weakSpotAt(14_500))
    }

    @Test
    fun `WEAK_SPOT - 위치는 시드로 고정되고 늘 운석 위, 지름은 운석 칸의 22퍼센트`() {
        val a = calc(WEAK_SPOT)
        val b = calc(WEAK_SPOT)
        repeat(50) { i ->
            val t = i * Cfg.WEAK_SPOT_INTERVAL_MILLIS
            val spot = a.weakSpotAt(t)!!
            assertEquals(spot, b.weakSpotAt(t))
            val dx = spot.center.x - 0.5f
            val dy = spot.center.y - 0.5f
            assertTrue("$spot", dx * dx + dy * dy <= Cfg.WEAK_SPOT_MAX_CENTER_DISTANCE * Cfg.WEAK_SPOT_MAX_CENTER_DISTANCE + 1e-6f)
            assertEquals(0.22f, spot.radius * 2, 1e-6f)
        }
        // 시드가 다르면 자리도 다르다(다시하기).
        val other = MeteorBonusCalculator(MeteorBonus(WEAK_SPOT), weakSpotSeed = Cfg.WEAK_SPOT_SEED + 1)
        assertTrue(other.weakSpotAt(0)!!.center != a.weakSpotAt(0)!!.center)
    }

    @Test
    fun `WEAK_SPOT - 약점을 누르면 피해 5(전설 8) 그 밖은 1, 한 번 누르면 사라진다`() {
        for ((legendary, damage) in listOf(false to 5, true to 8)) {
            val c = calc(WEAK_SPOT, legendary)
            val spot = c.weakSpotAt(100)!!
            assertEquals(1, c.damageForTap(playedMillis = 100, point = MeteorPoint(0.01f, 0.01f)).damage)
            val hit = c.damageForTap(playedMillis = 200, point = spot.center)
            assertEquals(MeteorTapDamage(damage, weakSpotHit = true), hit)
            assertNull(c.weakSpotAt(300))
            assertEquals(1, c.damageForTap(playedMillis = 300, point = spot.center).damage)
            // 다음 약점은 다시 나온다.
            assertEquals(1, c.weakSpotAt(3_000)!!.index)
        }
    }

    @Test
    fun `WEAK_SPOT - 아이 손가락을 배려해 그린 원보다 조금 넓게 맞은 것으로 친다`() {
        val c = calc(WEAK_SPOT)
        val spot = c.weakSpotAt(0)!!
        val edge = MeteorPoint(spot.center.x + spot.radius * 1.2f, spot.center.y)
        assertTrue(c.damageForTap(playedMillis = 0, point = edge).weakSpotHit)
        val outside = MeteorPoint(spot.center.x, spot.center.y + spot.radius * 1.3f)
        assertTrue(!calc(WEAK_SPOT).damageForTap(playedMillis = 0, point = outside).weakSpotHit)
    }

    @Test
    fun `WEAK_SPOT - 사라진 뒤나 자동 탭, 위치 모르는 탭은 약점에 맞지 않는다`() {
        val c = calc(WEAK_SPOT)
        val spot = c.weakSpotAt(0)!!
        assertTrue(!c.damageForTap(playedMillis = 1_500, point = spot.center).weakSpotHit)
        assertTrue(!c.damageForTap(playedMillis = 0, point = spot.center, auto = true).weakSpotHit)
        assertTrue(!c.damageForTap(playedMillis = 0, point = null).weakSpotHit)
        assertNull(calc(BITE).weakSpotAt(0))
    }

    // ─── COMBO ───

    @Test
    fun `COMBO - 10번째 탭부터 1점5배, 20번째 탭부터 2배`() {
        val c = calc(COMBO)
        val damage = List(24) { i -> c.damageForTap(playedMillis = i * 100L).damage }
        assertEquals(List(9) { 1 }, damage.take(9))
        assertEquals(listOf(1, 2, 1, 2, 1, 2, 1, 2, 1, 2), damage.subList(9, 19)) // 1.5배: 소수점 누적
        assertEquals(List(5) { 2 }, damage.drop(19))
        assertEquals(24, c.comboAt(2_300))
    }

    @Test
    fun `COMBO 전설은 20번째부터 2점5배`() {
        val c = calc(COMBO, legendary = true)
        val damage = List(24) { i -> c.damageForTap(playedMillis = i * 100L).damage }
        assertEquals(listOf(2, 3, 2, 3, 2), damage.drop(19))
    }

    @Test
    fun `COMBO - 0점4초 이상 멈추면 1배로 돌아가고 화면 콤보도 0`() {
        val c = calc(COMBO)
        repeat(12) { i -> c.damageForTap(playedMillis = i * 100L) }
        assertEquals(12, c.comboAt(1_100))
        assertEquals(12, c.comboAt(1_499))
        assertEquals(0, c.comboAt(1_500))
        assertEquals(1, c.damageForTap(playedMillis = 1_500).damage) // 다시 1번째
        assertEquals(1, c.comboAt(1_500))
    }

    @Test
    fun `COMBO - 10번째와 20번째 탭에서 단계가 오른다고 알린다`() {
        val c = calc(COMBO)
        val ups = List(25) { i -> c.damageForTap(playedMillis = i * 100L).comboStageUp }
        assertEquals(listOf(9, 19), ups.indices.filter { ups[it] })
    }

    @Test
    fun `COMBO 가 아니면 콤보를 세지 않는다`() {
        val c = calc(BITE)
        repeat(20) { i -> c.damageForTap(playedMillis = i * 100L) }
        assertEquals(0, c.comboAt(1_950))
    }

    // ─── FINISHER ───

    @Test
    fun `FINISHER - 남은 단단함 30퍼센트(120 중 36) 이하부터 2배, 전설 3배`() {
        val c = calc(FINISHER)
        assertTrue(!c.isFinisherActive(37, 120))
        assertTrue(c.isFinisherActive(36, 120))
        assertEquals(1, c.damageForTap(remainingDurability = 37, durability = 120).damage)
        assertEquals(2, c.damageForTap(remainingDurability = 36, durability = 120).damage)
        assertEquals(3, calc(FINISHER, legendary = true).damageForTap(remainingDurability = 10, durability = 120).damage)
        assertTrue(!calc(BITE).isFinisherActive(1, 120))
    }

    @Test
    fun `운석 게임 - FINISHER 는 84번 뒤 2배라 102번이면 부서지고 마무리 구간을 알린다`() {
        val game = MeteorGame(bonus = calc(FINISHER))
        var now = 0L
        var taps = 0
        while (!game.isOver) {
            game.tap(now)
            taps++
            now += TAP_GAP
            if (taps == 83) assertTrue(!game.isFinisherActive)
            if (taps == 84) assertTrue(game.isFinisherActive)
        }
        assertEquals(MeteorPhase.BROKEN, game.phase)
        assertEquals(84 + 18, taps)
    }

    @Test
    fun `운석 게임 - COMBO 로 쉬지 않고 두드리면 67번에 부서진다`() {
        // 1~9: 9, 10~19: 15, 20번째부터 2 → 96 남음 → 48번. 9 + 10 + 48 = 67.
        val game = MeteorGame(bonus = calc(COMBO))
        var now = 0L
        var taps = 0
        while (!game.isOver) {
            val result = game.tap(now)
            taps++
            if (taps == 10) assertEquals(MeteorTapResult.Hit(crackStageChanged = false, comboStageUp = true), result)
            if (taps < 67) assertEquals(taps, game.combo)
            now += TAP_GAP
        }
        assertEquals(67, taps)
        assertEquals(0, game.combo) // 끝나면 콤보 표시 없음
    }

    @Test
    fun `운석 게임 - 약점은 시작 전에도 보이고 첫 탭으로 눌러도 된다`() {
        val c = calc(WEAK_SPOT)
        val game = MeteorGame(bonus = c)
        val spot = game.weakSpot!!
        val result = game.tap(0, spot.center)
        assertEquals(MeteorTapResult.Hit(crackStageChanged = false, weakSpotHit = true), result)
        assertEquals(120 - 5, game.remainingDurability)
        assertNull(game.weakSpot)
        for (t in 50L..3_000L step 50) game.advance(t)
        assertEquals(1, game.weakSpot!!.index)
    }

    @Test
    fun `운석 게임 - 쉬는 동안 약점 시계도 멈춘다`() {
        val game = MeteorGame(bonus = calc(WEAK_SPOT))
        game.tap(0, MeteorPoint(0f, 0f))
        for (t in 50L..1_000L step 50) game.advance(t)
        game.pause(1_000)
        assertNull(game.weakSpot) // 쉬는 중에는 그리지 않는다
        game.resume()
        // 쉬는 동안 흐른 실제 시간과 상관없이 플레이 시간 1초에 머문다 → 첫 약점이 아직 있다.
        assertEquals(0, game.weakSpot!!.index)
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
        assertNull(calc(COMBO).helperIntervalMillis)
    }

    @Test
    fun `다른 보너스 값은 0 이다 - 공룡 하나에 보너스 하나`() {
        val c = calc(TIME)
        assertEquals(0, c.weakSpotDamage)
        assertEquals(100, c.comboStage2Percent)
        assertEquals(100, c.finisherPercent)
        assertEquals(100, c.damagePercent)
        assertEquals(0, c.rewardBonusPercent)
        assertNull(c.helperIntervalMillis)
    }

    // ─── 운석 게임에서 ───

    @Test
    fun `운석 게임 - WEAK_SPOT 약점을 보일 때마다 누르면 탭 수가 줄어든다`() {
        val game = MeteorGame(bonus = calc(WEAK_SPOT))
        var now = 0L
        var taps = 0
        var weakHits = 0
        while (!game.isOver) {
            val result = game.tap(now, game.weakSpot?.center ?: MeteorPoint(0.5f, 0.98f))
            if ((result as? MeteorTapResult.Hit)?.weakSpotHit == true) weakHits++
            taps++
            now += TAP_GAP
        }
        assertEquals(MeteorPhase.BROKEN, game.phase)
        // 약점 1번 = 피해 5 → 보통 120탭보다 4탭씩 적다.
        assertEquals(120 - weakHits * 4, taps)
        assertTrue("$weakHits", weakHits >= 4) // 0·3·6·9초 약점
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
                c.weakSpotDamage > 0,
                c.tracksCombo,
                c.finisherPercent != 100,
                c.damagePercent != 100,
                c.extraTimeMillis > 0,
                c.rewardBonusPercent > 0,
                c.helperIntervalMillis != null,
            ).count { it }
            assertEquals(id, 1, active)
            val strong = a.meteorBonus.legendary
            when (a.meteorBonus.type) {
                WEAK_SPOT -> assertEquals(id, if (strong) 8 else 5, c.weakSpotDamage)
                COMBO -> assertEquals(id, if (strong) 250 else 200, c.comboStage2Percent)
                FINISHER -> assertEquals(id, if (strong) 300 else 200, c.finisherPercent)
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
