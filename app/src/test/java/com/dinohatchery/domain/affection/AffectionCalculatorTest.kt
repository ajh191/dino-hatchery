package com.dinohatchery.domain.affection

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.domain.model.SnackReaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** 명세 16절 호감도 계산: 단계 기준 경계값·점수 고정·보상 중복 없음·줄지 않음·간식-식성·상식 공개·하루 쓰다듬기. */
class AffectionCalculatorTest {

    private fun affection(points: Int, level: Int = AffectionCalculator.levelFor(points), rewardedLevel: Int = level) =
        Affection("triceratops", points, level, rewardedLevel)

    // ─── 단계 기준 경계값 (16-3: 10 / 25 / 45 / 70) ───

    @Test
    fun `단계 기준 경계값 - 기준 점수에 닿는 순간 다음 하트`() {
        val expected = mapOf(
            0 to 1, 9 to 1,
            10 to 2, 24 to 2,
            25 to 3, 44 to 3,
            45 to 4, 69 to 4,
            70 to 5, 71 to 5, 1_000 to 5,
        )
        expected.forEach { (points, level) -> assertEquals("점수 $points", level, AffectionCalculator.levelFor(points)) }
    }

    @Test
    fun `처음 부화한 공룡은 하트 1 점수 0 이고 단계 보상은 하트 1 까지 받은 것으로 본다`() {
        val start = Affection.initial("velociraptor")
        assertEquals(Affection("velociraptor", points = 0, level = 1, rewardedLevel = 1), start)
        assertTrue(AffectionCalculator.add(start, 0).levelUps.isEmpty())
    }

    @Test
    fun `기준 하나 아래까지는 단계가 오르지 않고 기준에 닿으면 오른다`() {
        val nine = AffectionCalculator.add(Affection.initial("t"), 9)
        assertEquals(1, nine.after.level)
        assertTrue(nine.levelUps.isEmpty())

        val ten = AffectionCalculator.add(nine.after, 1)
        assertEquals(2, ten.after.level)
        assertEquals(listOf(2), ten.levelUps.map { it.level })
    }

    // ─── 단계 상승 보상 ───

    @Test
    fun `단계가 오를 때마다 다이아 5 - 하트 3 은 상식 2, 하트 5 는 상식 3 을 연다`() {
        val toThree = AffectionCalculator.add(Affection.initial("t"), 25)
        assertEquals(listOf(2, 3), toThree.levelUps.map { it.level })
        assertEquals(10L, toThree.diamonds)
        assertEquals(listOf(null, 1), toThree.levelUps.map { it.unlockedFactIndex })

        val toFive = AffectionCalculator.add(toThree.after, 45)
        assertEquals(listOf(4, 5), toFive.levelUps.map { it.level })
        assertEquals(listOf(null, 2), toFive.levelUps.map { it.unlockedFactIndex })
    }

    @Test
    fun `공룡 1마리 최대 다이아 20 - 30종이면 600`() {
        val all = AffectionCalculator.add(Affection.initial("t"), GameConfig.Affection.MAX_POINTS)
        assertEquals(20L, all.diamonds)
        assertEquals(600L, all.diamonds * 30)
    }

    @Test
    fun `단계 보상은 중복 지급되지 않는다 - 이미 받은 단계까지는 다시 주지 않는다`() {
        val reached = AffectionCalculator.add(Affection.initial("t"), 25).after
        assertEquals(3, reached.rewardedLevel)
        assertTrue(AffectionCalculator.add(reached, 0).levelUps.isEmpty())
        assertTrue(AffectionCalculator.add(reached, 1).levelUps.isEmpty())

        // 기록 복원·병합으로 받은 단계가 지금 단계보다 높아도(받은 기록이 우선) 다시 주지 않는다.
        val restored = Affection("t", points = 30, level = 3, rewardedLevel = 5)
        val next = AffectionCalculator.add(restored, 20)
        assertEquals(4, next.after.level)
        assertTrue(next.levelUps.isEmpty())
        assertEquals(5, next.after.rewardedLevel)
    }

    @Test
    fun `점수와 단계가 어긋난 기록도 아직 받지 않은 단계만 준다`() {
        // 단계는 3 이지만 보상은 2 까지만 받았다(옛 기록) → 3 은 지금 받는다.
        val behind = Affection("t", points = 25, level = 3, rewardedLevel = 2)
        assertEquals(listOf(3), AffectionCalculator.add(behind, 0).levelUps.map { it.level })
    }

    // ─── 하트 5 이후 점수 고정, 호감도는 줄지 않음 ───

    @Test
    fun `하트 5 이후에는 점수가 더 쌓이지 않는다`() {
        val five = AffectionCalculator.add(affection(68), 10)
        assertEquals(GameConfig.Affection.MAX_POINTS, five.after.points)
        assertEquals(2, five.gained)
        assertEquals(5, five.after.level)

        val more = AffectionCalculator.add(five.after, 3)
        assertEquals(GameConfig.Affection.MAX_POINTS, more.after.points)
        assertEquals(0, more.gained)
        assertTrue(more.levelUps.isEmpty())
        assertTrue(more.after.isMaxed)
    }

