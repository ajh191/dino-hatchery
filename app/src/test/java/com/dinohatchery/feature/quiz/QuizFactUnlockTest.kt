package com.dinohatchery.feature.quiz

import com.dinohatchery.domain.quiz.QuizOption
import com.dinohatchery.domain.quiz.QuizQuestion
import com.dinohatchery.domain.quiz.QuizType
import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

/** 16-4: 퀴즈 오답 안내는 이미 열린 상식만 보여 준다(상식 1 은 늘 열려 있다). */
class QuizFactUnlockTest {

    private val species = TestCatalog.all.associateBy { it.id }
    private val stego = species.getValue("stegosaurus")

    private fun question(factIndex: Int) = QuizQuestion(
        type = QuizType.PERIOD,
        subjectSpeciesId = stego.id,
        subjectOwned = true,
        options = listOf(QuizOption.PeriodOption(stego.period)),
        answerIndex = 0,
        factSpeciesId = stego.id,
        factIndex = factIndex,
    )

    private fun factShown(factIndex: Int, level: Int?): String? =
        question(factIndex).toUi(0, species, emptyMap(), level?.let { mapOf(stego.id to it) } ?: emptyMap()).fact

    @Test
    fun `하트 1 이면 어떤 상식을 골랐어도 상식 1 만 보여 준다`() {
        (0..2).forEach { assertEquals(stego.facts[0], factShown(it, level = 1)) }
        (0..2).forEach { assertEquals("기록 없음 = 하트 1", stego.facts[0], factShown(it, level = null)) }
    }

    @Test
    fun `하트 3 이면 상식 1·2 안에서, 하트 5 면 고른 상식 그대로`() {
        assertEquals(listOf(stego.facts[0], stego.facts[1], stego.facts[0]), (0..2).map { factShown(it, level = 3) })
        assertEquals(stego.facts, (0..2).map { factShown(it, level = 5) })
    }

    @Test
    fun `열린 상식 번호 계산`() {
        assertEquals(listOf(0, 0, 0), (0..2).map { openFactIndex(it, 3, 1) })
        assertEquals(listOf(0, 1, 0), (0..2).map { openFactIndex(it, 3, 3) })
        assertEquals(listOf(0, 1, 2), (0..2).map { openFactIndex(it, 3, 5) })
    }
}
