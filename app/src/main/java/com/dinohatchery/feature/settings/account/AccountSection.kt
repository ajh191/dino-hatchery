package com.dinohatchery.feature.settings.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.displayTimeText
import com.dinohatchery.feature.nickname.NicknameDialog
import com.dinohatchery.feature.start.component.ChooseSaveDialog
import com.dinohatchery.feature.start.component.SignInFailedDialog

/** 테스트에서 계정 관리 버튼을 찾을 때 쓰는 태그. */
object AccountTags {
    const val LINK_GOOGLE = "account_link_google"
    const val SAVE_NOW = "account_save_now"
    const val EDIT_NICKNAME = "account_edit_nickname"
    const val SIGN_OUT = "account_sign_out"
}

/** 5.2 계정 관리 카드 + 계정 팝업들. 불러오기 전([AccountUiState.account] == null)에는 그리지 않는다. */
@Composable
fun AccountSection(
    uiState: AccountUiState,
    onEvent: (AccountUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = uiState.account ?: return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            when (account) {
                AccountUi.Guest -> GuestAccount(enabled = !uiState.isWorking, onEvent = onEvent)
                is AccountUi.Google -> GoogleAccount(account = account, enabled = !uiState.isWorking, onEvent = onEvent)
            }
            if (uiState.isWorking) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(DinoDimens.Icon), strokeWidth = ProgressStroke)
                    Text(text = stringResource(R.string.account_working), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
    AccountDialogs(dialog = uiState.dialog, onEvent = onEvent)
}

@Composable
private fun GuestAccount(enabled: Boolean, onEvent: (AccountUiEvent) -> Unit) {
    AccountTitle(stringResource(R.string.account_guest_title))
    Text(
        text = stringResource(R.string.account_guest_warning),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
    )
    DinoPrimaryButton(
        text = stringResource(R.string.action_link_google),
        onClick = { onEvent(AccountUiEvent.LinkGoogleClicked) },
        enabled = enabled,
        iconRes = R.drawable.ic_account,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(AccountTags.LINK_GOOGLE),
    )
    Text(
        text = stringResource(R.string.account_link_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun GoogleAccount(account: AccountUi.Google, enabled: Boolean, onEvent: (AccountUiEvent) -> Unit) {
    AccountTitle(
        if (account.displayName.isNullOrBlank()) {
            stringResource(R.string.account_google_title_no_name)
        } else {
            stringResource(R.string.account_google_title, account.displayName)
        },
    )
    Text(
        text = account.nickname?.let { stringResource(R.string.account_nickname, it) }
            ?: stringResource(R.string.account_no_nickname),
        style = MaterialTheme.typography.bodyLarge,
    )
    DinoSecondaryButton(
        text = stringResource(
            if (account.nickname == null) R.string.action_set_nickname else R.string.action_change_nickname,
        ),
        onClick = { onEvent(AccountUiEvent.EditNicknameClicked) },
        enabled = enabled,
        iconRes = R.drawable.ic_edit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(AccountTags.EDIT_NICKNAME),
    )
    Text(
        text = account.lastSaved?.let { stringResource(R.string.account_last_saved, displayTimeText(it)) }
            ?: stringResource(R.string.account_not_saved_yet),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    DinoPrimaryButton(
        text = stringResource(R.string.action_save_now),
        onClick = { onEvent(AccountUiEvent.SaveNowClicked) },
        enabled = enabled,
        iconRes = R.drawable.ic_cloud,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(AccountTags.SAVE_NOW),
    )
    DinoSecondaryButton(
        text = stringResource(R.string.action_sign_out),
        onClick = { onEvent(AccountUiEvent.SignOutClicked) },
        enabled = enabled,
        iconRes = R.drawable.ic_logout,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(AccountTags.SIGN_OUT),
    )
}

@Composable
private fun AccountTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM)) {
        Icon(
            painter = painterResource(R.drawable.ic_account),
            contentDescription = null, // 옆 글자가 같은 뜻
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(DinoDimens.IconLarge),
        )
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun AccountDialogs(dialog: AccountDialog?, onEvent: (AccountUiEvent) -> Unit) {
    val dismiss = { onEvent(AccountUiEvent.DismissDialog) }
    when (dialog) {
        null -> Unit
        // 이미 게스트라 [게스트로 놀기] 가 곧 닫기다.
        AccountDialog.SignInFailed -> SignInFailedDialog(onPlayAsGuest = dismiss, onClose = null)
        is AccountDialog.ChooseSave -> ChooseSaveDialog(
            device = dialog.device,
            cloud = dialog.cloud,
            onChoose = { onEvent(AccountUiEvent.SaveChosen(it)) },
            onCancel = { onEvent(AccountUiEvent.SaveChoiceCancelled) },
        )
        is AccountDialog.Linked -> InfoPopup(
            title = stringResource(R.string.account_linked_title),
            message = stringResource(
                if (dialog.restoredFromCloud) R.string.account_linked_restored else R.string.account_linked_uploaded,
            ),
            onDismiss = dismiss,
        )
        is AccountDialog.EditNickname -> NicknameDialog(
            current = dialog.current,
            saveFailed = dialog.saveFailed,
            dismissText = stringResource(R.string.action_cancel),
            onConfirm = { onEvent(AccountUiEvent.NicknameConfirmed(it)) },
            onDismiss = dismiss,
        )
        AccountDialog.ConfirmSignOut -> DinoPopup(
            title = stringResource(R.string.sign_out_confirm_title),
            message = stringResource(R.string.sign_out_confirm_message),
            confirmText = stringResource(R.string.action_sign_out),
            onConfirm = { onEvent(AccountUiEvent.SignOutConfirmed) },
            onDismissRequest = dismiss,
            dismissText = stringResource(R.string.action_cancel),
        )
        AccountDialog.SignOutFailed -> InfoPopup(
            title = stringResource(R.string.sign_out_failed_title),
            message = stringResource(R.string.sign_out_failed_message),
            onDismiss = dismiss,
        )
        AccountDialog.Saved -> InfoPopup(
            title = stringResource(R.string.save_done_title),
            message = stringResource(R.string.save_done_message),
            onDismiss = dismiss,
        )
        AccountDialog.SavePending -> InfoPopup(
            title = stringResource(R.string.save_pending_title),
            message = stringResource(R.string.save_pending_message),
            onDismiss = dismiss,
        )
        AccountDialog.SaveFailed -> InfoPopup(
            title = stringResource(R.string.save_failed_title),
            message = stringResource(R.string.save_failed_message),
            onDismiss = dismiss,
        )
    }
}

@Composable
private fun InfoPopup(title: String, message: String, onDismiss: () -> Unit) {
    DinoPopup(
        title = title,
        message = message,
        confirmText = stringResource(R.string.action_ok),
        onConfirm = onDismiss,
        onDismissRequest = onDismiss,
    )
}

private val ProgressStroke = 3.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AccountSectionGuestPreview() {
    DinoTheme {
        AccountSection(
            uiState = AccountUiState(account = AccountUi.Guest),
            onEvent = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AccountSectionGooglePreview() {
    DinoTheme {
        AccountSection(
            uiState = AccountUiState(
                account = AccountUi.Google(
                    displayName = stringResource(R.string.preview_display_name),
                    nickname = stringResource(R.string.preview_nickname),
                    lastSaved = DisplayTime(year = 2026, month = 11, day = 15, isPm = true, hour = 4, minute = 7, showYear = false),
                ),
                isWorking = true,
            ),
            onEvent = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
