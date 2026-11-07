package com.dinohatchery.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoMotion
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import kotlin.math.roundToLong

/** 상단 재화바: 골드 · 다이아 보유량 (명세 4절 공통 레이아웃). */
@Composable
fun CurrencyBar(
    gold: Long,
    diamond: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurrencyChip(
            iconRes = R.drawable.ic_gold,
            amount = gold,
            description = stringResource(R.string.currency_gold_amount, formatAmount(gold)),
        )
        CurrencyChip(
            iconRes = R.drawable.ic_diamond,
            amount = diamond,
            description = stringResource(R.string.currency_diamond_amount, formatAmount(diamond)),
        )
    }
}

/**
 * 재화 한 종류. 값이 바뀌면 숫자가 카운트업/다운된다(명세 8절).
 * 접근성: 칩 전체를 "골드 1,000개" 한 문장으로 읽도록 내부 의미 정보를 대체한다.
 */
@Composable
fun CurrencyChip(
    @DrawableRes iconRes: Int,
    amount: Long,
    description: String,
    modifier: Modifier = Modifier,
) {
    val animated = remember { Animatable(amount.toFloat()) }
    LaunchedEffect(amount) {
        animated.animateTo(amount.toFloat(), tween(DinoMotion.COUNT_UP_MILLIS))
    }
    // 애니메이션이 끝나면 Float 오차 없이 원래 값을 보여 준다.
    val shown = if (animated.isRunning) animated.value.roundToLong() else amount

    Surface(
        modifier = modifier
            .heightIn(min = ChipMinHeight)
            .clearAndSetSemantics { contentDescription = description },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(ChipBorder, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(start = DinoDimens.SpaceXS, end = DinoDimens.SpaceM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.Unspecified, // 아이콘 고유 색 유지
                modifier = Modifier.size(DinoDimens.IconLarge),
            )
            Text(text = formatAmount(shown), style = MaterialTheme.typography.titleMedium)
        }
    }
}

private val ChipMinHeight = 40.dp
private val ChipBorder = 2.dp

@Preview(showBackground = true)
@Composable
private fun CurrencyBarPreview() {
    DinoTheme {
        CurrencyBar(gold = 12_345, diamond = 50, modifier = Modifier.padding(DinoDimens.SpaceS))
    }
}
