package com.dinohatchery.feature.expedition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.time.Clock
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.RewardSource
import com.dinohatchery.domain.model.ClaimExpeditionResult
import com.dinohatchery.domain.usecase.ClaimExpeditionRewardUseCase
import com.dinohatchery.domain.usecase.ObserveExpeditionBoardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 4.2 탐험하기 (FN-SHOP-003). 탐험 판(Room) + 1초마다 지금 시각 → 탐험지 카드 3장.
 * [보상 받기] → [ClaimExpeditionRewardUseCase](한 트랜잭션: 수령 표시 + 지급) → 받은 선물 팝업.
 *
 * 결정(D-156): 남은 시간은 화면을 보는 동안만 1초마다 다시 센다(구독이 없으면 멈춤).
 * 끝나는 순간 카드가 저절로 [보상 받기] 로 바뀐다. 기기 시간을 앞으로 돌려도 다음 초에 바로 반영된다.
 */
@HiltViewModel
class ExpeditionViewModel @Inject constructor(
    observeBoard: ObserveExpeditionBoardUseCase,
    private val claimExpeditionReward: ClaimExpeditionRewardUseCase,
    private val clock: Clock,
    private val gameEventBus: GameEventBus,
) : ViewModel() {

    private data class ScreenState(
        val dialog: ExpeditionDialog? = null,
        val claimingId: Long? = null,
    )

    private val screen = MutableStateFlow(ScreenState())

    private val now: Flow<Long> = flow {
        while (true) {
            emit(clock.nowMillis())
            delay(TICK_MILLIS)
        }
    }

    val uiState: StateFlow<ExpeditionUiState> = combine(observeBoard(), now, screen) { board, now, s ->
        ExpeditionUiState(
            isLoading = false,
            cards = board.toCards(now),
            dialog = s.dialog,
            claimingId = s.claimingId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ExpeditionUiState(),
    )

    fun onEvent(event: ExpeditionUiEvent) {
        when (event) {
            is ExpeditionUiEvent.ClaimClicked -> onClaim(event.expeditionId)
            ExpeditionUiEvent.DismissDialog -> screen.update { it.copy(dialog = null) }
        }
    }

    private fun onClaim(expeditionId: Long) {
        val s = screen.value
        if (s.claimingId != null || s.dialog != null) return // 연타 → 한 번만 받는다.
        screen.update { it.copy(claimingId = expeditionId) }
        viewModelScope.launch {
            val dialog = try {
                when (val result = claimExpeditionReward(expeditionId)) {
                    is ClaimExpeditionResult.Claimed -> {
                        gameEventBus.send(GameEvent.RewardClaimed(RewardSource.EXPEDITION))
                        ExpeditionDialog.Claimed(result.expedition.destinationId, result.rewards)
                    }
                    // 아직 안 끝났으면(기기 시간을 되돌림) 카드가 다시 남은 시간을 보여 준다. 이미 받았으면 카드가 곧 사라진다.
                    is ClaimExpeditionResult.NotFinished, ClaimExpeditionResult.AlreadyClaimed, ClaimExpeditionResult.NotFound -> null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ExpeditionDialog.Failed
            }
            screen.update { it.copy(claimingId = null, dialog = dialog) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val TICK_MILLIS = 1_000L
    }
}
