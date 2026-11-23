package com.dinohatchery.feature.dex.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound

/** 테스트에서 [오늘의 퀴즈] 버튼을 찾을 때 쓰는 태그. */
const val DEX_QUIZ_BUTTON_TAG = "dex_quiz_button"

/**
 * 도감 상단 [오늘의 퀴즈] 버튼 (2.1.4, FN-ECON-001). 남은 문제가 있으면 주황(주요 버튼) + 남은 문제 수 뱃지,
 * 다 풀었으면 연한 보조 버튼(눌러서 오늘 결과를 볼 수 있다). [remainingCount] 가 null 이면 불러오는 중이라 뱃지가 없다.
 */
@Composable
fun DexQuizButton(
    remainingCount: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasRemaining = (remainingCount ?: 0) > 0
    val description = if (remainingCount == null || hasRemaining) {
        stringResource(R.string.cd_quiz_button_remaining, formatAmount((remainingCount ?: 0).toLong()))
    } else {
        stringResource(R.string.cd_quiz_button_done)
    }
    val tapped = withUiSound(SoundKey.UI_TAP, onClick)
    val buttonModifier = modifier
        .fillMaxWidth()
        .heightIn(min = DinoDimens.MinTouchTarget)
        .testTag(DEX_QUIZ_BUTTON_TAG)
        .semantics { contentDescription = description }
    val content: @Composable () -> Unit = {
        Icon(
            painter = painterResource(R.drawable.ic_quiz),
            contentDescription = null,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Spacer(Modifier.width(DinoDimens.SpaceS))
        Text(
            text = stringResource(R.string.action_open_quiz),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (hasRemaining) {
            Spacer(Modifier.width(DinoDimens.SpaceS))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = BadgeSize, minHeight = BadgeSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .padding(horizontal = DinoDimens.SpaceXS)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.quiz_remaining_badge, formatAmount((remainingCount ?: 0).toLong())),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
        }
    }
    if (hasRemaining) {
        Button(onClick = tapped, modifier = buttonModifier, shape = MaterialTheme.shapes.large, contentPadding = ButtonPadding) {
            content()
        }
    } else {
        FilledTonalButton(onClick = tapped, modifier = buttonModifier, shape = MaterialTheme.shapes.large, contentPadding = ButtonPadding) {
            content()
        }
    }
}

private val ButtonPadding = PaddingValues(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS)
private val BadgeSize = 22.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexQuizButtonPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            DexQuizButton(remainingCount = 3, onClick = {})
            DexQuizButton(remainingCount = 0, onClick = {})
        }
    }
}
