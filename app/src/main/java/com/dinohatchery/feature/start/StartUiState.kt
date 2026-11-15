package com.dinohatchery.feature.start

import com.dinohatchery.data.auth.GoogleIdTokenResult
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.feature.start.component.SaveSummaryUi

/** 0.0 시작 화면 상태. */
data class StartUiState(
    /** Google 로그인 창을 띄웠거나 로그인·병합 중이다(버튼을 막고 "로그인하는 중이에요…"). */
    val isSigningIn: Boolean = false,
    /** 메인으로 가는 중이다(연타로 두 번 처리되지 않게 버튼을 막는다). */
    val isLeaving: Boolean = false,
    val dialog: StartDialog? = null,
) {
    val buttonsEnabled: Boolean get() = !isSigningIn && !isLeaving
}

sealed interface StartDialog {
    /** "지금은 로그인할 수 없어요. 게스트로 먼저 놀아 볼까요?" */
    data object SignInFailed : StartDialog

    /** "어떤 기록으로 이어서 할까요?" */
    data class ChooseSave(val device: SaveSummaryUi, val cloud: SaveSummaryUi) : StartDialog
}

/** 화면 → ViewModel. */
sealed interface StartUiEvent {
    data object GuestClicked : StartUiEvent
    data object GoogleClicked : StartUiEvent

    /** Sign in with Google 창이 닫혔다. */
    data class GoogleResult(val result: GoogleIdTokenResult) : StartUiEvent
    data class SaveChosen(val choice: SaveChoice) : StartUiEvent
    data object SaveChoiceCancelled : StartUiEvent
    data object DismissDialog : StartUiEvent
}

/** ViewModel → 화면 (한 번만 처리). */
sealed interface StartEffect {
    /** Sign in with Google 창을 띄운다(Activity 가 필요해서 화면이 띄운다). */
    data object LaunchGoogleSignIn : StartEffect

    /** 메인(부화장)으로. 시작 화면은 백스택에서 지운다. */
    data object NavigateToMain : StartEffect
}
