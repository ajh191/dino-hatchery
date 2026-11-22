package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.core.time.GameDay
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.QuizRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.quiz.AnswerQuizResult
import com.dinohatchery.domain.quiz.DailyQuiz
import com.dinohatchery.domain.quiz.QuizDay
import com.dinohatchery.domain.quiz.QuizGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

/**
 * [FN-ECON-001] 그날의 퀴즈를 만든다(날짜 시드, [QuizGenerator]). 화면과 답 확인이 같은 함수를 쓴다 → 같은 문제다.
 * 능력 정보를 읽지 못하면 능력 퀴즈만 빠진다(퀴즈는 그대로 나온다).
 */
class LoadDailyQuizUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
    private val abilityCatalog: AbilityCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(date: LocalDate): DailyQuiz {
        val catalog = catalogRepository.getAll()
        val abilities = loadAbilitiesOrEmpty(abilityCatalog)
        val dayStart = GameDay.startOfDayMillis(date, clock.zoneId())
        val ownedIds = QuizGenerator.eligibleOwnedIds(ownedDinosaurRepository.getAll(), dayStart)
        return QuizGenerator.generate(date, catalog, abilities, ownedIds)
    }
}

/**
 * 오늘의 퀴즈 + 푼 기록 구독. 자정이 지나면(앱을 켜 둔 채여도) 새 날의 문제로 바뀐다([GameDay.observeToday]).
 * 도감 [오늘의 퀴즈] 버튼의 남은 문제 수 뱃지와 퀴즈 화면이 함께 쓴다.
 */
class ObserveTodayQuizUseCase @Inject constructor(
    private val loadDailyQuiz: LoadDailyQuizUseCase,
    private val quizRepository: QuizRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<QuizDay> = GameDay.observeToday(clock).flatMapLatest { date ->
        flow {
            val quiz = loadDailyQuiz(date)
            emitAll(quizRepository.answers(quiz.dateKey).map { answers -> QuizDay(quiz, answers) })
        }
    }
}

/**
 * 퀴즈 답하기 (FN-ECON-001). 한 트랜잭션에서 푼 기록(같은 문제는 한 번만, QuizDayEntity 키) + 맞히면 다이아 지급.
 *
 * - 화면이 보낸 정답 여부를 믿지 않고 그날 문제를 다시 만들어 확인한다.
 * - [dateKey] 가 오늘이 아니면(문제를 보는 사이 자정이 지남) 기록하지 않는다 → 화면이 새 날 문제를 보여 준다.
 * - 처음 푼 답일 때만 미션 이벤트(QuizAnswered)를 보낸다.
 * - 오늘이 아닌 날의 기록은 이때 지운다(오늘 것만 남긴다).
 */
class AnswerQuizUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val loadDailyQuiz: LoadDailyQuizUseCase,
    private val quizRepository: QuizRepository,
    private val grantReward: GrantRewardUseCase,
    private val gameEventBus: GameEventBus,
    private val clock: Clock,
) {
    suspend operator fun invoke(dateKey: String, questionIndex: Int, choiceIndex: Int): AnswerQuizResult {
        val today = GameDay.today(clock)
        if (GameDay.keyOf(today) != dateKey) return AnswerQuizResult.DayChanged
        val question = loadDailyQuiz(today).questions.getOrNull(questionIndex) ?: return AnswerQuizResult.NotFound
        if (choiceIndex !in question.options.indices) return AnswerQuizResult.NotFound
        val correct = choiceIndex == question.answerIndex
        val diamonds = if (correct) GameConfig.Quiz.DIAMONDS_PER_CORRECT else 0L
        val result = transactionRunner {
            quizRepository.deleteOtherDays(dateKey)
            if (!quizRepository.recordAnswer(dateKey, questionIndex, correct)) {
                AnswerQuizResult.AlreadyAnswered
            } else {
                if (diamonds > 0) grantReward(Reward.Diamond(diamonds), EggSource.REWARD)
                AnswerQuizResult.Answered(correct = correct, question = question, diamonds = diamonds)
            }
        }
        if (result is AnswerQuizResult.Answered) gameEventBus.send(GameEvent.QuizAnswered(correct))
        return result
    }
}

/** 능력 정보를 읽지 못하면 빈 맵(능력 퀴즈·능력 미션만 빠진다). 취소는 그대로 전한다. */
internal suspend fun loadAbilitiesOrEmpty(abilityCatalog: AbilityCatalogRepository): Map<String, DinoAbilities> = try {
    abilityCatalog.getAll()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    emptyMap()
}
