package com.dinohatchery.core.config

import com.dinohatchery.core.designsystem.dino.DinoSpriteSpec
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
    fun `공룡 러닝 보상과 규칙은 명세 기본값과 같다`() {
        with(GameConfig.Runner) {
            assertEquals(10, METERS_PER_GOLD)
            assertEquals(5, GOLD_PER_COIN)
            assertEquals(500, HATCH_HAMMER_BONUS_DISTANCE_METERS)
            assertEquals(Reward.Item(ItemType.HATCH_HAMMER, 1), HATCH_HAMMER_BONUS)
            assertEquals(600L, SLIDE_DURATION_MILLIS)
            assertEquals(20_000L, EASY_PHASE_MILLIS)
            assertEquals(1, MAX_COLLISIONS)
        }
    }

    @Test
    fun `점프하면 운석과 나무를 넘을 만큼 높이 뛴다`() {
        val physics = GameConfig.Runner.Physics
        val size = GameConfig.Runner.Size
        val apex = physics.JUMP_VELOCITY * physics.JUMP_VELOCITY / (2 * physics.GRAVITY)
        // 가장 높은 땅 장애물보다 0.5m 이상 여유 있게 뛴다.
        val tallest = maxOf(size.TREE_HEIGHT, size.METEOR_DIAMETER)
        assertTrue("최고 높이 $apex", apex > tallest + 0.5)
    }

    @Test
    fun `익룡은 점프보다 빨리 따라 올라온다`() {
        // 결정(D-220): 그래야 어느 공룡이든 점프로는 익룡을 넘을 수 없다.
        assertTrue(GameConfig.Runner.Size.PTEROSAUR_FOLLOW_SPEED > GameConfig.Runner.Physics.JUMP_VELOCITY)
    }

    @Test
    fun `러닝 공룡 도트 규격은 스프라이트 규격과 같다`() {
        // 바닥줄(y=59 픽셀 줄)의 아래 경계 = 발이 땅에 닿는 선.
        assertEquals(DinoSpriteSpec.BASELINE_Y + 1, GameConfig.Runner.Size.SPRITE_FOOT_LINE)
        // RUN_A ↔ RUN_B 기본 간격 = 명세 11-2 의 0.12초.
        assertEquals(DinoSpriteSpec.RUN_FRAME_MILLIS / 1_000.0, GameConfig.Runner.RUN_FRAME_SECONDS, 1e-9)
        // 명세 11-2: 히트박스는 불투명 영역의 가운데 80%.
        assertEquals(80, GameConfig.Runner.PLAYER_HITBOX_PERCENT)
    }

    @Test
    fun `속도는 시작보다 빨라지고 최고 속도가 있다`() {
        with(GameConfig.Runner.Speed) {
            assertTrue(GAIN_PER_SECOND > 0)
            assertTrue(MAX > START)
        }
    }

    @Test
    fun `신규 유저는 기본 캐릭터 공룡을 받는다`() {
        assertEquals(GameConfig.Character.DEFAULT_SPECIES_ID, GameConfig.NewUser.STARTER_SPECIES_ID)
        assertEquals(1_000L, GameConfig.NewUser.GOLD)
        assertEquals(50L, GameConfig.NewUser.DIAMOND)
    }

    @Test
    fun `13절 무료 다이아는 하루 최대 20 (퀴즈 6 + 미션 14)`() {
        assertEquals(6L, GameConfig.Quiz.QUESTIONS_PER_DAY * GameConfig.Quiz.DIAMONDS_PER_CORRECT)
        assertEquals(
            14L,
            GameConfig.Mission.MISSIONS_PER_DAY * GameConfig.Mission.DIAMONDS_PER_MISSION + GameConfig.Mission.ALL_CLEAR_BONUS_DIAMONDS,
        )
        assertEquals(20L, GameConfig.Mission.DAILY_FREE_DIAMOND_MAX)
    }

    @Test
    fun `미션 풀의 모든 종류에 1 이상의 목표가 있다`() {
        com.dinohatchery.domain.model.MissionType.entries.forEach { assertTrue(it.name, GameConfig.Mission.target(it) > 0) }
        assertTrue(com.dinohatchery.domain.model.MissionType.entries.size >= GameConfig.Mission.MISSIONS_PER_DAY)
    }

    @Test
    fun `러닝 기록 단계는 거리 순이고 id 가 겹치지 않으며 합계 60다이아`() {
        val all = GameConfig.RunMilestones.ALL
        assertEquals(all.sortedBy { it.distanceMeters }, all)
        assertEquals(all.size, all.map { it.id }.distinct().size)
        assertEquals(60L, all.sumOf { it.diamonds })
    }
}
