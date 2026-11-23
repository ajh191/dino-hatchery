package com.dinohatchery.feature.dex.reward

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.RewardSource
import com.dinohatchery.domain.model.ClaimCollectionResult
import com.dinohatchery.domain.usecase.ClaimCollectionRewardUseCase
import com.dinohatchery.domain.usecase.ObserveCollectionRewardsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 2.3 도감 보상 (FN-DOCK-004). 보유 공룡·수령 기록(Room) → [ObserveCollectionRewardsUseCase] → 카드 목록.
 * [보상 받기] → [ClaimCollectionRewardUseCase](한 트랜잭션: 조건 확인 + 수령 표시 + 지급) → 받은 선물 팝업.
 * 받으면 Room Flow 를 타고 카드가 "받았어요" 로 바뀌고 상단 재화바도 늘어난다.
 */
@HiltViewModel
class CollectionRewardViewModel @Inject constructor(
    observeCollectionRewards: ObserveCollectionRewardsUseCase,
    private val claimCollectionReward: ClaimCollectionRewardUseCase,
    private val gameEventBus: GameEventBus,
) : ViewModel() {

    private data class ScreenState(
        val dialog: CollectionRewardDialog? = null,
        val claimingId: String? = null,
    )

    private val screen = MutableStateFlow(ScreenState())

    val uiState: StateFlow<CollectionRewardUiState> = combine(observeCollectionRewards(), screen) { statuses, s ->
        CollectionRewardUiState(
            isLoading = false,
            cards = statuses.map { it.toCardUi() },
            dialog = s.dialog,
            claimingId = s.claimingId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CollectionRewardUiState(),
    )

    fun onEvent(event: CollectionRewardUiEvent) {
        when (event) {
            is CollectionRewardUiEvent.ClaimClicked -> onClaim(event.rewardId)
            CollectionRewardUiEvent.DismissDialog -> screen.update { it.copy(dialog = null) }
        }
    }

    private fun onClaim(rewardId: String) {
        val s = screen.value
        if (s.claimingId != null || s.dialog != null) return // 연타 → 한 번만 받는다.
        screen.update { it.copy(claimingId = rewardId) }
        viewModelScope.launch {
            val dialog = try {
                when (val result = claimCollectionReward(rewardId)) {
                    is ClaimCollectionResult.Claimed -> {
                        gameEventBus.send(GameEvent.RewardClaimed(RewardSource.COLLECTION))
                        CollectionRewardDialog.Claimed(rewardId, result.reward)
                    }
                    // 이미 받았으면 카드가 곧 "받았어요" 로 바뀐다. 따로 알리지 않는다.
                    ClaimCollectionResult.AlreadyClaimed, ClaimCollectionResult.NotFound -> null
                    ClaimCollectionResult.NotReady -> CollectionRewardDialog.NotReady
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CollectionRewardDialog.Failed
            }
            screen.update { it.copy(claimingId = null, dialog = dialog) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
