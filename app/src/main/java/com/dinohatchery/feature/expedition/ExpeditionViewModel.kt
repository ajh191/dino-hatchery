package com.dinohatchery.feature.expedition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.core.designsystem.component.toGainUi
import com.dinohatchery.core.time.Clock
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.RewardSource
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.domain.model.CancelExpeditionResult
import com.dinohatchery.domain.model.ClaimExpeditionResult
import com.dinohatchery.domain.usecase.CancelExpeditionUseCase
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
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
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
 *
 * 16-2: 보상을 받으면 함께 간 공룡의 호감도가 오른다(AffectionTracker) → 받은 선물 팝업에 "○○와 더 친해졌어요! ♥ +2".
 * 호감도 이벤트는 팝업보다 먼저 올 수도 있어 화면 상태에 따로 모아 둔다.
 */
@HiltViewModel
class ExpeditionViewModel @Inject constructor(
    observeBoard: ObserveExpeditionBoardUseCase,
    private val claimExpeditionReward: ClaimExpeditionRewardUseCase,
    private val clock: Clock,
    private val gameEventBus: GameEventBus,
    private val cancelExpedition: CancelExpeditionUseCase,
) : ViewModel() {

    private data class ScreenState(
        val dialog: ExpeditionDialog? = null,
        val claimingId: Long? = null,
        val affectionGains: List<AffectionGainUi> = emptyList(),
    )

    /** 보상을 받는 탐험대의 공룡 이름(호감도 한 줄에 쓴다). */
    private var partyNames: Map<String, String> = emptyMap()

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
            affectionGains = s.affectionGains,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ExpeditionUiState(),
    )

    init {
        viewModelScope.launch {
            gameEventBus.events.filterIsInstance<GameEvent.AffectionGained>()
                .filter { it.source == AffectionSource.EXPEDITION }
                .collect { event ->
                    val gains = event.changes.map { it.toGainUi(partyNames[it.speciesId] ?: it.speciesId) }
                    screen.update { it.copy(affectionGains = gains) }
                }
        }
    }

    fun onEvent(event: ExpeditionUiEvent) {
        when (event) {
            is ExpeditionUiEvent.ClaimClicked -> onClaim(event.expeditionId)
            ExpeditionUiEvent.DismissDialog -> screen.update { it.copy(dialog = null, affectionGains = emptyList()) }
            is ExpeditionUiEvent.CancelClicked -> onCancelClicked(event.expeditionId)
            ExpeditionUiEvent.ConfirmCancel -> onConfirmCancel()
        }
    }

    private fun onCancelClicked(expeditionId: Long) {
        val s = screen.value
        if (s.claimingId != null || s.dialog != null) return
        val card = uiState.value.cards
            .firstOrNull { it is DestinationCardUi.InProgress && it.expeditionId == expeditionId } ?: return
        screen.update { it.copy(dialog = ExpeditionDialog.ConfirmCancel(card.destinationId, expeditionId)) }
    }

    /** 결정(D-301): 보상·호감도 없이 집으로 불러온다. 그 사이 끝났으면 팝업만 닫는다(카드가 [보상 받기] 로 바뀐다). */
    private fun onConfirmCancel() {
        val s = screen.value
        val confirm = s.dialog as? ExpeditionDialog.ConfirmCancel ?: return
        if (s.claimingId != null) return // [그만둘래요] 연타 → 한 번만.
        screen.update { it.copy(claimingId = confirm.expeditionId) }
        viewModelScope.launch {
            val dialog = try {
                when (cancelExpedition(confirm.expeditionId)) {
                    is CancelExpeditionResult.Cancelled -> ExpeditionDialog.Cancelled(confirm.destinationId)
                    CancelExpeditionResult.AlreadyFinished, CancelExpeditionResult.NotFound -> null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ExpeditionDialog.CancelFailed
            }
            screen.update { it.copy(claimingId = null, dialog = dialog) }
        }
    }

    private fun onClaim(expeditionId: Long) {
        val s = screen.value
        if (s.claimingId != null || s.dialog != null) return // 연타 → 한 번만 받는다.
        partyNames = uiState.value.cards
            .firstNotNullOfOrNull { (it as? DestinationCardUi.Finished)?.takeIf { card -> card.expeditionId == expeditionId } }
            ?.party?.associate { it.speciesId to it.name }
            .orEmpty()
        screen.update { it.copy(claimingId = expeditionId, affectionGains = emptyList()) }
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
