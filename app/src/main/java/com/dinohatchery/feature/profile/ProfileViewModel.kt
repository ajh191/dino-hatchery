package com.dinohatchery.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.ProfileRoster
import com.dinohatchery.domain.model.SelectProfileResult
import com.dinohatchery.domain.model.toProfile
import com.dinohatchery.domain.usecase.ObserveProfileUseCase
import com.dinohatchery.domain.usecase.SaveNicknameResult
import com.dinohatchery.domain.usecase.SaveNicknameUseCase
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
 * @param canEditNickname Google 로그인 사용자만 닉네임을 정할 수 있다(D-314). 게스트는 버튼이 없다.
 * @param nickname 지금 닉네임(없으면 null → [닉네임 정하기], 있으면 [닉네임 바꾸기]).
 * @param nicknameEdit 닉네임 팝업이 열려 있다.
 */
data class ProfileUiState(
    val account: AccountProfile? = null,
    val roster: ProfileRoster? = null,
    val showLockedHint: Boolean = false,
    val canEditNickname: Boolean = false,
    val nickname: String? = null,
    val nicknameEdit: NicknameEdit? = null,
)

/** 닉네임 정하기·바꾸기 팝업. [current] 를 미리 채우고, [saveFailed] 면 다시 해 보자고 알린다. */
data class NicknameEdit(val current: String?, val saveFailed: Boolean = false)

sealed interface ProfileUiEvent {
    /** 공룡 칸을 눌렀다(보유·미획득 모두). */
    data class DinoClicked(val speciesId: String) : ProfileUiEvent

    /** [닉네임 정하기]·[닉네임 바꾸기] (D-318). */
    data object EditNicknameClicked : ProfileUiEvent

    /** 닉네임 팝업의 [이걸로 할게요] (규칙은 팝업이 먼저 확인했다). */
    data class NicknameConfirmed(val nickname: String) : ProfileUiEvent

    /** 닉네임 팝업의 [취소]·뒤로 가기. */
    data object NicknameDismissed : ProfileUiEvent

    /** 화면을 떠났다(뒤로 가기·[계정 관리]) → 돌아왔을 때 안내가 남아 있지 않게 지운다. */
    data object Closed : ProfileUiEvent
}

/** 프로필 화면. 보유 여부는 [SelectProfileUseCase] 가 다시 확인하고, 여기서는 안내 문구의 타이밍만 다룬다. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    authRepository: AuthRepository,
    observeProfile: ObserveProfileUseCase,
    private val selectProfile: SelectProfileUseCase,
    private val saveNickname: SaveNicknameUseCase,
) : ViewModel() {

    private val showLockedHint = MutableStateFlow(false)
    private var hintJob: Job? = null
    private val nicknameEdit = MutableStateFlow<NicknameEdit?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.account,
        observeProfile(),
        showLockedHint,
        nicknameEdit,
    ) { account, roster, hint, edit ->
        ProfileUiState(
            account = account.toProfile(),
            roster = roster,
            showLockedHint = hint,
            canEditNickname = account.isGoogle,
            nickname = account.nickname,
            // 로그아웃 등으로 Google 계정이 아니게 되면 팝업도 닫힌 것으로 본다.
            nicknameEdit = edit.takeIf { account.isGoogle },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ProfileUiState(),
    )

    fun onEvent(event: ProfileUiEvent) {
        when (event) {
            is ProfileUiEvent.DinoClicked -> onDinoClicked(event.speciesId)
            // 닉네임 팝업은 그대로 둔다: 화면을 돌릴 때도 Closed 가 오는데, 쓰던 닉네임 팝업이 닫히면 안 된다.
            ProfileUiEvent.Closed -> hideHint()
            ProfileUiEvent.EditNicknameClicked -> onEditNickname()
            is ProfileUiEvent.NicknameConfirmed -> onNicknameConfirmed(event.nickname)
            ProfileUiEvent.NicknameDismissed -> nicknameEdit.value = null
        }
    }

    private fun onEditNickname() {
        val state = uiState.value
        if (!state.canEditNickname) return
        nicknameEdit.value = NicknameEdit(current = state.nickname)
    }

    /** 저장되면 닫고(이름은 계정 상태를 따라 바로 바뀐다), 실패하면 쓰던 글자를 둔 채 다시 해 보자고 알린다(설정 5.2 와 같다). */
    private fun onNicknameConfirmed(nickname: String) {
        val editing = nicknameEdit.value ?: return
        viewModelScope.launch {
            val saved = try {
                saveNickname(nickname) == SaveNicknameResult.Saved
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            // 저장하는 사이 팝업을 닫았으면 그대로 둔다.
            if (nicknameEdit.value != null) {
                nicknameEdit.value = if (saved) null else editing.copy(saveFailed = true)
            }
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
