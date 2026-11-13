package com.dinohatchery.feature.minigame.character

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.domain.model.SelectCharacterResult
import com.dinohatchery.domain.usecase.ObserveCharacterRosterUseCase
import com.dinohatchery.domain.usecase.SelectPlayCharacterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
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
    private val selectPlayCharacter: SelectPlayCharacterUseCase,
    private val soundManager: SoundManager,
    private val hapticManager: HapticManager,
) : ViewModel() {

    val uiState: StateFlow<CharacterSelectUiState> = observeRoster()
        .map { it.toUiState() }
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
                soundManager.play(SoundEffect.Roar(card.soundRes))
                hapticManager.perform(HapticType.TAP)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
