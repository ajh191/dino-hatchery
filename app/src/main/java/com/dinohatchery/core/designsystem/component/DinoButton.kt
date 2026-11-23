package com.dinohatchery.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound

private val ButtonContentPadding = PaddingValues(
    horizontal = DinoDimens.SpaceXL,
    vertical = DinoDimens.SpaceM,
)

/** 명세 8절: 주요 버튼은 화면 폭의 70% 이상. 주요 버튼의 modifier 에 붙여 쓴다. */
fun Modifier.primaryButtonWidth(): Modifier = fillMaxWidth(DinoDimens.PRIMARY_BUTTON_WIDTH_FRACTION)

/**
 * 큰 주요 버튼 (포인트 색). 최소 높이 56dp, 아이콘 + 짧은 텍스트 병기.
 * 아이콘은 텍스트와 함께 읽히므로 장식용(contentDescription = null)으로 둔다.
 */
@Composable
fun DinoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = withUiSound(SoundKey.UI_TAP, onClick),
        modifier = modifier.heightIn(min = DinoDimens.MinTouchTarget),
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        contentPadding = ButtonContentPadding,
    ) {
        ButtonContent(text = text, iconRes = iconRes)
    }
}

/** 보조 버튼 (연한 바탕). 취소·닫기 등 덜 중요한 동작. */
@Composable
fun DinoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
) {
    FilledTonalButton(
        onClick = withUiSound(SoundKey.UI_TAP, onClick),
        modifier = modifier.heightIn(min = DinoDimens.MinTouchTarget),
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        contentPadding = ButtonContentPadding,
    ) {
        ButtonContent(text = text, iconRes = iconRes)
    }
}

@Composable
private fun RowScope.ButtonContent(text: String, @DrawableRes iconRes: Int?) {
    if (iconRes != null) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Spacer(Modifier.width(DinoDimens.SpaceS))
    }
    Text(text = text, style = MaterialTheme.typography.titleMedium)
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DinoButtonPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            DinoPrimaryButton(
                text = stringResource(R.string.action_ok),
                onClick = {},
                iconRes = R.drawable.ic_tab_hatchery,
                modifier = Modifier.primaryButtonWidth(),
            )
            DinoSecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = {},
                modifier = Modifier.primaryButtonWidth(),
            )
            DinoPrimaryButton(
                text = stringResource(R.string.action_ok),
                onClick = {},
                enabled = false,
                modifier = Modifier.primaryButtonWidth(),
            )
        }
    }
}
