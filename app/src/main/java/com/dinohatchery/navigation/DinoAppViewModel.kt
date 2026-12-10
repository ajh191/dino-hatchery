package com.dinohatchery.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.BuildFeatures
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.core.sound.SoundScene
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.ProfileDino
import com.dinohatchery.domain.model.ProfileRoster
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.model.toProfile
import com.dinohatchery.domain.model.toProfileDino
import com.dinohatchery.domain.usecase.ContinueAsGuestUseCase
import com.dinohatchery.domain.usecase.ObserveDailyMissionsUseCase
import com.dinohatchery.domain.usecase.ObserveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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
 * 공통 Scaffold(상단 바)와 시작 화면 여부의 상태.
 * @param profile 상단 바 계정 프로필(FN-SYS-005). null 이면 아직 불러오는 중이거나 시작 화면에서 고르기 전.
 * @param profileDino 상단 바에 그릴 프로필 공룡(FN-SYS-006). null 이면 아직 불러오는 중.
 * @param wallet null 이면 아직 불러오는 중.
 * @param startScreenDone null 이면 계정 상태를 불러오는 중. false 면 시작 화면(0.0)을 보여야 한다(첫 실행·로그아웃 뒤).
 * @param hasMissionReward 오늘의 미션에 받을 보상이 있다 → 상단 바 미션 아이콘에 빨간 점(FN-ECON-002).
 */
data class DinoAppUiState(
    val profile: AccountProfile? = null,
    val profileDino: ProfileDino? = null,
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
    observeProfile: ObserveProfileUseCase,
    private val soundManager: SoundManager,
    continueAsGuest: ContinueAsGuestUseCase,
    features: BuildFeatures,
) : ViewModel() {

    val uiState: StateFlow<DinoAppUiState> = combine(
        walletRepository.wallet.map<Wallet, Wallet?> { it }.onStart { emit(null) },
        // 로그인·로그아웃·계정 연결이 저장되는 즉시 프로필과 시작 화면 여부가 함께 바뀐다(FN-SYS-003·005).
        // 결정(D-320): 게스트 빌드에는 시작 화면이 없다 → 늘 "고른 뒤" 로 본다. 아래 startDestination 이 게스트로 저장하기 전의
        // 값(false)이 흘러와도 앱이 시작 화면으로 옮기지 않는다(DinoAppContent 의 로그아웃 처리).
        authRepository.account
            .map<AccountState, AccountState?> { if (features.cloudSave) it else it.copy(startScreenDone = true) }
            .onStart { emit(null) },
        // 미션을 못 읽어도 상단 바는 그대로(빨간 점만 없음). 자정이 지나면 새 미션 기준으로 바뀐다.
        observeDailyMissions().map { it.hasClaimable }.onStart { emit(false) }.catch { emit(false) },
        // 프로필 공룡을 못 읽어도 프로필 버튼은 남는다(기본 공룡). 고르거나 기록이 바뀌면 바로 바뀐다(FN-SYS-006).
        observeProfile().map<ProfileRoster, ProfileDino?> { it.current?.toProfileDino() ?: ProfileDino.DEFAULT }
            .onStart { emit(null) }
            .catch { emit(ProfileDino.DEFAULT) },
    ) { wallet, account, hasMissionReward, profileDino ->
        DinoAppUiState(
            profile = account?.toProfile(),
            profileDino = profileDino,
            wallet = wallet,
            startScreenDone = account?.startScreenDone,
            hasMissionReward = hasMissionReward,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DinoAppUiState(),
    )

    /**
     * 앱을 켤 때 첫 화면 (명세 0.2: 한 번 고른 뒤에는 시작 화면 없이 바로 메인). null 이면 아직 계정 상태를 읽는 중.
     * 결정(D-177): 처음 읽은 값으로 한 번만 정한다 → NavHost 그래프가 다시 만들어지지 않는다. 그 뒤의 변화(게스트로 시작, 로그아웃)는
     * 화면 이동으로 처리한다.
     * 결정(D-320): 게스트 빌드는 시작 화면 대신 [게스트로 시작하기] 를 저절로 누른 것처럼 게스트로 저장하고 메인에서 시작한다.
     * 저장에 실패해도(저장 공간 부족 등) 시작 화면과 똑같이 게임은 시작한다 → 다음 실행 때 다시 저장한다.
     */
    val startDestination: StateFlow<AppStart?> = flow {
        val start = when {
            authRepository.account.first().startScreenDone -> AppStart.MAIN
            features.cloudSave -> AppStart.START
            else -> {
                try {
                    continueAsGuest()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 무시
                }
                AppStart.MAIN
            }
        }
        emit(start)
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
