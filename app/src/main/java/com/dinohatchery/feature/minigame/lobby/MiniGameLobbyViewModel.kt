package com.dinohatchery.feature.minigame.lobby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunGoal
import com.dinohatchery.domain.usecase.ObservePlayCharacterUseCase
import com.dinohatchery.domain.usecase.ObserveRunGoalUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** 로비에 보여 줄 플레이 캐릭터. */
data class PlayCharacterUi(
    val name: String,
    /** 공룡 id = 도트 그림 id. */
    val speciesId: String,
    val grade: EggGrade,
)

/** 3.1 게임 로비 화면 상태. */
data class MiniGameLobbyUiState(
    val isLoading: Boolean = true,
    /** null 이면 캐릭터 정보를 찾지 못했다(카탈로그 오류). 게임은 할 수 있다. */
    val character: PlayCharacterUi? = null,
    /** 공룡 러닝 최고 기록(m). 0 이면 기록 없음. */
    val runnerBestScore: Long = 0,
    /** 운석 부수기 최고 기록 = 가장 빨리 부순 시간(ms). null 이면 아직 부순 적 없음. */
    val meteorBestClearMillis: Long? = null,
    /** 러닝 "다음 기록 목표"(FN-ECON-003). null 이면 불러오는 중. */
    val runGoal: RunGoal? = null,
)

/** 3.1 게임 로비. 상태를 바꾸지 않는 조회라 저장소를 바로 구독한다(D-013). */
@HiltViewModel
class MiniGameLobbyViewModel @Inject constructor(
    observePlayCharacter: ObservePlayCharacterUseCase,
    miniGameRecordRepository: MiniGameRecordRepository,
    observeRunGoal: ObserveRunGoalUseCase,
) : ViewModel() {

    val uiState: StateFlow<MiniGameLobbyUiState> = combine(
        observePlayCharacter(),
        miniGameRecordRepository.bestScore(MiniGameType.RUNNER),
        miniGameRecordRepository.bestScore(MiniGameType.METEOR),
        observeRunGoal(),
    ) { species, runnerBest, meteorBest, runGoal ->
        MiniGameLobbyUiState(
            isLoading = false,
            character = species?.let { PlayCharacterUi(name = it.nameKo, speciesId = it.id, grade = it.grade) },
            runnerBestScore = runnerBest,
            meteorBestClearMillis = meteorBest.takeIf { it > 0 },
            runGoal = runGoal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MiniGameLobbyUiState(),
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
