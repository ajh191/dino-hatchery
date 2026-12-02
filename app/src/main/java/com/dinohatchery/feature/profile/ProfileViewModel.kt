package com.dinohatchery.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.ProfileRoster
import com.dinohatchery.domain.model.SelectProfileResult
import com.dinohatchery.domain.model.toProfile
import com.dinohatchery.domain.usecase.ObserveProfileUseCase
import com.dinohatchery.domain.usecase.SelectProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 프로필 화면 상태 (FN-SYS-006). [roster] 가 null 이면 아직 불러오는 중.
 * @param showLockedHint 방금 미획득 공룡을 눌렀다 → "알을 부화시키면 고를 수 있어요!" 를 잠깐 보여 준다.
 */
data class ProfileUiState(
    val account: AccountProfile? = null,
    val roster: ProfileRoster? = null,
    val showLockedHint: Boolean = false,
)

sealed interface ProfileUiEvent {
    /** 공룡 칸을 눌렀다(보유·미획득 모두). */
    data class DinoClicked(val speciesId: String) : ProfileUiEvent

    /** 화면을 떠났다(뒤로 가기·[계정 관리]) → 돌아왔을 때 안내가 남아 있지 않게 지운다. */
    data object Closed : ProfileUiEvent
}

/** 프로필 화면. 보유 여부는 [SelectProfileUseCase] 가 다시 확인하고, 여기서는 안내 문구의 타이밍만 다룬다. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    authRepository: AuthRepository,
    observeProfile: ObserveProfileUseCase,
    private val selectProfile: SelectProfileUseCase,
) : ViewModel() {

    private val showLockedHint = MutableStateFlow(false)
    private var hintJob: Job? = null

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.account,
        observeProfile(),
        showLockedHint,
    ) { account, roster, hint ->
        ProfileUiState(account = account.toProfile(), roster = roster, showLockedHint = hint)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ProfileUiState(),
    )

    fun onEvent(event: ProfileUiEvent) {
        when (event) {
            is ProfileUiEvent.DinoClicked -> onDinoClicked(event.speciesId)
            ProfileUiEvent.Closed -> hideHint()
        }
    }

    private fun onDinoClicked(speciesId: String) {
        viewModelScope.launch {
            val result = try {
                selectProfile(speciesId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 저장 실패(저장 공간 부족 등)로 앱을 멈추지 않는다. 프로필은 그대로이고 다시 누르면 된다.
                null
            }
            when (result) {
                SelectProfileResult.SELECTED -> hideHint()
                SelectProfileResult.NOT_OWNED -> showHint()
                null -> Unit
            }
        }
    }

    private fun showHint() {
        hintJob?.cancel()
        showLockedHint.value = true
        hintJob = viewModelScope.launch {
            delay(LOCKED_HINT_MILLIS)
            showLockedHint.value = false
        }
    }

    private fun hideHint() {
        hintJob?.cancel()
        showLockedHint.value = false
    }

    companion object {
        /** 미획득 안내를 보여 주는 시간(어린이가 천천히 읽을 수 있게). */
        const val LOCKED_HINT_MILLIS = 4_000L
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
