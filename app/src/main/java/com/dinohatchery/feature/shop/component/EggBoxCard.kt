package com.dinohatchery.feature.shop.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.component.GradeBadge
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.formatPercent
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.feature.shop.EggBoxUi

/** 테스트에서 가격 버튼을 찾을 때 쓰는 태그. */
fun priceButtonTag(grade: EggGrade, currency: Currency): String = "price_${grade.name}_${currency.name}"

/**
 * 4.1.1 알 상자 카드: 알 그림 + 등급 뱃지 + 필요 탭 수 + 나오는 공룡 수 + 가격 버튼(재화 아이콘) + [나올 수 있는 공룡 보기].
 *
 * 결정: 잔액이 모자란 가격 버튼도 누를 수 있다(눌러야 "골드가 조금 모자라요!" 안내를 받는다).
 * 대신 연한 색으로 그려서 지금 살 수 있는 것과 구분한다.
 *
 * @param speciesCount 이 알에서 나올 수 있는 공룡 수. 카탈로그를 읽기 전이면 null(문구를 숨긴다).
 * @param chancePercentEach 공룡 한 마리마다 나올 확률(%). 카드에도 바로 보여 준다(명세 9절 확률 공개, 공룡별 목록은 [나올 수 있는 공룡 보기]).
 */
@Composable
fun EggBoxCard(
    box: EggBoxUi,
    speciesCount: Int?,
    chancePercentEach: Double? = null,
    canAfford: (CurrencyAmount) -> Boolean,
    onBuy: (Currency) -> Unit,
    onViewOdds: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eggLabel = stringResource(box.grade.eggLabelRes())
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CardBorder, DinoColors.grade(box.grade)),
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = EggBoxWidth, height = EggBoxHeight)
                        .clip(MaterialTheme.shapes.medium)
                        .background(DinoColors.gradeContainer(box.grade)),
                    contentAlignment = Alignment.Center,
                ) {
                    // 옆의 알 이름이 같은 내용을 읽어 주므로 그림은 장식용.
                    EggImage(
                        grade = box.grade,
                        colorVariant = 0,
                        modifier = Modifier
                            .size(width = EggImageWidth, height = EggImageHeight)
                            .clearAndSetSemantics {},
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
                ) {
                    GradeBadge(
                        grade = box.grade,
                        label = eggLabel,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.shop_egg_taps, formatAmount(box.requiredTaps.toLong())),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (speciesCount != null) {
                        Text(
                            text = if (chancePercentEach != null) {
                                stringResource(
                                    R.string.shop_egg_pool_chance,
                                    stringResource(box.grade.labelRes()),
                                    formatAmount(speciesCount.toLong()),
                                    formatPercent(chancePercentEach),
                                )
                            } else {
                                stringResource(
                                    R.string.shop_egg_pool,
                                    stringResource(box.grade.labelRes()),
                                    formatAmount(speciesCount.toLong()),
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            PriceButtons(
                grade = box.grade,
                eggLabel = eggLabel,
                prices = box.prices,
                canAfford = canAfford,
                onBuy = onBuy,
            )
            DinoSecondaryButton(
                text = stringResource(R.string.action_view_odds),
                onClick = onViewOdds,
                iconRes = R.drawable.ic_tab_dex,
                enabled = speciesCount != null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 가격이 하나면 한 줄 가득, 둘이면(희귀 알) "또는" 을 사이에 두고 나란히. */
@Composable
private fun PriceButtons(
    grade: EggGrade,
    eggLabel: String,
    prices: List<CurrencyAmount>,
    canAfford: (CurrencyAmount) -> Boolean,
    onBuy: (Currency) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        prices.forEachIndexed { index, price ->
            if (index > 0) {
                Text(
                    text = stringResource(R.string.shop_price_or),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            PriceButton(
                price = price,
                affordable = canAfford(price),
                contentDescription = stringResource(
                    when (price.currency) {
                        Currency.GOLD -> R.string.cd_shop_buy_with_gold
                        Currency.DIAMOND -> R.string.cd_shop_buy_with_diamond
                    },
                    eggLabel,
                    formatAmount(price.amount),
                ),
                onClick = { onBuy(price.currency) },
                modifier = Modifier
                    .weight(1f)
                    .testTag(priceButtonTag(grade, price.currency)),
            )
        }
    }
}

/** 재화 아이콘 + 가격. TalkBack 은 "골드 500개로 일반 알 사기" 한 문장으로 읽는다. */
@Composable
private fun PriceButton(
    price: CurrencyAmount,
    affordable: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = withUiSound(SoundKey.UI_TAP, onClick),
        modifier = modifier
            .heightIn(min = DinoDimens.MinTouchTarget)
            .semantics { this.contentDescription = contentDescription },
        shape = MaterialTheme.shapes.large,
        colors = if (affordable) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
        contentPadding = PriceButtonPadding,
    ) {
        Icon(
            painter = painterResource(price.currency.iconRes()),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Spacer(Modifier.width(DinoDimens.SpaceS))
        Text(
            text = formatAmount(price.amount),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private val CardBorder = 2.dp
private val EggBoxWidth = 88.dp
private val EggBoxHeight = 104.dp
private val EggImageWidth = 64.dp
private val EggImageHeight = 80.dp
private val PriceButtonPadding = PaddingValues(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceS)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EggBoxCardPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            EggBoxUi.ALL.forEach { box ->
                EggBoxCard(
                    box = box,
                    speciesCount = 11,
                    canAfford = { it.currency == Currency.GOLD && it.amount <= 1_000 },
                    onBuy = {},
                    onViewOdds = {},
                )
            }
        }
    }
}
