package com.dinohatchery.feature.expedition.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.domain.logic.ExpeditionRules
import com.dinohatchery.domain.model.ExpeditionBoard
import com.dinohatchery.domain.model.StartExpeditionResult
import com.dinohatchery.domain.usecase.ObserveExpeditionBoardUseCase
import com.dinohatchery.domain.usecase.ShouldAskNotificationPermissionUseCase
import com.dinohatchery.domain.usecase.StartExpeditionUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 4.2.1 탐험 준비 (FN-SHOP-003). 탐험지 id 는 라우트에서 꺼내 assisted injection 으로 받는다(D-072 와 같은 이유).
 *
 * 공룡 카드를 누르면 고르기/빼기, 시간 칩을 누르면 시간 바꾸기 → 받을 선물이 바로 다시 계산된다.
 * [탐험 출발!] → [StartExpeditionUseCase](지금 DB 상태로 다시 확인 + 기록 + 알림 예약) → 처음이면 알림 권한 묻기 → 돌아가기.
 *
 * 결정(D-156): 고른 친구·시간은 ViewModel 메모리에만 둔다(출발하지 않고 나가면 사라진다).
 * 고른 친구가 그 사이 탐험을 떠났거나 없어지면 고른 목록에서 저절로 빠진다.
 */
@HiltViewModel(assistedFactory = ExpeditionSetupViewModel.Factory::class)
class ExpeditionSetupViewModel @AssistedInject constructor(
    @Assisted private val destinationId: String,
    observeBoard: ObserveExpeditionBoardUseCase,
    private val startExpedition: StartExpeditionUseCase,
    private val shouldAskNotificationPermission: ShouldAskNotificationPermissionUseCase,
    private val soundManager: SoundManager,
) : ViewModel() {

    private data class Selection(
        val selectedIds: List<String> = emptyList(),
        val durationHours: Int = GameConfig.Expedition.DEFAULT_DURATION_HOURS,
        val isStarting: Boolean = false,
        val dialog: ExpeditionSetupDialog? = null,
        /**
         * 출발을 누른 순간의 화면. 출발하면 판이 바로 바뀌어(고른 친구 = 탐험 중, 탐험지 = 이미 가 있음) 돌아가기 전에
         * "보낼 수 있는 친구가 없어요" 가 잠깐 보이므로, 출발하는 동안과 출발한 뒤에는 이 화면을 그대로 보여 준다.
         */
        val frozen: ExpeditionSetupUiState? = null,
    )

    private val selection = MutableStateFlow(Selection())

    /** 버튼을 눌렀을 때 읽는 최신 판. */
    private val board: StateFlow<ExpeditionBoard?> = observeBoard()
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    private val _effects = Channel<ExpeditionSetupEffect>(Channel.BUFFERED)

    /** 화면이 잠깐 멈춰 있어도(STARTED 아님) 돌아가기 요청을 잃지 않도록 Channel 로 보낸다. */
    val effects: Flow<ExpeditionSetupEffect> = _effects.receiveAsFlow()

    val uiState: StateFlow<ExpeditionSetupUiState> = combine(board, selection) { board, s ->
        when {
            s.frozen != null -> s.frozen
            board == null -> ExpeditionSetupUiState(destinationId = destinationId)
            else -> toUiState(board, s)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ExpeditionSetupUiState(destinationId = destinationId),
    )

    fun onEvent(event: ExpeditionSetupUiEvent) {
        when (event) {
            is ExpeditionSetupUiEvent.DinoClicked -> onDinoClicked(event.speciesId)
            is ExpeditionSetupUiEvent.DurationSelected -> if (event.hours in GameConfig.Expedition.DURATION_HOURS) {
                selection.update { it.copy(durationHours = event.hours) }
            }
            ExpeditionSetupUiEvent.StartClicked -> onStart()
            ExpeditionSetupUiEvent.DismissDialog -> selection.update { it.copy(dialog = null) }
        }
    }

    private fun onDinoClicked(speciesId: String) {
        val current = board.value ?: return
        val s = selection.value
        if (s.isStarting) return
        val selected = validSelection(current, s.selectedIds)
        val updated = when {
            speciesId in selected -> selected - speciesId
            selected.size >= maxSelectable(current) -> return // 자리가 없으면 아무 일 없음(카드가 흐리게 보인다).
            current.dinos.none { it.species.id == speciesId && !it.isAway } -> return
            else -> selected + speciesId
        }
        selection.update { it.copy(selectedIds = updated) }
        if (speciesId in updated) {
            current.dinos.firstOrNull { it.species.id == speciesId }
                ?.let { soundManager.play(SoundEffect.Roar(it.species.soundRes)) }
        }
    }

    private fun onStart() {
        val current = board.value ?: return
        val state = toUiState(current, selection.value)
        if (!state.canStart) return // 연타 → 한 번만 출발한다.
        selection.update { it.copy(isStarting = true, frozen = state.copy(isStarting = true)) }
        viewModelScope.launch {
            val result = try {
                startExpedition(destinationId, state.selectedIds, state.durationHours)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            when (result) {
                is StartExpeditionResult.Started -> {
                    soundManager.play(SoundEffect.Jump)
                    // FN-SYS-002: 처음 알림이 필요한 순간(탐험 출발)에 한 번만 묻는다(자동 망치와 같은 기록을 쓴다).
                    val ask = runCatching { shouldAskNotificationPermission() }.getOrDefault(false)
                    // 돌아갈 때까지 출발 직전 화면을 그대로 두고 [탐험 출발!] 은 계속 눌리지 않는다.
                    _effects.send(ExpeditionSetupEffect.Started(askNotificationPermission = ask))
                }
                is StartExpeditionResult.Rejected -> selection.update {
                    it.copy(isStarting = false, frozen = null, dialog = ExpeditionSetupDialog.StartFailed(result.error))
                }
                null -> selection.update {
                    it.copy(isStarting = false, frozen = null, dialog = ExpeditionSetupDialog.StartFailed(null))
                }
            }
        }
    }

    private fun toUiState(board: ExpeditionBoard, s: Selection): ExpeditionSetupUiState {
        val selected = validSelection(board, s.selectedIds)
        val max = maxSelectable(board)
        return ExpeditionSetupUiState(
            destinationId = destinationId,
            isLoading = false,
            dinos = board.dinos.map { choice ->
                val id = choice.species.id
                val isSelected = id in selected
                SetupDinoUi(
                    speciesId = id,
                    name = choice.species.nameKo,
                    imageRes = choice.species.imageRes,
                    grade = choice.species.grade,
                    isAway = choice.isAway,
                    isSelected = isSelected,
                    canSelect = !choice.isAway && (isSelected || selected.size < max),
                )
            },
            selectedIds = selected,
            maxSelectable = max,
            durationHours = s.durationHours,
            preview = ExpeditionRules.preview(s.durationHours, selected.size.coerceAtLeast(GameConfig.Expedition.MIN_DINOS)),
            isDestinationBusy = board.parties.any { (id, expedition) -> id == destinationId && expedition != null },
            isStarting = s.isStarting,
            dialog = s.dialog,
        )
    }

    /** 고른 친구 중 지금도 보낼 수 있는 친구만(고른 순서 유지). */
    private fun validSelection(board: ExpeditionBoard, ids: List<String>): List<String> {
        val available = board.dinos.filterNot { it.isAway }.mapTo(HashSet()) { it.species.id }
        return ids.filter { it in available }.take(maxSelectable(board))
    }

    private fun maxSelectable(board: ExpeditionBoard): Int =
        ExpeditionRules.maxSelectable(board.dinos.count { !it.isAway })

    @AssistedFactory
    interface Factory {
        fun create(destinationId: String): ExpeditionSetupViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
