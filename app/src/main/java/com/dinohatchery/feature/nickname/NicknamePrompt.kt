package com.dinohatchery.feature.nickname

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dinohatchery.R
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.domain.usecase.SaveNicknameResult
import com.dinohatchery.domain.usecase.SaveNicknameUseCase
import com.dinohatchery.domain.usecase.SkipNicknameUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** @param saveFailed 저장하지 못했다 → 팝업을 그대로 두고 다시 해 보자고 알려 준다. */
data class NicknamePromptUiState(val isVisible: Boolean = false, val saveFailed: Boolean = false)

sealed interface NicknamePromptEvent {
    data class Confirmed(val nickname: String) : NicknamePromptEvent

    /** [나중에 할게요] → 다시 묻지 않는다. */
    data object Skipped : NicknamePromptEvent

    /** 뒤로 가기 → 지금만 닫고, 앱을 다시 켜면 한 번 더 묻는다. */
    data object Closed : NicknamePromptEvent
}

/**
 * Google 로그인(시작 화면)·계정 연결(설정) 뒤의 "닉네임을 정해 볼까요?" (D-314).
 *
 * 결정: 로그인 화면마다 넣지 않고 계정 상태(로그인했고, 닉네임이 없고, 아직 묻지 않음)만 본다
 * → 두 로그인 길이 같은 방식으로 동작하고, 묻는 도중 앱이 꺼져도 다음에 다시 묻는다. 닉네임 때문에 로그인이 막히지도 않는다.
 */
@HiltViewModel
class NicknamePromptViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val saveNickname: SaveNicknameUseCase,
    private val skipNickname: SkipNicknameUseCase,
) : ViewModel() {

    private data class ScreenState(val isClosed: Boolean = false, val saveFailed: Boolean = false)

    private val screen = MutableStateFlow(ScreenState())

    val uiState: StateFlow<NicknamePromptUiState> = combine(
        // 로그아웃하면 초기화한다 → 다시 로그인했을 때 물어볼 수 있다.
        authRepository.account.onEach { if (!it.isGoogle) screen.value = ScreenState() },
        screen,
    ) { account, s ->
        NicknamePromptUiState(isVisible = account.shouldAskNickname && !s.isClosed, saveFailed = s.saveFailed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = NicknamePromptUiState(),
    )

    fun onEvent(event: NicknamePromptEvent) {
        when (event) {
            is NicknamePromptEvent.Confirmed -> onConfirmed(event.nickname)
            NicknamePromptEvent.Skipped -> onSkipped()
            NicknamePromptEvent.Closed -> screen.update { it.copy(isClosed = true) }
        }
    }

    private fun onConfirmed(nickname: String) {
        screen.update { it.copy(saveFailed = false) }
        viewModelScope.launch {
            // 저장되면 계정 상태가 바뀌어 팝업이 저절로 닫힌다.
            val saved = ignoringErrors { saveNickname(nickname) } == SaveNicknameResult.Saved
            if (!saved) screen.update { it.copy(saveFailed = true) }
        }
    }

    private fun onSkipped() {
        // 저장에 실패해도 지금은 닫는다(다음 실행 때 한 번 더 물을 뿐이다).
        screen.update { it.copy(isClosed = true) }
        viewModelScope.launch { ignoringErrors { skipNickname() } }
    }

    private suspend fun <T> ignoringErrors(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** 메인(하단 탭) 화면에서만 부른다([com.dinohatchery.navigation.DinoApp]) → 설정의 "계정에 연결했어요!" 팝업과 겹치지 않는다. */
@Composable
fun NicknamePromptHost(viewModel: NicknamePromptViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    if (!uiState.isVisible) return
    NicknameDialog(
        current = null,
        saveFailed = uiState.saveFailed,
        dismissText = stringResource(R.string.nickname_later),
        onConfirm = { viewModel.onEvent(NicknamePromptEvent.Confirmed(it)) },
        onDismiss = { viewModel.onEvent(NicknamePromptEvent.Skipped) },
        onClose = { viewModel.onEvent(NicknamePromptEvent.Closed) },
    )
}
