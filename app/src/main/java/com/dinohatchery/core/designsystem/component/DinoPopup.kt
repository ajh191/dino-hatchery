package com.dinohatchery.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.sound.PlayOnAppear
import com.dinohatchery.core.sound.PopupSound

/**
 * 공통 팝업. 아이가 읽기 쉬운 큰 제목 + 짧은 설명 + 세로로 쌓인 큰 버튼.
 * 예) "골드가 조금 모자라요!" / [미니게임 하러 가기] [취소]
 *
 * @param dismissText null 이면 보조 버튼을 그리지 않는다.
 * @param content 제목·설명 아래, 버튼 위에 넣을 추가 내용(공룡 카드 등).
 */
@Composable
fun DinoPopup(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    @DrawableRes iconRes: Int? = null,
    dismissText: String? = null,
    onDismiss: () -> Unit = onDismissRequest,
    /** 열릴 때 소리 (ui_popup, 재화 부족 같은 안내는 ui_soft_error). */
    sound: PopupSound = PopupSound.OPEN,
    properties: DialogProperties = DialogProperties(),
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    PlayOnAppear(sound)
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        DinoPopupContent(
            title = title,
            confirmText = confirmText,
            onConfirm = onConfirm,
            modifier = modifier,
            message = message,
            iconRes = iconRes,
            dismissText = dismissText,
            onDismiss = onDismiss,
            content = content,
        )
    }
}

/** Dialog 창 없이 팝업 본문만 그린다. 미리보기·화면 내 카드 재사용용. */
@Composable
fun DinoPopupContent(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    @DrawableRes iconRes: Int? = null,
    dismissText: String? = null,
    onDismiss: () -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceXL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null, // 제목이 같은 내용을 전달한다
                    tint = Color.Unspecified,
                    modifier = Modifier.size(PopupIconSize),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            content?.invoke(this)
            DinoPrimaryButton(
                text = confirmText,
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
            )
            if (dismissText != null) {
                DinoSecondaryButton(
                    text = dismissText,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private val PopupIconSize = 64.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DinoPopupPreview() {
    DinoTheme {
        DinoPopupContent(
            title = stringResource(R.string.preview_popup_title),
            message = stringResource(R.string.preview_popup_message),
            iconRes = R.drawable.ic_gold,
            confirmText = stringResource(R.string.preview_popup_confirm),
            onConfirm = {},
            dismissText = stringResource(R.string.action_cancel),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
