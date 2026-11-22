package com.dinohatchery.domain.quiz

import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.Period

/** [FN-ECON-001] 문제 유형. 문제 글은 화면이 유형 + 공룡 이름으로 만든다(strings.xml). */
enum class QuizType {
    /** "○○는 어느 시대에 살았을까요?" — 미획득 공룡에게 내는 유일한 유형. */
    PERIOD,

    /** "○○는 무엇을 먹었을까요?" */
    DIET,

    /** "둘 중 더 큰 공룡은?" */
    SIZE,

    /** 실루엣을 보고 이름 고르기. */
    SILHOUETTE,

    /** "○○의 화석은 어디에서 발견됐을까요?" */
    REGION,

    /** "이 능력을 가진 공룡은?" (명세 12절 능력 설명) */
    ABILITY,
}

/** 보기 하나. 같은 문제의 보기는 서로 다르다. */
sealed interface QuizOption {
    data class PeriodOption(val period: Period) : QuizOption
    data class DietOption(val diet: Diet) : QuizOption

    /** 공룡 이름 + 도트 그림. */
    data class SpeciesOption(val speciesId: String) : QuizOption

    /** 나라 이름(dinosaurs.json 의 region 에서 뽑은 글자, 예: "몽골", "대한민국"). */
    data class RegionOption(val country: String) : QuizOption
}

/**
 * 문제 하나.
 * @param subjectSpeciesId 묻는 공룡. 크기 비교는 두 공룡을 견주므로 null.
 * @param subjectOwned 묻는 공룡을 가지고 있다(컬러 그림). false 면 실루엣으로 그린다.
 * @param answerIndex [options] 안의 정답 위치.
 * @param factSpeciesId 틀렸을 때 상식 한 줄을 보여 줄 공룡(= 정답 공룡).
 * @param factIndex 그 공룡의 facts 중 보여 줄 줄. 미획득 공룡이면 null(상식은 부화시켜야 알 수 있다, D-233).
 */
data class QuizQuestion(
    val type: QuizType,
    val subjectSpeciesId: String?,
    val subjectOwned: Boolean,
    val options: List<QuizOption>,
    val answerIndex: Int,
    val factSpeciesId: String,
    val factIndex: Int?,
) {
    val answer: QuizOption get() = options[answerIndex]
}

/** 하루 치 퀴즈. */
data class DailyQuiz(
    val dateKey: String,
    val questions: List<QuizQuestion>,
)

/**
 * 오늘의 퀴즈 + 푼 기록 (QuizDayEntity).
 * @param answers 문제 번호 → 맞혔는지. 키가 없으면 아직 풀지 않았다.
 */
data class QuizDay(
    val quiz: DailyQuiz,
    val answers: Map<Int, Boolean>,
) {
    val remainingCount: Int get() = quiz.questions.indices.count { it !in answers }
}

/** 답하기 결과. */
sealed interface AnswerQuizResult {
    /** @param diamonds 받은 다이아(틀리면 0). */
    data class Answered(val correct: Boolean, val question: QuizQuestion, val diamonds: Long) : AnswerQuizResult

    /** 이미 푼 문제(한 문제는 하루에 한 번만). */
    data object AlreadyAnswered : AnswerQuizResult

    /** 그 사이 자정이 지났다 → 화면이 새 날의 문제를 보여 준다. */
    data object DayChanged : AnswerQuizResult

    data object NotFound : AnswerQuizResult
}
