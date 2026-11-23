package com.dinohatchery.feature.mission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.RewardSource
import com.dinohatchery.domain.model.ClaimMissionResult
import com.dinohatchery.domain.model.DailyMissionBoard
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.usecase.ClaimDailyBonusUseCase
import com.dinohatchery.domain.usecase.ClaimMissionUseCase
import com.dinohatchery.domain.usecase.ObserveDailyMissionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 6.0 일일 미션 (FN-ECON-002). 미션은 [ObserveDailyMissionsUseCase] 가 자정마다 새로 바꿔 준다.
 * [받기] 는 UseCase 가 한 번만 주는지 확인하고, 여기서는 연타 막기·연출·안내만 한다.
 */
@HiltViewModel
class MissionViewModel @Inject constructor(
    observeDailyMissions: ObserveDailyMissionsUseCase,
    walletRepository: WalletRepository,
    private val claimMission: ClaimMissionUseCase,
    private val claimDailyBonus: ClaimDailyBonusUseCase,
    private val gameEventBus: GameEventBus,
) : ViewModel() {

    private data class ScreenState(val claimingKey: Int? = null, val dialog: MissionDialog? = null)

    private val screen = MutableStateFlow(ScreenState())

    // 구독자가 없을 때(화면이 멈춤) 생긴 연출은 버린다.
    private val _effects = MutableSharedFlow<MissionClaimEffect>(
        extraBufferCapacity = EFFECT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<MissionClaimEffect> = _effects.asSharedFlow()

    private sealed interface BoardLoad {
        data object Loading : BoardLoad
        data class Loaded(val board: DailyMissionBoard?) : BoardLoad
    }

    val uiState: StateFlow<MissionUiState> = combine(
        observeDailyMissions().map<DailyMissionBoard, BoardLoad> { BoardLoad.Loaded(it) }
            .onStart { emit(BoardLoad.Loading) }
            .catch { emit(BoardLoad.Loaded(null)) },
        walletRepository.wallet.map<Wallet, Wallet?> { it }.onStart { emit(null) },
        screen,
    ) { load, wallet, s ->
        MissionUiState(
            isLoading = load is BoardLoad.Loading,
            board = (load as? BoardLoad.Loaded)?.board,
            diamond = wallet?.diamond,
            claimingKey = s.claimingKey,
            dialog = s.dialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MissionUiState(),
    )

    fun onEvent(event: MissionUiEvent) {
        when (event) {
            is MissionUiEvent.ClaimMission -> claim(event.slot) { dateKey -> claimMission(dateKey, event.slot) }
            MissionUiEvent.ClaimBonus -> claim(MissionUiState.BONUS_KEY) { dateKey -> claimDailyBonus(dateKey) }
            MissionUiEvent.DismissDialog -> screen.update { it.copy(dialog = null) }
        }
    }

    private fun claim(key: Int, action: suspend (dateKey: String) -> ClaimMissionResult) {
        val dateKey = uiState.value.board?.dateKey ?: return
        if (screen.value.claimingKey != null) return
        screen.update { it.copy(claimingKey = key) }
        viewModelScope.launch {
            val result = try {
                action(dateKey)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            when (result) {
                is ClaimMissionResult.Claimed -> {
                    val source = if (key == MissionUiState.BONUS_KEY) RewardSource.MISSION_BONUS else RewardSource.MISSION
                    gameEventBus.send(GameEvent.RewardClaimed(source))
                    _effects.tryEmit(MissionClaimEffect(key = key, diamonds = result.diamonds))
                }
                ClaimMissionResult.DayChanged -> screen.update { it.copy(dialog = MissionDialog.DayChanged) }
                // 이미 받았거나 아직이면 화면이 곧 바른 상태로 바뀐다(Room Flow).
                ClaimMissionResult.AlreadyClaimed, ClaimMissionResult.NotReady -> Unit
                null -> screen.update { it.copy(dialog = MissionDialog.ClaimFailed) }
            }
            screen.update { it.copy(claimingKey = null) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val EFFECT_BUFFER = 8
    }
}
