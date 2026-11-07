package com.dinohatchery.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.Wallet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** 공통 Scaffold(상단 재화바)의 상태. [wallet] 이 null 이면 아직 불러오는 중. */
data class DinoAppUiState(
    val wallet: Wallet? = null,
)

/**
 * 앱 공통 크롬(상단 바)용 ViewModel.
 * 결정: 상태를 바꾸지 않는 단순 조회는 Repository 를 직접 구독하고, 상태 변경 로직은 UseCase 로 분리한다.
 */
@HiltViewModel
class DinoAppViewModel @Inject constructor(
    walletRepository: WalletRepository,
) : ViewModel() {

    val uiState: StateFlow<DinoAppUiState> = walletRepository.wallet
        .map { DinoAppUiState(wallet = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DinoAppUiState(),
        )

    private companion object {
        /** 화면 회전 등 짧은 구성 변경 동안 구독을 유지하는 시간. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