    @Test
    fun `호감도는 절대 줄지 않는다 - 음수는 받지 않고 단계는 내려가지 않는다`() {
        assertThrows(IllegalArgumentException::class.java) { AffectionCalculator.add(affection(30), -1) }

        // 저장된 단계가 점수보다 높아도 그대로 둔다.
        val keep = AffectionCalculator.add(Affection("t", points = 5, level = 3, rewardedLevel = 3), 1)
        assertEquals(3, keep.after.level)
        assertEquals(6, keep.after.points)

        // 하트 5 기준보다 큰 점수(깨진 기록)도 깎지 않는다.
        val over = AffectionCalculator.add(Affection("t", points = 80, level = 5, rewardedLevel = 5), 3)
        assertEquals(80, over.after.points)
        assertEquals(0, over.gained)
    }

    @Test
    fun `어떤 순서로 더해도 점수와 단계는 줄지 않는다`() {
        var current = Affection.initial("t")
        listOf(1, 3, 2, 0, 3, 1, 2, 3, 3, 3, 2, 1, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3).forEach { p ->
            val next = AffectionCalculator.add(current, p).after
            assertTrue(next.points >= current.points)
            assertTrue(next.level >= current.level)
            assertTrue(next.rewardedLevel >= current.rewardedLevel)
            current = next
        }
    }

    @Test
    fun `다음 하트까지 막대와 남은 점수`() {
        assertEquals(0f, AffectionCalculator.progressToNext(affection(0)))
        assertEquals(0.5f, AffectionCalculator.progressToNext(affection(5)))
        assertEquals(5, AffectionCalculator.pointsToNext(affection(5)))
        assertEquals(0f, AffectionCalculator.progressToNext(affection(25)))
        assertEquals(1f, AffectionCalculator.progressToNext(affection(70)))
        assertNull(AffectionCalculator.pointsToNext(affection(70)))
    }

    // ─── 간식-식성 판정 (16-2) ───

    @Test
    fun `식성에 맞는 간식은 +3`() {
        assertEquals(SnackReaction.Eats(3), AffectionCalculator.snackReaction(Diet.HERBIVORE, Snack.LEAF))
        assertEquals(SnackReaction.Eats(3), AffectionCalculator.snackReaction(Diet.CARNIVORE, Snack.MEAT))
        assertEquals(SnackReaction.Eats(3), AffectionCalculator.snackReaction(Diet.OMNIVORE, Snack.FRUIT))
    }

    @Test
    fun `잡식 공룡은 열매 +3, 나뭇잎·고기 +2`() {
        assertEquals(SnackReaction.Eats(2), AffectionCalculator.snackReaction(Diet.OMNIVORE, Snack.LEAF))
        assertEquals(SnackReaction.Eats(2), AffectionCalculator.snackReaction(Diet.OMNIVORE, Snack.MEAT))
    }

    @Test
    fun `식성에 맞지 않는 간식은 먹지 않고 좋아하는 간식을 알려 준다`() {
        assertEquals(SnackReaction.Refuses(Snack.LEAF), AffectionCalculator.snackReaction(Diet.HERBIVORE, Snack.MEAT))
        assertEquals(SnackReaction.Refuses(Snack.LEAF), AffectionCalculator.snackReaction(Diet.HERBIVORE, Snack.FRUIT))
        assertEquals(SnackReaction.Refuses(Snack.MEAT), AffectionCalculator.snackReaction(Diet.CARNIVORE, Snack.LEAF))
        assertEquals(SnackReaction.Refuses(Snack.MEAT), AffectionCalculator.snackReaction(Diet.CARNIVORE, Snack.FRUIT))
    }

    @Test
    fun `상점 표시 - 간식마다 먹는 식성`() {
        assertEquals(listOf(Diet.HERBIVORE, Diet.OMNIVORE), AffectionCalculator.dietsThatEat(Snack.LEAF))
        assertEquals(listOf(Diet.CARNIVORE, Diet.OMNIVORE), AffectionCalculator.dietsThatEat(Snack.MEAT))
        assertEquals(listOf(Diet.OMNIVORE), AffectionCalculator.dietsThatEat(Snack.FRUIT))
    }

    // ─── 상식 공개 단계 (16-4) ───

    @Test
    fun `상식 공개 단계 - 하트 1 은 상식 1, 하트 3 은 상식 2, 하트 5 는 상식 3`() {
        assertEquals(listOf(1, 1, 2, 2, 3), (1..5).map { AffectionCalculator.unlockedFactCount(it, factCount = 3) })
        assertEquals(listOf(1, 3, 5), (0..2).map(AffectionCalculator::factUnlockLevel))
        // 상식이 2개뿐이면 2개까지만.
        assertEquals(2, AffectionCalculator.unlockedFactCount(5, factCount = 2))
    }

    // ─── 하루 쓰다듬기 (16-2) ───

    @Test
    fun `하루 쓰다듬기는 3번 - 남은 횟수는 0 아래로 내려가지 않는다`() {
        assertEquals(listOf(3, 2, 1, 0, 0), (0..4).map(AffectionCalculator::petsRemaining))
        assertTrue(AffectionCalculator.canPet(2))
        assertFalse(AffectionCalculator.canPet(3))
    }
}
