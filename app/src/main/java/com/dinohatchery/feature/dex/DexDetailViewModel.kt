package com.dinohatchery.feature.dex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * 2.2 공룡 상세 (FN-DOCK-002).
 * 결정: 공룡 id 는 라우트에서 꺼내 assisted injection 으로 받는다. SavedStateHandle.toRoute 는 Bundle 이 필요해
 * JVM 단위 테스트가 안 되기 때문이다.
 */
@HiltViewModel(assistedFactory = DexDetailViewModel.Factory::class)
class DexDetailViewModel @AssistedInject constructor(
    @Assisted speciesId: String,
    observeDex: ObserveDexUseCase,
    private val soundManager: SoundManager,
) : ViewModel() {

    // 상세를 보는 중에 부화해도(예: 자동 망치) 실루엣 → 컬러로 바로 바뀐다.
    val uiState: StateFlow<DexDetailUiState> = observeDex()
        .map { dex -> dex.entry(speciesId).toDetailUiState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DexDetailUiState.Loading,
        )

    fun onEvent(event: DexDetailUiEvent) {
        when (event) {
            DexDetailUiEvent.ImageTapped -> roar()
        }
    }

    /** 효과음 OFF 면 SoundManager 가 재생하지 않는다. 결정: 미획득 공룡은 울음소리도 비밀이다(시대만 공개). */
    private fun roar() {
        val state = uiState.value as? DexDetailUiState.Discovered ?: return
        soundManager.play(SoundEffect.Roar(state.species.soundRes))
    }

    @AssistedFactory
    interface Factory {
        fun create(speciesId: String): DexDetailViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
