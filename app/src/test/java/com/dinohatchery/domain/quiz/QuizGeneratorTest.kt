package com.dinohatchery.domain.quiz

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.testutil.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

class QuizGeneratorTest {

    private val catalog = TestAssets.dinosaurs
    private val abilities = TestAssets.abilities
    private val byId = catalog.associateBy { it.id }
    private val day = LocalDate.of(2026, 11, 22)

    /** 처음 시작한 아이 / 몇 마리 모은 아이 / 거의 다 모은 아이 / 다 모은 아이. */
    private val ownedSets: List<Set<String>> = listOf(
        setOf("velociraptor"),
        setOf("velociraptor", "triceratops", "stegosaurus", "eoraptor", "brachiosaurus", "koreanosaurus"),
        catalog.map { it.id }.drop(3).toSet(),
        catalog.map { it.id }.toSet(),
    )

    private fun generate(date: LocalDate = day, owned: Set<String> = ownedSets[1]) =
        QuizGenerator.generate(date, catalog, abilities, owned)

    /** 여러 날 × 여러 보유 상태의 모든 문제. */
    private fun everyQuestion(days: Int = 120): List<Pair<Set<String>, QuizQuestion>> =
        ownedSets.flatMap { owned ->
            (0 until days).flatMap { d -> generate(day.plusDays(d.toLong()), owned).questions.map { owned to it } }
        }

    @Test
    fun `같은 날 같은 데이터면 늘 같은 문제다`() {
        ownedSets.forEach { owned ->
            assertEquals(generate(owned = owned), generate(owned = owned))
        }
    }

    @Test
    fun `날짜가 바뀌면 문제가 바뀐다`() {
        val quizzes = (0L until 7L).map { generate(day.plusDays(it)).questions }
        assertTrue("일주일 동안 매일 같은 문제가 나오면 안 된다", quizzes.distinct().size > 1)
        assertNotEquals(generate(day).dateKey, generate(day.plusDays(1)).dateKey)
    }

    @Test
    fun `하루에 3문제가 나온다`() {
        ownedSets.forEach { owned ->
            (0L until 30L).forEach { d ->
                assertEquals(GameConfig.Quiz.QUESTIONS_PER_DAY, generate(day.plusDays(d), owned).questions.size)
            }
        }
    }

    @Test
    fun `보기는 서로 겹치지 않고 2개에서 4개다`() {
        everyQuestion().forEach { (_, q) ->
            assertEquals("보기 중복: $q", q.options.size, q.options.distinct().size)
            assertTrue("보기 수: $q", q.options.size in GameConfig.Quiz.MIN_CHOICES..GameConfig.Quiz.MAX_CHOICES)
        }
    }

    @Test
    fun `정답은 늘 보기 안에 있고 실제 데이터와 맞다`() {
        everyQuestion().forEach { (_, q) ->
            assertTrue("정답 위치: $q", q.answerIndex in q.options.indices)
            val subject = q.subjectSpeciesId?.let(byId::getValue)
            val answer = q.answer
            when (q.type) {
                QuizType.PERIOD -> assertEquals(QuizOption.PeriodOption(subject!!.period), answer)
                QuizType.DIET -> assertEquals(QuizOption.DietOption(subject!!.diet), answer)
                QuizType.REGION -> {
                    assertEquals(QuizOption.RegionOption(QuizGenerator.countriesOf(subject!!).first()), answer)
                    // 오답 나라는 그 공룡이 발견된 나라가 아니다 → 정답이 하나뿐.
                    val wrong = q.options.filterIndexed { i, _ -> i != q.answerIndex }.map { (it as QuizOption.RegionOption).country }
                    assertTrue(wrong.none { it in QuizGenerator.countriesOf(subject) })
                }
                QuizType.SILHOUETTE -> assertEquals(QuizOption.SpeciesOption(subject!!.id), answer)
                QuizType.ABILITY -> {
                    assertEquals(QuizOption.SpeciesOption(subject!!.id), answer)
                    val description = abilities.getValue(subject.id).description
                    val others = q.options.filterIndexed { i, _ -> i != q.answerIndex }
                    assertTrue(others.none { abilities.getValue((it as QuizOption.SpeciesOption).speciesId).description == description })
                }
                QuizType.SIZE -> {
                    val sizes = q.options.map { QuizGenerator.sizeOf(byId.getValue((it as QuizOption.SpeciesOption).speciesId)) }
                    assertEquals(sizes.indexOf(sizes.max()), q.answerIndex)
                }
            }
        }
    }

