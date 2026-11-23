package com.dinohatchery.feature.dex.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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

/** 테스트에서 [도감 보상] 버튼을 찾을 때 쓰는 태그. */
const val DEX_REWARDS_BUTTON_TAG = "dex_rewards_button"

/**
 * 도감 제목 줄 오른쪽의 [도감 보상] 버튼 (2.3 진입). 받을 수 있는 보상이 있으면 주황(주요 버튼) + 빨간 숫자 뱃지,
 * 없으면 연한 보조 버튼이다. TalkBack 은 "도감 보상 보기. 받을 수 있는 선물이 2개 있어요" 로 읽는다.
 */
@Composable
fun DexRewardsButton(
    claimableCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = if (claimableCount > 0) {
        stringResource(R.string.cd_dex_rewards_button_ready, formatAmount(claimableCount.toLong()))
    } else {
        stringResource(R.string.cd_dex_rewards_button)
    }
    val tapped = withUiSound(SoundKey.UI_TAP, onClick)
    val buttonModifier = modifier
        .heightIn(min = DinoDimens.MinTouchTarget)
        .testTag(DEX_REWARDS_BUTTON_TAG)
        .semantics { contentDescription = description }
    val content: @Composable () -> Unit = {
        Icon(
            painter = painterResource(R.drawable.ic_gift),
            contentDescription = null,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Spacer(Modifier.width(DinoDimens.SpaceS))
        Text(
            text = stringResource(R.string.action_open_collection_rewards),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (claimableCount > 0) {
            Spacer(Modifier.width(DinoDimens.SpaceS))
            CountBadge(claimableCount)
        }
    }
    if (claimableCount > 0) {
        Button(
            onClick = tapped,
            modifier = buttonModifier,
            shape = MaterialTheme.shapes.large,
            contentPadding = ButtonPadding,
        ) { content() }
    } else {
        FilledTonalButton(
            onClick = tapped,
            modifier = buttonModifier,
            shape = MaterialTheme.shapes.large,
            contentPadding = ButtonPadding,
        ) { content() }
    }
}

@Composable
private fun CountBadge(count: Int) {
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
            text = stringResource(R.string.dex_rewards_ready_badge, formatAmount(count.toLong())),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

private val ButtonPadding = PaddingValues(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS)
private val BadgeSize = 22.dp

@Preview(showBackground = true)
@Composable
private fun DexRewardsButtonPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            DexRewardsButton(claimableCount = 0, onClick = {})
            DexRewardsButton(claimableCount = 2, onClick = {})
        }
    }
}
