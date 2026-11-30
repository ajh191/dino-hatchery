package com.dinohatchery.feature.settings.account

import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.data.auth.GoogleIdTokenResult
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.feature.start.component.SaveSummaryUi

/** 5.2 계정 관리 상태. [account] 가 null 이면 아직 불러오는 중. */
data class AccountUiState(
    val account: AccountUi? = null,
    /** 계정 연결·저장·로그아웃 중이다(버튼을 막고 "잠깐만 기다려 주세요…"). */
    val isWorking: Boolean = false,
    val dialog: AccountDialog? = null,
)

sealed interface AccountUi {
    /** "게스트로 플레이 중이에요" + [Google 계정 연결하기] + "앱을 지우면 기록이 사라질 수 있어요". */
    data object Guest : AccountUi

    /** 표시 이름, 닉네임(null = 아직 정하지 않음), 마지막 저장 시각(null = 아직 저장 전), [지금 저장하기] [로그아웃]. */
    data class Google(
        val displayName: String?,
        val lastSaved: DisplayTime?,
        val nickname: String? = null,
    ) : AccountUi
}

sealed interface AccountDialog {
    data object SignInFailed : AccountDialog
    data class ChooseSave(val device: SaveSummaryUi, val cloud: SaveSummaryUi) : AccountDialog

    /** 계정 연결 끝. [restoredFromCloud] = 계정에 있던 기록을 불러왔다(아니면 기기 기록을 올렸다). */
    data class Linked(val restoredFromCloud: Boolean) : AccountDialog

    /** 닉네임 정하기·바꾸기. [current] 가 null 이면 처음 정한다. */
    data class EditNickname(val current: String?, val saveFailed: Boolean = false) : AccountDialog

    /** "로그아웃할까요? 이 기기에서는 기록이 지워지지만 계정에는 남아 있어요" */
    data object ConfirmSignOut : AccountDialog
    data object SignOutFailed : AccountDialog
    data object Saved : AccountDialog
    data object SavePending : AccountDialog
    data object SaveFailed : AccountDialog
}

/** 화면 → ViewModel. */
sealed interface AccountUiEvent {
    data object LinkGoogleClicked : AccountUiEvent
    data class GoogleResult(val result: GoogleIdTokenResult) : AccountUiEvent
    data class SaveChosen(val choice: SaveChoice) : AccountUiEvent
    data object SaveChoiceCancelled : AccountUiEvent
    data object SaveNowClicked : AccountUiEvent
    data object EditNicknameClicked : AccountUiEvent
    data class NicknameConfirmed(val nickname: String) : AccountUiEvent
    data object SignOutClicked : AccountUiEvent
    data object SignOutConfirmed : AccountUiEvent
    data object DismissDialog : AccountUiEvent
}

/** ViewModel → 화면. 로그아웃 뒤 시작 화면으로 가는 것은 계정 상태를 보고 앱이 한다(DinoApp). */
sealed interface AccountEffect {
    data object LaunchGoogleSignIn : AccountEffect
}
