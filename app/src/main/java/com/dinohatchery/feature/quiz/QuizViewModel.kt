package com.dinohatchery.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.quiz.AnswerQuizResult
import com.dinohatchery.domain.quiz.QuizDay
import com.dinohatchery.domain.usecase.AnswerQuizUseCase
import com.dinohatchery.domain.usecase.ObserveTodayQuizUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 2.1.4 오늘의 공룡 퀴즈 (FN-ECON-001). 문제·채점·지급은 UseCase 가 하고, 여기서는 지금 문제 고르기와 답한 뒤 보여 주기만 한다.
 *
 * - 지금 문제 = 아직 풀지 않은 첫 문제. 답하면 [다음 문제] 를 누를 때까지 그 문제와 결과를 보여 준다.
 * - 자정이 지나면 새 날의 문제로 바뀌고, 보여 주던 결과는 지난 날 것이라 버린다.
 */
@HiltViewModel
class QuizViewModel @Inject constructor(
    observeTodayQuiz: ObserveTodayQuizUseCase,
    catalogRepository: DinosaurCatalogRepository,
    abilityCatalog: AbilityCatalogRepository,
    private val answerQuiz: AnswerQuizUseCase,
    affectionRepository: AffectionRepository,
) : ViewModel() {

    private data class Feedback(val dateKey: String, val questionIndex: Int, val ui: QuizFeedbackUi)

    private data class Session(
        val feedback: Feedback? = null,
        val isAnswering: Boolean = false,
        val showError: Boolean = false,
    )

    private val session = MutableStateFlow(Session())

    private data class StaticData(val species: Map<String, DinosaurSpecies>, val abilities: Map<String, DinoAbilities>)

    private val staticData = flow {
        val abilities = try {
            abilityCatalog.getAll()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
        emit(StaticData(catalogRepository.getAll().associateBy { it.id }, abilities))
    }

    /** 16-4 오답 안내는 열린 상식만: 공룡 id → 하트 단계. 못 읽으면 모두 하트 1(상식 1 만). */
    private val affectionLevels = affectionRepository.affections
        .map { all -> all.mapValues { it.value.level } }
        .onStart { emit(emptyMap()) }
        .catch { emit(emptyMap()) }

    val uiState: StateFlow<QuizUiState> = combine(observeTodayQuiz(), staticData, session, affectionLevels) { day, data, s, levels ->
        day.toUiState(data, s, levels)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = QuizUiState(),
    )

    fun onEvent(event: QuizUiEvent) {
        when (event) {
            is QuizUiEvent.ChoiceSelected -> answer(event.index)
            QuizUiEvent.NextClicked -> session.update { it.copy(feedback = null) }
            QuizUiEvent.DismissError -> session.update { it.copy(showError = false) }
        }
    }

    private fun answer(choiceIndex: Int) {
        val state = uiState.value
        val question = state.question ?: return
        val dateKey = state.dateKey ?: return
        if (state.feedback != null || session.value.isAnswering) return
        session.update { it.copy(isAnswering = true, showError = false) }
        viewModelScope.launch {
            val result = try {
                answerQuiz(dateKey, question.index, choiceIndex)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            session.update { s ->
                when (result) {
                    is AnswerQuizResult.Answered -> {
                        s.copy(
                            isAnswering = false,
                            feedback = Feedback(
                                dateKey = dateKey,
                                questionIndex = question.index,
                                ui = QuizFeedbackUi(choiceIndex, result.correct, result.diamonds),
                            ),
                        )
                    }
                    // 이미 풀었거나 날짜가 바뀌었으면 기록 흐름이 곧 바른 문제로 바꿔 준다.
                    AnswerQuizResult.AlreadyAnswered, AnswerQuizResult.DayChanged, AnswerQuizResult.NotFound ->
                        s.copy(isAnswering = false)
                    null -> s.copy(isAnswering = false, showError = true)
                }
            }
        }
    }

    private fun QuizDay.toUiState(data: StaticData, s: Session, levels: Map<String, Int>): QuizUiState {
        val feedback = s.feedback?.takeIf { it.dateKey == quiz.dateKey }
        val index = feedback?.questionIndex ?: quiz.questions.indices.firstOrNull { it !in answers }
        val question = index?.let { quiz.questions.getOrNull(it) }
        return QuizUiState(
            isLoading = false,
            dateKey = quiz.dateKey,
            total = quiz.questions.size,
            question = question?.toUi(index, data.species, data.abilities, levels),
            feedback = feedback?.ui,
            isAnswering = s.isAnswering,
            showError = s.showError,
            correctCount = answers.values.count { it },
            remainingAfterThis = quiz.questions.indices.count { it !in answers && it != index },
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
