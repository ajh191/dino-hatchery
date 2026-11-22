package com.dinohatchery.domain.quiz

import com.dinohatchery.core.config.GameConfig.Quiz as Cfg
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.DailyRandom
import com.dinohatchery.core.time.GameDay
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.domain.model.Period
import java.time.LocalDate
import kotlin.math.abs

/**
 * [FN-ECON-001] 오늘의 공룡 퀴즈 자동 출제 (순수 Kotlin). 문제를 사람이 따로 쓰지 않고 dinosaurs.json · abilities.json 으로 만든다.
 *
 * - 같은 날짜 + 같은 데이터면 늘 같은 문제다(날짜 시드 [DailyRandom]). 앱을 다시 켜도 같은 문제가 나온다.
 * - 문제마다 [Cfg.OWNED_SUBJECT_PERCENT]% 확률로 보유 공룡, 나머지는 미획득 공룡의 "시대 맞히기"(도감에서도 힌트로 공개되는 정보).
 * - 공룡 이름 보기(실루엣·크기·능력)는 보유 공룡끼리만 만든다 → 미획득 공룡의 그림이 보기로 새어 나가지 않는다(D-233).
 * - 하루 3문제는 가능한 한 서로 다른 유형·다른 공룡이고, 똑같은 문제는 두 번 내지 않는다.
 */
object QuizGenerator {

    /** dinosaurs.json 의 region 에 쓰인 우리나라 이름. 화면은 "우리나라" 로 보여 준다. */
    const val KOREA = "대한민국"

    /**
     * 오늘 문제에서 "보유" 로 보는 공룡: 오늘 자정 전에 처음 얻은 공룡 + 시작 공룡.
     *
     * 결정(D-233): 오늘 부화한 공룡은 내일부터 보유 문제에 나온다 → 낮에 부화해도 그날 문제가 바뀌지 않는다
     * (QuizDayEntity 에는 문제 자체가 아니라 푼 기록만 있으므로, 같은 날 같은 문제를 다시 만들 수 있어야 한다).
     * 시작 공룡(벨로키랍토르)은 첫날부터 보유 문제에 나온다.
     */
    fun eligibleOwnedIds(owned: List<OwnedDinosaur>, dayStartMillis: Long): Set<String> =
        owned.filter { it.firstObtainedAt < dayStartMillis || it.speciesId == GameConfig.NewUser.STARTER_SPECIES_ID }
            .mapTo(mutableSetOf()) { it.speciesId }

    fun generate(
        date: LocalDate,
        catalog: List<DinosaurSpecies>,
        abilities: Map<String, DinoAbilities>,
        ownedIds: Set<String>,
    ): DailyQuiz {
        val builder = Builder(DailyRandom(date, SEED_SALT), catalog, abilities, ownedIds)
        if (catalog.isNotEmpty()) repeat(Cfg.QUESTIONS_PER_DAY) { builder.addQuestion() }
        return DailyQuiz(dateKey = GameDay.keyOf(date), questions = builder.questions)
    }

    /** 크기 비교에 쓰는 몸길이: 범위값("약 5~10m")은 중간값, "약 20m 이상" 은 20m. */
    fun sizeOf(species: DinosaurSpecies): Double =
        species.lengthMaxM?.let { (species.lengthM + it) / 2 } ?: species.lengthM

    /** region("미국, 캐나다", "대한민국(전남 보성)") → 나라 목록. 첫 나라가 정답으로 쓰인다. */
    fun countriesOf(species: DinosaurSpecies): List<String> =
        species.region.split(',').map { it.substringBefore('(').trim() }.filter { it.isNotEmpty() }

