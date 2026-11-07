package com.dinohatchery.core.config

import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Reward
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * GameConfig 의 수치가 명세 5절과 일치하고 서로 모순되지 않는지 확인한다.
 * 밸런스를 바꿀 때 이 테스트가 깨지면 명세 변경인지 실수인지 먼저 확인할 것.
 */
class GameConfigTest {

    @Test
    fun `등급별 필요 탭 수는 명세 기본값과 같다`() {
        assertEquals(100, GameConfig.Egg.requiredTaps(EggGrade.COMMON))
        assertEquals(500, GameConfig.Egg.requiredTaps(EggGrade.RARE))
        assertEquals(10_000, GameConfig.Egg.requiredTaps(EggGrade.LEGENDARY))
    }

    @Test
    fun `균열 단계 기준은 0 보다 크고 증가하며 부화 기준보다 작다`() {
        with(GameConfig.Egg) {
            assertTrue(CRACK_STAGE_1_PERCENT in 1 until CRACK_STAGE_2_PERCENT)
            assertTrue(CRACK_STAGE_2_PERCENT < HATCH_PERCENT)
        }
    }

    @Test
    fun `중복 환급 보상은 일반 50골드 희귀 300골드 전설 20다이아`() {
        assertEquals(Reward.Gold(50), GameConfig.DuplicateRefund.forGrade(EggGrade.COMMON))
        assertEquals(Reward.Gold(300), GameConfig.DuplicateRefund.forGrade(EggGrade.RARE))
        assertEquals(Reward.Diamond(20), GameConfig.DuplicateRefund.forGrade(EggGrade.LEGENDARY))
    }

    @Test
    fun `컬렉션 보상은 7개이고 id 가 겹치지 않는다`() {
        val ids = GameConfig.Collections.ALL.map { it.id }
        assertEquals(7, ids.size)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `모든 등급의 알에 가격 선택지가 있다`() {
        EggGrade.entries.forEach { grade ->
            assertTrue("$grade 가격 없음", GameConfig.EggPrice.forGrade(grade).isNotEmpty())
        }
        val rare = GameConfig.EggPrice.forGrade(EggGrade.RARE).associate { it.currency to it.amount }
        assertEquals(mapOf(Currency.GOLD to 3_000L, Currency.DIAMOND to 30L), rare)
    }

    @Test
    fun `부화 망치는 상점에서 팔지 않는다`() {
        assertNull(GameConfig.ItemPrice.forType(ItemType.HATCH_HAMMER))
    }

    @Test
    fun `탐험은 탐험지 3곳 1-4-8시간 공룡 1~3마리`() {
        with(GameConfig.Expedition) {
            assertEquals(3, DESTINATION_IDS.toSet().size)
            assertEquals(listOf(1, 4, 8), DURATION_HOURS)
            assertEquals(1, MIN_DINOS)
            assertEquals(3, MAX_DINOS)
        }
    }

    @Test
    fun `광고 보상 선택지는 일반 알 다이아 10 부화 망치`() {
        assertEquals(
            listOf(
                Reward.Egg(EggGrade.COMMON, 1),
                Reward.Diamond(10),
                Reward.Item(ItemType.HATCH_HAMMER, 1),
            ),
            GameConfig.Ad.REWARD_CHOICES,
        )
        assertEquals(5, GameConfig.Ad.DAILY_LIMIT)
    }

    @Test
    fun `신규 유저는 기본 캐릭터 공룡을 받는다`() {
        assertEquals(GameConfig.Character.DEFAULT_SPECIES_ID, GameConfig.NewUser.STARTER_SPECIES_ID)
        assertEquals(1_000L, GameConfig.NewUser.GOLD)
        assertEquals(50L, GameConfig.NewUser.DIAMOND)
    }
}
