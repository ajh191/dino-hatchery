package com.dinohatchery.feature.nickname

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.LocalUiSound
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.logic.NicknameCheck
import com.dinohatchery.domain.logic.NicknameProblem
import com.dinohatchery.domain.logic.NicknameRules

/** 테스트에서 닉네임 칸과 안내 글을 찾을 때 쓰는 태그. */
object NicknameTags {
    const val INPUT = "nickname_input"
    const val SUPPORT = "nickname_support"
}

/**
 * 닉네임 정하기·바꾸기 팝업 (D-314·315). 로그인 뒤 안내, 설정 5.2, 프로필 화면(D-318)이 함께 쓴다.
 * - Google 표시 이름은 진짜 이름일 수 있어서 미리 채우지 않는다. 바꿀 때만 지금 닉네임([current])을 채운다.
 * - 버튼을 흐리게 막지 않고, 누르면 왜 안 되는지 알려 준다(아이가 이유를 알 수 있게).
 * - 쓰는 도중에는 글자를 거르지 않는다(한글 조합이 깨진다). 확인할 때 [NicknameRules] 로 본다.
 * - 바깥을 눌러도 닫히지 않는다(키보드를 내리려다 쓰던 글자를 잃지 않게). 뒤로 가기는 [onClose].
 *
 * @param saveFailed 저장하지 못했다 → 다시 해 보자는 안내.
 * @param onConfirm 규칙에 맞는 닉네임.
 * @param onDismiss 보조 버튼([dismissText]).
 */
@Composable
fun NicknameDialog(
    current: String?,
    saveFailed: Boolean,
    dismissText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    onClose: () -> Unit = onDismiss,
) {
    val uiSound = LocalUiSound.current
    var text by rememberSaveable { mutableStateOf(current.orEmpty()) }
    var problem by rememberSaveable { mutableStateOf<NicknameProblem?>(null) }
    val confirm = {
        when (val check = NicknameRules.check(text)) {
            is NicknameCheck.Valid -> onConfirm(check.nickname)
            is NicknameCheck.Invalid -> {
                problem = check.problem
                uiSound.play(SoundKey.UI_SOFT_ERROR)
            }
        }
    }
    DinoPopup(
        title = stringResource(nicknameTitle(current)),
        message = stringResource(R.string.nickname_message),
        confirmText = stringResource(R.string.nickname_confirm),
        onConfirm = confirm,
        onDismissRequest = onClose,
        dismissText = dismissText,
        onDismiss = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        // 키보드가 올라와 자리가 모자라면 팝업을 스크롤한다.
        modifier = Modifier.verticalScroll(rememberScrollState()),
    ) {
        NicknameField(
            text = text,
            problem = problem,
            saveFailed = saveFailed,
            onTextChange = {
                text = it.take(INPUT_LIMIT)
                problem = null
            },
            onDone = confirm,
        )
    }
}

@StringRes
private fun nicknameTitle(current: String?): Int =
    if (current == null) R.string.nickname_title_new else R.string.nickname_title_edit

@Composable
private fun NicknameField(
    text: String,
    problem: NicknameProblem?,
    saveFailed: Boolean,
    onTextChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val isError = problem != null || saveFailed
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        singleLine = true,
        isError = isError,
        textStyle = MaterialTheme.typography.titleLarge,
        shape = MaterialTheme.shapes.medium,
        label = { Text(stringResource(R.string.nickname_label)) },
        supportingText = {
            Text(
                text = when {
                    problem != null -> problemText(problem)
                    saveFailed -> stringResource(R.string.nickname_save_failed)
                    else -> stringResource(
                        R.string.nickname_count,
                        formatAmount(NicknameRules.clean(text).length.toLong()),
                        formatAmount(GameConfig.Nickname.MAX_LENGTH.toLong()),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    // 글자 수는 쓸 때마다 바뀌므로, 안내가 나왔을 때만 읽어 준다.
                    .then(if (isError) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
                    .testTag(NicknameTags.SUPPORT),
            )
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(NicknameTags.INPUT),
    )
}

@Composable
private fun problemText(problem: NicknameProblem): String = when (problem) {
    NicknameProblem.TOO_SHORT ->
        stringResource(R.string.nickname_too_short, formatAmount(GameConfig.Nickname.MIN_LENGTH.toLong()))
    NicknameProblem.TOO_LONG ->
        stringResource(R.string.nickname_too_long, formatAmount(GameConfig.Nickname.MAX_LENGTH.toLong()))
    NicknameProblem.BAD_CHARACTER -> stringResource(R.string.nickname_bad_character)
    NicknameProblem.TOO_MANY_DIGITS ->
        stringResource(R.string.nickname_too_many_digits, formatAmount(GameConfig.Nickname.MAX_DIGITS.toLong()))
}

/** 아주 긴 글을 붙여 넣어도 느려지지 않게 자르는 길이. 닉네임 길이 규칙과는 다르다(규칙은 확인할 때 본다). */
private const val INPUT_LIMIT = 40

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun NicknameDialogPreview() {
    DinoTheme {
        DinoPopupContent(
            title = stringResource(nicknameTitle(current = null)),
            message = stringResource(R.string.nickname_message),
            confirmText = stringResource(R.string.nickname_confirm),
            onConfirm = {},
            dismissText = stringResource(R.string.nickname_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        ) {
            NicknameField(
                text = stringResource(R.string.preview_display_name_long),
                problem = NicknameProblem.TOO_LONG,
                saveFailed = false,
                onTextChange = {},
                onDone = {},
            )
        }
    }
}
