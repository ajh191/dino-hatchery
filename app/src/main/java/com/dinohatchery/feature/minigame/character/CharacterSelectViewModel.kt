package com.dinohatchery.feature.minigame.character

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.SelectCharacterResult
import com.dinohatchery.domain.usecase.ObserveCharacterRosterUseCase
import com.dinohatchery.domain.usecase.SelectPlayCharacterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 3.2.1 캐릭터 선택 (FN-GAME-003).
 * 카드를 누르면 [SelectPlayCharacterUseCase] 가 보유·탐험 여부를 다시 확인하고 바로 저장한다
 * → 로비·러너가 같은 저장값을 구독하므로 뒤로 가면 이미 바뀌어 있다.
 * 결정: 고르면 그 공룡의 울음소리 + 짧은 진동으로 "골랐다" 를 알려 준다(도감 상세와 같은 울음소리 규칙).
 */
@HiltViewModel
class CharacterSelectViewModel @Inject constructor(
    observeRoster: ObserveCharacterRosterUseCase,
    abilityCatalog: AbilityCatalogRepository,
    private val selectPlayCharacter: SelectPlayCharacterUseCase,
    private val gameEventBus: GameEventBus,
    private val hapticManager: HapticManager,
) : ViewModel() {

    // 명세 12-2: 카드마다 능력 아이콘·이름·한 줄 설명·운석 보너스. 능력 정보(정적 json)는 한 번만 읽는다.
    // 결정: 능력 정보를 읽지 못해도 캐릭터는 고를 수 있게 빈 정보로 이어 간다.
    private val abilities = flow { emit(runCatching { abilityCatalog.getAll() }.getOrDefault(emptyMap())) }

    val uiState: StateFlow<CharacterSelectUiState> = combine(observeRoster(), abilities) { roster, abilities ->
        roster.toUiState(abilities)
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CharacterSelectUiState(),
        )

    fun onEvent(event: CharacterSelectUiEvent) {
        when (event) {
            is CharacterSelectUiEvent.CardClicked -> select(event.speciesId)
        }
    }

    private fun select(speciesId: String) {
        val card = uiState.value.cards.firstOrNull { it.speciesId == speciesId } ?: return
        if (card.isOnExpedition) return
        viewModelScope.launch {
            if (selectPlayCharacter(speciesId) == SelectCharacterResult.SELECTED) {
                gameEventBus.send(GameEvent.DinoTouched(speciesId))
                hapticManager.perform(HapticType.TAP)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
