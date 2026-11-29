package com.dinohatchery.feature.quiz

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.affection.AffectionCalculator
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.quiz.QuizOption
import com.dinohatchery.domain.quiz.QuizQuestion
import com.dinohatchery.domain.quiz.QuizType

/** 보기 하나(화면용). 시대·식성 글자는 화면이 strings.xml 에서 고른다. */
sealed interface QuizChoiceUi {
    data class PeriodChoice(val period: Period) : QuizChoiceUi
    data class DietChoice(val diet: Diet) : QuizChoiceUi
    data class SpeciesChoice(val speciesId: String, val name: String) : QuizChoiceUi
    data class RegionChoice(val country: String) : QuizChoiceUi
}

/**
 * 지금 보여 주는 문제.
 * @param subjectName 묻는 공룡 이름. 실루엣·능력 퀴즈처럼 이름이 답이면 문제 글에 쓰지 않는다.
 * @param abilityName 능력 퀴즈의 능력 이름·설명(명세 12절).
 * @param fact 틀렸을 때 보여 줄 정답 공룡의 상식 한 줄. null 이면 미획득 공룡이라 "부화시키면 더 알 수 있어요".
 */
data class QuizQuestionUi(
    val index: Int,
    val type: QuizType,
    val subjectSpeciesId: String?,
    val subjectName: String?,
    val subjectOwned: Boolean,
    val abilityName: String? = null,
    val abilityDescription: String? = null,
    val choices: List<QuizChoiceUi>,
    val answerIndex: Int,
    val fact: String?,
)

/** 답한 결과. 다음 문제로 넘어가기 전까지 보여 준다. */
data class QuizFeedbackUi(val selectedIndex: Int, val correct: Boolean, val diamonds: Long)

/**
 * 2.1.4 오늘의 공룡 퀴즈 화면 상태 (FN-ECON-001).
 * @param question 지금 문제. null 이고 불러왔으면 오늘 문제를 다 풀었다([isDone]).
 * @param showError 답을 저장하지 못했다(다시 누르면 된다).
 * @param remainingAfterThis 지금 문제를 빼고 아직 풀지 않은 문제 수.
 */
data class QuizUiState(
    val isLoading: Boolean = true,
    val dateKey: String? = null,
    val total: Int = 0,
    val question: QuizQuestionUi? = null,
    val feedback: QuizFeedbackUi? = null,
    val isAnswering: Boolean = false,
    val showError: Boolean = false,
    val correctCount: Int = 0,
    val remainingAfterThis: Int = 0,
) {
    val isDone: Boolean get() = !isLoading && question == null

    val earnedDiamonds: Long get() = correctCount * GameConfig.Quiz.DIAMONDS_PER_CORRECT

    /** 답한 이 문제가 오늘 마지막 문제인지([다음 문제] 대신 [다 풀었어요]). */
    val isLastRemaining: Boolean get() = question != null && feedback != null && remainingAfterThis == 0
}

sealed interface QuizUiEvent {
    data class ChoiceSelected(val index: Int) : QuizUiEvent
    data object NextClicked : QuizUiEvent
    data object DismissError : QuizUiEvent
}

/**
 * 도메인 문제 → 화면 문제. 공룡 이름·상식·능력 글은 정적 데이터에서 찾는다.
 * @param affectionLevels 공룡 id → 호감도 하트 단계. 오답 안내의 상식은 이미 열린 상식만 쓴다(16-4). 기록이 없으면 하트 1(상식 1).
 */
fun QuizQuestion.toUi(
    index: Int,
    species: Map<String, DinosaurSpecies>,
    abilities: Map<String, DinoAbilities>,
    affectionLevels: Map<String, Int> = emptyMap(),
): QuizQuestionUi {
    val subject = subjectSpeciesId?.let(species::get)
    val ability = if (type == QuizType.ABILITY) subjectSpeciesId?.let(abilities::get) else null
    return QuizQuestionUi(
        index = index,
        type = type,
        subjectSpeciesId = subjectSpeciesId,
        subjectName = subject?.nameKo,
        subjectOwned = subjectOwned,
        abilityName = ability?.name,
        abilityDescription = ability?.description,
        choices = options.map { option ->
            when (option) {
                is QuizOption.PeriodOption -> QuizChoiceUi.PeriodChoice(option.period)
                is QuizOption.DietOption -> QuizChoiceUi.DietChoice(option.diet)
                is QuizOption.RegionOption -> QuizChoiceUi.RegionChoice(option.country)
                is QuizOption.SpeciesOption ->
                    QuizChoiceUi.SpeciesChoice(option.speciesId, species[option.speciesId]?.nameKo ?: option.speciesId)
            }
        },
        answerIndex = answerIndex,
        fact = factIndex?.let { i ->
            species[factSpeciesId]?.let { s -> s.facts.getOrNull(openFactIndex(i, s.facts.size, affectionLevels[s.id])) }
        },
    )
}

/**
 * 오답 안내에 쓸 상식 번호(16-4 "이미 열린 상식만"). 문제를 만들 때 고른 번호([picked])가 아직 안 열렸으면
 * 열린 상식 안에서 고른다(번호를 열린 수로 나눈 나머지 → 같은 문제는 늘 같은 상식). 상식 1 은 늘 열려 있다.
 * @param level 그 공룡의 하트 단계. null 이면 하트 1.
 */
fun openFactIndex(picked: Int, factCount: Int, level: Int?): Int {
    val open = AffectionCalculator.unlockedFactCount(level ?: GameConfig.Affection.START_LEVEL, factCount).coerceAtLeast(1)
    return if (picked < open) picked else picked % open
}
