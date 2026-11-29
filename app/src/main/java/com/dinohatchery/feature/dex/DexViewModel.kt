package com.dinohatchery.feature.dex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.DexFilter
import com.dinohatchery.domain.quiz.QuizDay
import com.dinohatchery.domain.usecase.ObserveCollectionRewardsUseCase
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.domain.usecase.ObserveTodayQuizUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * 2.1 도감 메인 (FN-DOCK-001·003).
 * 보유 공룡이 바뀌면(부화) Room Flow → [ObserveDexUseCase] 를 타고 카드 색·수집률이 바로 바뀐다.
 * 칩 필터는 [DexFilter] 규칙(AND 결합, 다시 누르면 전체)을 그대로 따른다.
 *
 * 도감 보상(FN-DOCK-004)은 받을 수 있는 수만 세어 [도감 보상] 버튼 뱃지로 보여 준다.
 * 오늘의 퀴즈(FN-ECON-001)는 남은 문제 수만 [오늘의 퀴즈] 버튼 뱃지로 보여 준다(자정이 지나면 다시 3).
 * 카드마다 호감도 하트 단계를 작은 하트로 보여 준다(16-5).
 *
 * 결정: 고른 칩은 ViewModel 메모리에 둔다 → 다른 탭에 다녀와도 그대로이고, 앱을 새로 켜면 기본값(전체)이다.
 */
@HiltViewModel
class DexViewModel @Inject constructor(
    observeDex: ObserveDexUseCase,
    observeCollectionRewards: ObserveCollectionRewardsUseCase,
    observeTodayQuiz: ObserveTodayQuizUseCase,
    affectionRepository: AffectionRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(DexFilter())

    /** 보상 계산이 늦거나 실패해도 도감은 먼저 보인다(뱃지만 0). */
    private val claimableCount = observeCollectionRewards()
        .map { statuses -> statuses.count { it.canClaim } }
        .onStart { emit(0) }
        .catch { emit(0) }

    /** 퀴즈를 못 만들어도 도감은 그대로 보인다(뱃지만 없음). */
    private val quizRemaining = observeTodayQuiz()
        .map<QuizDay, Int?> { it.remainingCount }
        .onStart { emit(null) }
        .catch { emit(null) }

    /** 호감도를 못 읽어도 도감은 그대로 보인다(모두 하트 1). */
    private val affections = affectionRepository.affections
        .onStart { emit(emptyMap()) }
        .catch { emit(emptyMap<String, Affection>()) }

    val uiState: StateFlow<DexUiState> = combine(
        observeDex(),
        filter,
        claimableCount,
        quizRemaining,
        affections,
    ) { dex, f, claimable, quiz, hearts ->
        dex.toUiState(f, hearts).copy(claimableRewardCount = claimable, quizRemainingCount = quiz)
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DexUiState(),
        )

    fun onEvent(event: DexUiEvent) {
        when (event) {
            is DexUiEvent.PeriodChipClicked -> filter.update { it.togglePeriod(event.period) }
            is DexUiEvent.DietChipClicked -> filter.update { it.toggleDiet(event.diet) }
            is DexUiEvent.GradeChipClicked -> filter.update { it.toggleGrade(event.grade) }
            DexUiEvent.ClearFilters -> filter.value = DexFilter()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
