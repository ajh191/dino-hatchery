package com.dinohatchery.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoMotion
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import kotlin.math.roundToLong

/**
 * 상단 재화바: 골드 · 다이아 보유량 (명세 4절 공통 레이아웃).
 * 결정(D-303): 작은 칩을 위아래로 쌓는다. 나란히 놓으면 폭 360dp 에서 골드 9,999,999 일 때 프로필이 들어갈 자리가 없다.
 */
@Composable
fun CurrencyBar(
    gold: Long,
    diamond: Long,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(StackedChipGap),
    ) {
        CurrencyChip(
            iconRes = R.drawable.ic_gold,
            amount = gold,
            description = stringResource(R.string.currency_gold_amount, formatAmount(gold)),
            compact = true,
        )
        CurrencyChip(
            iconRes = R.drawable.ic_diamond,
            amount = diamond,
            description = stringResource(R.string.currency_diamond_amount, formatAmount(diamond)),
            compact = true,
        )
    }
}

/**
 * 재화 한 종류. 값이 바뀌면 숫자가 카운트업/다운된다(명세 8절).
 * 접근성: 칩 전체를 "골드 1,000개" 한 문장으로 읽도록 내부 의미 정보를 대체한다.
 * 자리가 모자라면(아주 좁은 화면·아주 큰 글자) 숫자를 자르지 않고 글자를 줄인다 → 틀린 금액처럼 보이지 않는다.
 * @param compact 상단 재화바처럼 좁은 곳에 쓰는 작은 칩.
 */
@Composable
fun CurrencyChip(
    @DrawableRes iconRes: Int,
    amount: Long,
    description: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val textStyle = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium
    val animated = remember { Animatable(amount.toFloat()) }
    LaunchedEffect(amount) {
        animated.animateTo(amount.toFloat(), tween(DinoMotion.COUNT_UP_MILLIS))
    }
    // 애니메이션이 끝나면 Float 오차 없이 원래 값을 보여 준다.
    val shown = if (animated.isRunning) animated.value.roundToLong() else amount

    Surface(
        modifier = modifier
            .heightIn(min = if (compact) CompactChipMinHeight else ChipMinHeight)
            .clearAndSetSemantics { contentDescription = description },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(ChipBorder, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(
                start = DinoDimens.SpaceXS,
                end = if (compact) DinoDimens.SpaceS else DinoDimens.SpaceM,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.Unspecified, // 아이콘 고유 색 유지
                modifier = Modifier.size(if (compact) DinoDimens.IconSmall else DinoDimens.IconLarge),
            )
            Text(
                text = formatAmount(shown),
                style = textStyle,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = AmountMinFontSize, maxFontSize = textStyle.fontSize),
            )
        }
    }
}

private val ChipMinHeight = 40.dp
private val CompactChipMinHeight = 28.dp
private val StackedChipGap = 2.dp
private val AmountMinFontSize = 8.sp
private val ChipBorder = 2.dp

@Preview(showBackground = true)
@Composable
private fun CurrencyBarPreview() {
    DinoTheme {
        CurrencyBar(gold = 12_345, diamond = 50, modifier = Modifier.padding(DinoDimens.SpaceS))
    }
}
