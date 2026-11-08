package com.dinohatchery.feature.dex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * 2.1 도감 메인 (FN-DOCK-001).
 * 보유 공룡이 바뀌면(부화) Room Flow → [ObserveDexUseCase] 를 타고 카드 색·수집률이 바로 바뀐다.
 */
@HiltViewModel
class DexViewModel @Inject constructor(
    observeDex: ObserveDexUseCase,
) : ViewModel() {

    val uiState: StateFlow<DexUiState> = observeDex()
        .map { it.toUiState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DexUiState(),
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