    private class Builder(
        private val rnd: DailyRandom,
        private val catalog: List<DinosaurSpecies>,
        private val abilities: Map<String, DinoAbilities>,
        private val ownedIds: Set<String>,
    ) {
        val questions = mutableListOf<QuizQuestion>()
        private val owned = catalog.filter { it.id in ownedIds }
        private val unowned = catalog.filter { it.id !in ownedIds }
        private val allCountries = catalog.flatMap(::countriesOf).distinct()

        fun addQuestion() {
            val wantOwned = owned.isNotEmpty() && (unowned.isEmpty() || rnd.nextInt(PERCENT) < Cfg.OWNED_SUBJECT_PERCENT)
            val question = if (wantOwned) {
                ownedQuestion() ?: unownedQuestion()
            } else {
                unownedQuestion() ?: ownedQuestion()
            }
            // 공룡이 아주 적은 데이터(테스트)에서만 온다: 같은 문제가 겹쳐도 3문제를 채운다.
            questions += question ?: catalog[rnd.nextInt(catalog.size)].let { period(it, it.id in ownedIds) }
        }

        private val usedSubjects: Set<String> get() = questions.mapNotNullTo(mutableSetOf()) { it.subjectSpeciesId }

        /** 아직 안 낸 유형부터, 그 안에서 아직 안 물어본 공룡부터. */
        private fun ownedQuestion(): QuizQuestion? {
            val usedTypes = questions.map { it.type }.toSet()
            val subjects = usedSubjects
            val types = rnd.shuffled(QuizType.entries).sortedBy { it in usedTypes }
            val species = rnd.shuffled(owned).sortedBy { it.id in subjects }
            for (type in types) {
                for (s in species) {
                    val q = build(type, s) ?: continue
                    if (questions.none { it.isSameAs(q) }) return q
                }
            }
            return null
        }

        private fun unownedQuestion(): QuizQuestion? {
            val subjects = usedSubjects
            return rnd.shuffled(unowned).sortedBy { it.id in subjects }
                .map { period(it, owned = false) }
                .firstOrNull { q -> questions.none { it.isSameAs(q) } }
        }

        private fun build(type: QuizType, s: DinosaurSpecies): QuizQuestion? = when (type) {
            QuizType.PERIOD -> period(s, owned = true)
            QuizType.DIET -> diet(s)
            QuizType.SIZE -> size(s)
            QuizType.SILHOUETTE -> silhouette(s)
            QuizType.REGION -> region(s)
            QuizType.ABILITY -> ability(s)
        }

        private fun period(s: DinosaurSpecies, owned: Boolean) = question(
            type = QuizType.PERIOD,
            subject = s,
            owned = owned,
            options = Period.entries.map { QuizOption.PeriodOption(it) },
            answer = QuizOption.PeriodOption(s.period),
        )

        private fun diet(s: DinosaurSpecies) = question(
            type = QuizType.DIET,
            subject = s,
            owned = true,
            options = Diet.entries.map { QuizOption.DietOption(it) },
            answer = QuizOption.DietOption(s.diet),
        )

        private fun region(s: DinosaurSpecies): QuizQuestion? {
            val countries = countriesOf(s)
            val answer = countries.firstOrNull() ?: return null
            val pool = allCountries - countries.toSet()
            if (pool.size < Cfg.MIN_CHOICES - 1) return null
            val options = rnd.shuffled(rnd.shuffled(pool).take(Cfg.REGION_CHOICES - 1) + answer)
            return question(QuizType.REGION, s, owned = true, options.map { QuizOption.RegionOption(it) }, QuizOption.RegionOption(answer))
        }

        private fun silhouette(s: DinosaurSpecies): QuizQuestion? =
            speciesChoice(QuizType.SILHOUETTE, s, candidates = owned.filter { it.id != s.id })

        private fun ability(s: DinosaurSpecies): QuizQuestion? {
            val mine = abilities[s.id] ?: return null
            // 설명이 같은 능력(같은 종류)끼리는 보기로 함께 내지 않는다 → 정답이 하나뿐.
            val candidates = owned.filter { other ->
                val theirs = abilities[other.id]
                other.id != s.id && theirs != null && theirs.description != mine.description
            }
            return speciesChoice(QuizType.ABILITY, s, candidates)
        }

        private fun speciesChoice(type: QuizType, s: DinosaurSpecies, candidates: List<DinosaurSpecies>): QuizQuestion? {
            if (candidates.size < Cfg.MIN_CHOICES - 1) return null
            val picked = rnd.shuffled(candidates).take(Cfg.SPECIES_CHOICES - 1)
            val options = rnd.shuffled(picked + s).map { QuizOption.SpeciesOption(it.id) }
            return question(type, s, owned = true, options, QuizOption.SpeciesOption(s.id))
        }

        private fun size(s: DinosaurSpecies): QuizQuestion? {
            val partner = rnd.shuffled(owned.filter { it.id != s.id })
                .firstOrNull { abs(sizeOf(it) - sizeOf(s)) >= Cfg.SIZE_MIN_DIFFERENCE_METERS } ?: return null
            val bigger = if (sizeOf(s) > sizeOf(partner)) s else partner
            val options = rnd.shuffled(listOf(s, partner)).map { QuizOption.SpeciesOption(it.id) }
            return QuizQuestion(
                type = QuizType.SIZE,
                subjectSpeciesId = null,
                subjectOwned = true,
                options = options,
                answerIndex = options.indexOf(QuizOption.SpeciesOption(bigger.id)),
                factSpeciesId = bigger.id,
                factIndex = factIndexOf(bigger),
            )
        }

        private fun question(
            type: QuizType,
            subject: DinosaurSpecies,
            owned: Boolean,
            options: List<QuizOption>,
            answer: QuizOption,
        ) = QuizQuestion(
            type = type,
            subjectSpeciesId = subject.id,
            subjectOwned = owned,
            options = options,
            answerIndex = options.indexOf(answer),
            factSpeciesId = subject.id,
            factIndex = if (owned) factIndexOf(subject) else null,
        )

        private fun factIndexOf(s: DinosaurSpecies): Int? = s.facts.takeIf { it.isNotEmpty() }?.let { rnd.nextInt(it.size) }

        /** 같은 유형 + 같은 공룡(크기 비교는 같은 두 공룡) = 같은 문제. */
        private fun QuizQuestion.isSameAs(other: QuizQuestion): Boolean =
            type == other.type && if (type == QuizType.SIZE) {
                options.toSet() == other.options.toSet()
            } else {
                subjectSpeciesId == other.subjectSpeciesId
            }
    }

    private const val PERCENT = 100

    /** 퀴즈용 날짜 시드 소금(미션과 다른 수열). 밸런스 수치가 아니다. */
    private const val SEED_SALT = 13_001L
}
