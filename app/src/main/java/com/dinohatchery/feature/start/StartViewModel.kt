package com.dinohatchery.feature.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.auth.GoogleIdTokenResult
import com.dinohatchery.data.sync.MergeStep
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.domain.usecase.ContinueAsGuestUseCase
import com.dinohatchery.domain.usecase.SignInWithGoogleUseCase
import com.dinohatchery.feature.start.component.toUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 0.0 시작 화면 (FN-SYS-003): [Google로 로그인] / [게스트로 시작하기]. 한 번 고르면 다음 실행부터 바로 메인(0.2).
 * 로그인 → 클라우드 기록 확인·병합(FN-SYS-004) → 메인. 로그인이 안 되면 안내 뒤 게스트로 계속할 수 있다.
 */
@HiltViewModel
class StartViewModel @Inject constructor(
    private val continueAsGuest: ContinueAsGuestUseCase,
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StartUiState())
    val uiState: StateFlow<StartUiState> = _uiState.asStateFlow()

    private val _effects = Channel<StartEffect>(Channel.BUFFERED)
    val effects: Flow<StartEffect> = _effects.receiveAsFlow()

    fun onEvent(event: StartUiEvent) {
        when (event) {
            StartUiEvent.GuestClicked -> onGuest()
            StartUiEvent.GoogleClicked -> onGoogle()
            is StartUiEvent.GoogleResult -> onGoogleResult(event.result)
            is StartUiEvent.SaveChosen -> onSaveChosen(event.choice)
            StartUiEvent.SaveChoiceCancelled -> onSaveChoiceCancelled()
            StartUiEvent.DismissDialog -> _uiState.update { it.copy(dialog = null) }
        }
    }

    private fun onGuest() {
        if (_uiState.value.isLeaving || _uiState.value.isSigningIn) return
        _uiState.update { it.copy(isLeaving = true, dialog = null) }
        viewModelScope.launch {
            // 결정: 저장에 실패해도(저장 공간 부족 등) 게임은 시작한다. 다음 실행 때 시작 화면이 한 번 더 보일 뿐이다.
            try {
                continueAsGuest()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 무시
            }
            _effects.send(StartEffect.NavigateToMain)
        }
    }

    private fun onGoogle() {
        if (!_uiState.value.buttonsEnabled) return
        _uiState.update { it.copy(isSigningIn = true) }
        _effects.trySend(StartEffect.LaunchGoogleSignIn)
    }

    private fun onGoogleResult(result: GoogleIdTokenResult) {
        when (result) {
            GoogleIdTokenResult.Failed -> showFailed()
            is GoogleIdTokenResult.Success -> viewModelScope.launch { handle(safely { signInWithGoogle(result.idToken) }) }
        }
    }

    private fun onSaveChosen(choice: SaveChoice) {
        if (_uiState.value.dialog !is StartDialog.ChooseSave) return
        _uiState.update { it.copy(dialog = null, isSigningIn = true) }
        viewModelScope.launch { handle(safely { signInWithGoogle.chooseSave(choice) }) }
    }

    private fun onSaveChoiceCancelled() {
        _uiState.update { it.copy(dialog = null, isSigningIn = false) }
        viewModelScope.launch { safely { signInWithGoogle.cancel(); MergeStep.Failed } }
    }

    private suspend fun handle(step: MergeStep) {
        when (step) {
            is MergeStep.Done -> {
                _uiState.update { it.copy(isLeaving = true) }
                _effects.send(StartEffect.NavigateToMain)
            }
            is MergeStep.NeedsChoice -> {
                val now = clock.nowMillis()
                val zone = clock.zoneId()
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        dialog = StartDialog.ChooseSave(device = step.device.toUi(now, zone), cloud = step.cloud.toUi(now, zone)),
                    )
                }
            }
            MergeStep.Failed -> showFailed()
        }
    }

    /** 예상하지 못한 오류도 "로그인할 수 없어요" 로 끝낸다 → 로그인 문제로 앱이 멈추지 않는다. */
    private suspend fun safely(block: suspend () -> MergeStep): MergeStep = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        MergeStep.Failed
    }

    private fun showFailed() {
        _uiState.update { it.copy(isSigningIn = false, dialog = StartDialog.SignInFailed) }
    }
}