    @Test
    fun `크기 비교는 2m 이상 차이 나는 두 공룡만 낸다`() {
        val sizeQuestions = everyQuestion().map { it.second }.filter { it.type == QuizType.SIZE }
        assertTrue("크기 비교가 한 번은 나와야 한다", sizeQuestions.isNotEmpty())
        sizeQuestions.forEach { q ->
            assertEquals(2, q.options.size)
            val (a, b) = q.options.map { QuizGenerator.sizeOf(byId.getValue((it as QuizOption.SpeciesOption).speciesId)) }
            assertTrue(abs(a - b) >= GameConfig.Quiz.SIZE_MIN_DIFFERENCE_METERS)
        }
    }

    @Test
    fun `범위 크기는 중간값으로 계산한다`() {
        assertEquals(7.5, QuizGenerator.sizeOf(byId.getValue("plateosaurus")), 0.0001) // 약 5~10m
        assertEquals(1.0, QuizGenerator.sizeOf(byId.getValue("eoraptor")), 0.0001)
    }

    @Test
    fun `미획득 공룡은 시대 맞히기만 내고 상식은 숨긴다`() {
        everyQuestion().filter { (owned, q) -> q.subjectSpeciesId != null && q.subjectSpeciesId !in owned }.forEach { (_, q) ->
            assertEquals(QuizType.PERIOD, q.type)
            assertFalse(q.subjectOwned)
            assertNull(q.factIndex)
        }
    }

    @Test
    fun `공룡 이름 보기는 보유한 공룡만 쓴다`() {
        everyQuestion().forEach { (owned, q) ->
            q.options.filterIsInstance<QuizOption.SpeciesOption>().forEach { assertTrue(it.speciesId in owned) }
        }
    }

    @Test
    fun `보유 공룡 문제가 대부분이다`() {
        val questions = (0L until 200L).flatMap { generate(day.plusDays(it), ownedSets[1]).questions }
        val ownedShare = questions.count { it.subjectOwned }.toDouble() / questions.size
        assertTrue("보유 공룡 문제 비율 $ownedShare", ownedShare in 0.6..0.8)
    }

    @Test
    fun `여러 유형이 골고루 나온다`() {
        val types = everyQuestion().map { it.second.type }.toSet()
        assertEquals(QuizType.entries.toSet(), types)
    }

    @Test
    fun `하루 안에서 같은 문제는 두 번 나오지 않는다`() {
        ownedSets.forEach { owned ->
            (0L until 60L).forEach { d ->
                val qs = generate(day.plusDays(d), owned).questions
                val keys = qs.map { Triple(it.type, it.subjectSpeciesId, it.options.toSet().takeIf { _ -> it.type == QuizType.SIZE }) }
                assertEquals("$owned / $d", keys.size, keys.distinct().size)
            }
        }
    }

    @Test
    fun `상식 줄은 정답 공룡의 실제 상식이다`() {
        everyQuestion().forEach { (_, q) ->
            val index = q.factIndex ?: return@forEach
            assertTrue(index in byId.getValue(q.factSpeciesId).facts.indices)
        }
    }

    @Test
    fun `오늘 처음 얻은 공룡은 내일부터 보유 문제에 나온다`() {
        val dayStart = 1_000_000L
        val owned = listOf(
            OwnedDinosaur("velociraptor", 1, firstObtainedAt = dayStart + 10), // 시작 공룡: 늘 포함
            OwnedDinosaur("triceratops", 1, firstObtainedAt = dayStart - 1),
            OwnedDinosaur("stegosaurus", 1, firstObtainedAt = dayStart + 5),
        )
        assertEquals(setOf("velociraptor", "triceratops"), QuizGenerator.eligibleOwnedIds(owned, dayStart))
    }

    @Test
    fun `나라 이름에서 지역 설명을 뗀다`() {
        assertEquals(listOf("대한민국"), QuizGenerator.countriesOf(byId.getValue("koreanosaurus")))
        assertEquals(listOf("미국", "캐나다"), QuizGenerator.countriesOf(byId.getValue("triceratops")))
    }

    @Test
    fun `공룡이 하나뿐인 데이터에서도 3문제를 채운다`() {
        val one: List<DinosaurSpecies> = listOf(byId.getValue("velociraptor"))
        val quiz = QuizGenerator.generate(day, one, abilities, setOf("velociraptor"))
        assertEquals(GameConfig.Quiz.QUESTIONS_PER_DAY, quiz.questions.size)
        quiz.questions.forEach { assertTrue(it.answerIndex in it.options.indices) }
    }

    @Test
    fun `빈 데이터면 문제가 없다`() {
        assertTrue(QuizGenerator.generate(day, emptyList(), emptyMap(), emptySet()).questions.isEmpty())
    }
}
