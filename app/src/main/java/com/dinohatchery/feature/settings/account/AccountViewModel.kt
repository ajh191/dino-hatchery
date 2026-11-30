package com.dinohatchery.feature.settings.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.auth.GoogleIdTokenResult
import com.dinohatchery.data.sync.MergeStep
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.data.sync.SignOutResult
import com.dinohatchery.data.sync.UploadResult
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.usecase.SaveNicknameResult
import com.dinohatchery.domain.usecase.SaveNicknameUseCase
import com.dinohatchery.domain.usecase.SaveNowUseCase
import com.dinohatchery.domain.usecase.SignInWithGoogleUseCase
import com.dinohatchery.domain.usecase.SignOutUseCase
import com.dinohatchery.feature.start.component.toUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 5.2 계정 관리 (FN-SYS-003·004). 설정 화면 안의 한 칸이라 설정 ViewModel 과 나눠 둔다.
 * - 게스트: [Google 계정 연결하기] → 로그인 → 병합(처음 쓰는 계정이면 지금 기록을 그대로 올림) → "계정에 연결했어요!"
 * - 로그인: 닉네임 정하기·바꾸기(D-314), [지금 저장하기], [로그아웃] → 확인 팝업 → 마지막 저장 → 로컬 초기화 → (계정 상태를 보고 앱이) 시작 화면으로.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val saveNow: SaveNowUseCase,
    private val saveNickname: SaveNicknameUseCase,
    private val signOut: SignOutUseCase,
    private val clock: Clock,
) : ViewModel() {

    private data class ScreenState(val isWorking: Boolean = false, val dialog: AccountDialog? = null)

    private val screen = MutableStateFlow(ScreenState())

    private val _effects = Channel<AccountEffect>(Channel.BUFFERED)
    val effects: Flow<AccountEffect> = _effects.receiveAsFlow()

    val uiState: StateFlow<AccountUiState> = combine(authRepository.account, screen) { account, s ->
        AccountUiState(account = account.toUi(), isWorking = s.isWorking, dialog = s.dialog)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AccountUiState(),
    )

    fun onEvent(event: AccountUiEvent) {
        when (event) {
            AccountUiEvent.LinkGoogleClicked -> onLinkGoogle()
            is AccountUiEvent.GoogleResult -> onGoogleResult(event.result)
            is AccountUiEvent.SaveChosen -> onSaveChosen(event.choice)
            AccountUiEvent.SaveChoiceCancelled -> onSaveChoiceCancelled()
            AccountUiEvent.SaveNowClicked -> onSaveNow()
            AccountUiEvent.EditNicknameClicked -> onEditNickname()
            is AccountUiEvent.NicknameConfirmed -> onNicknameConfirmed(event.nickname)
            AccountUiEvent.SignOutClicked -> showDialog(AccountDialog.ConfirmSignOut)
            AccountUiEvent.SignOutConfirmed -> onSignOutConfirmed()
            AccountUiEvent.DismissDialog -> showDialog(null)
        }
    }

    private fun onLinkGoogle() {
        if (screen.value.isWorking) return
        screen.update { it.copy(isWorking = true, dialog = null) }
        _effects.trySend(AccountEffect.LaunchGoogleSignIn)
    }

    private fun onGoogleResult(result: GoogleIdTokenResult) {
        when (result) {
            GoogleIdTokenResult.Failed -> finishWith(AccountDialog.SignInFailed)
            is GoogleIdTokenResult.Success -> viewModelScope.launch {
                handle(safely(MergeStep.Failed) { signInWithGoogle(result.idToken) })
            }
        }
    }

    private fun onSaveChosen(choice: SaveChoice) {
        if (screen.value.dialog !is AccountDialog.ChooseSave) return
        screen.update { it.copy(isWorking = true, dialog = null) }
        viewModelScope.launch { handle(safely(MergeStep.Failed) { signInWithGoogle.chooseSave(choice) }) }
    }

    private fun onSaveChoiceCancelled() {
        screen.update { it.copy(isWorking = false, dialog = null) }
        viewModelScope.launch { safely(Unit) { signInWithGoogle.cancel() } }
    }

    private fun handle(step: MergeStep) {
        when (step) {
            is MergeStep.Done -> finishWith(AccountDialog.Linked(restoredFromCloud = step.restoredFromCloud))
            is MergeStep.NeedsChoice -> {
                val now = clock.nowMillis()
                val zone = clock.zoneId()
                finishWith(AccountDialog.ChooseSave(device = step.device.toUi(now, zone), cloud = step.cloud.toUi(now, zone)))
            }
            MergeStep.Failed -> finishWith(AccountDialog.SignInFailed)
        }
    }

    private fun onSaveNow() {
        if (screen.value.isWorking) return
        screen.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val dialog = when (safely(UploadResult.FAILED) { saveNow() }) {
                UploadResult.CONFIRMED -> AccountDialog.Saved
                UploadResult.PENDING -> AccountDialog.SavePending
                UploadResult.FAILED, UploadResult.NOT_SIGNED_IN -> AccountDialog.SaveFailed
            }
            finishWith(dialog)
        }
    }

    private fun onEditNickname() {
        val account = uiState.value.account as? AccountUi.Google ?: return
        if (screen.value.isWorking) return
        showDialog(AccountDialog.EditNickname(current = account.nickname))
    }

    /** 저장되면 닫고(이름은 계정 상태를 따라 바로 바뀐다), 실패하면 쓰던 글자를 둔 채 다시 해 보자고 알린다. */
    private fun onNicknameConfirmed(nickname: String) {
        val editing = screen.value.dialog as? AccountDialog.EditNickname ?: return
        viewModelScope.launch {
            val saved = safely<SaveNicknameResult?>(null) { saveNickname(nickname) } == SaveNicknameResult.Saved
            // 저장하는 사이 팝업을 닫았으면 그대로 둔다.
            if (screen.value.dialog is AccountDialog.EditNickname) {
                showDialog(if (saved) null else editing.copy(saveFailed = true))
            }
        }
    }

    private fun onSignOutConfirmed() {
        if (screen.value.isWorking) return
        screen.update { it.copy(isWorking = true, dialog = null) }
        viewModelScope.launch {
            when (safely(SignOutResult.NOT_SAVED) { signOut() }) {
                // 계정이 지워지면 앱(DinoApp)이 시작 화면으로 옮긴다. 그때까지 버튼은 막아 둔다.
                SignOutResult.DONE -> Unit
                SignOutResult.NOT_SAVED -> finishWith(AccountDialog.SignOutFailed)
            }
        }
    }

    private fun finishWith(dialog: AccountDialog?) {
        screen.update { it.copy(isWorking = false, dialog = dialog) }
    }

    private fun showDialog(dialog: AccountDialog?) {
        screen.update { it.copy(dialog = dialog) }
    }

    /** 예상하지 못한 오류로 설정 화면이 멈추지 않게 [fallback] 으로 끝낸다. */
    private suspend fun <T> safely(fallback: T, block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        fallback
    }

    private fun AccountState.toUi(): AccountUi =
        if (isGoogle) {
            AccountUi.Google(
                displayName = displayName,
                nickname = nickname,
                lastSaved = lastCloudSavedAt?.let { DisplayTime.of(it, clock.nowMillis(), clock.zoneId()) },
            )
        } else {
            AccountUi.Guest
        }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
