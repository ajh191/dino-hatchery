package com.dinohatchery.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.core.sound.SoundScene
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.usecase.ObserveDailyMissionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** 앱을 켤 때 처음 보여 줄 화면. */
enum class AppStart {
    /** 0.0 시작 화면(첫 실행·로그아웃 뒤). */
    START,

    /** 1.0 부화장(하단 탭). */
    MAIN,
}

/**
 * 공통 Scaffold(상단 재화바)와 시작 화면 여부의 상태.
 * @param wallet null 이면 아직 불러오는 중.
 * @param startScreenDone null 이면 계정 상태를 불러오는 중. false 면 시작 화면(0.0)을 보여야 한다(첫 실행·로그아웃 뒤).
 * @param hasMissionReward 오늘의 미션에 받을 보상이 있다 → 상단 바 미션 아이콘에 빨간 점(FN-ECON-002).
 */
data class DinoAppUiState(
    val wallet: Wallet? = null,
    val startScreenDone: Boolean? = null,
    val hasMissionReward: Boolean = false,
)

/**
 * 앱 공통 크롬(상단 바)·배경 음악·시작 화면 판단용 ViewModel.
 * 결정: 상태를 바꾸지 않는 단순 조회는 Repository 를 직접 구독하고, 상태 변경 로직은 UseCase 로 분리한다.
 */
@HiltViewModel
class DinoAppViewModel @Inject constructor(
    walletRepository: WalletRepository,
    authRepository: AuthRepository,
    observeDailyMissions: ObserveDailyMissionsUseCase,
    private val soundManager: SoundManager,
) : ViewModel() {

    val uiState: StateFlow<DinoAppUiState> = combine(
        walletRepository.wallet.map<Wallet, Wallet?> { it }.onStart { emit(null) },
        authRepository.account.map<AccountState, Boolean?> { it.startScreenDone }.onStart { emit(null) },
        // 미션을 못 읽어도 상단 바는 그대로(빨간 점만 없음). 자정이 지나면 새 미션 기준으로 바뀐다.
        observeDailyMissions().map { it.hasClaimable }.onStart { emit(false) }.catch { emit(false) },
    ) { wallet, startScreenDone, hasMissionReward ->
        DinoAppUiState(wallet = wallet, startScreenDone = startScreenDone, hasMissionReward = hasMissionReward)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DinoAppUiState(),
    )

    /**
     * 앱을 켤 때 첫 화면 (명세 0.2: 한 번 고른 뒤에는 시작 화면 없이 바로 메인). null 이면 아직 계정 상태를 읽는 중.
     * 결정(D-177): 처음 읽은 값으로 한 번만 정한다 → NavHost 그래프가 다시 만들어지지 않는다. 그 뒤의 변화(게스트로 시작, 로그아웃)는
     * 화면 이동으로 처리한다.
     */
    val startDestination: StateFlow<AppStart?> = flow {
        emit(if (authRepository.account.first().startScreenDone) AppStart.MAIN else AppStart.START)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    /**
     * 화면이 바뀌었다 → 그 화면의 소리 장면: 배경 음악(같은 곡이면 이어서, 다르면 0.5초 크로스페이드) +
     * 효과음 묶음 미리 불러오기/해제 (명세 14-2, 14-6). 설정의 BGM ON/OFF·음량은 SoundManager 가 따른다.
     */
    fun onSceneChanged(scene: SoundScene) {
        soundManager.setScene(scene)
    }

    /** 공통 UI 소리 (버튼·탭·팝업·스위치). 효과음이 꺼져 있으면 SoundManager 가 내지 않는다. */
    fun playUiSound(key: SoundKey) {
        soundManager.play(key)
    }

    private companion object {
        /** 화면 회전 등 짧은 구성 변경 동안 구독을 유지하는 시간. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
