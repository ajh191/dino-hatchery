package com.dinohatchery.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.sound.BgmTrack
import com.dinohatchery.core.sound.SoundManager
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
 * 앱 공통 크롬(상단 바)·배경 음악용 ViewModel.
 * 결정: 상태를 바꾸지 않는 단순 조회는 Repository 를 직접 구독하고, 상태 변경 로직은 UseCase 로 분리한다.
 */
@HiltViewModel
class DinoAppViewModel @Inject constructor(
    walletRepository: WalletRepository,
    private val soundManager: SoundManager,
) : ViewModel() {

    val uiState: StateFlow<DinoAppUiState> = walletRepository.wallet
        .map { DinoAppUiState(wallet = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DinoAppUiState(),
        )

    /**
     * 화면이 바뀌었다 → 그 화면의 배경 음악 (FN-SYS-002: 설정의 BGM ON/OFF·음량은 SoundManager 가 따른다).
     * 결정: 미니게임을 하는 화면은 게임 곡, 나머지(부화장·도감·로비·상점·설정)는 메인 곡.
     */
    fun onScreenChanged(isMiniGamePlay: Boolean) {
        soundManager.setBgm(if (isMiniGamePlay) BgmTrack.GAME else BgmTrack.MAIN)
    }

    private companion object {
        /** 화면 회전 등 짧은 구성 변경 동안 구독을 유지하는 시간. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
