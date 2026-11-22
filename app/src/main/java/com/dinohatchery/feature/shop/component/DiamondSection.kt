package com.dinohatchery.feature.shop.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.DiamondOffer

/** 테스트에서 다이아 칸을 찾을 때 쓰는 태그. */
const val DIAMOND_SECTION_HEADER_KEY = "diamond_section_header"
fun diamondOfferTag(productId: String): String = "diamond_offer_$productId"

/**
 * 4.1.3 다이아 칸 맨 위: 제목 + "꼭 어른과 함께 사요" 안내 + 무료로도 받을 수 있다는 안내 (명세 9절·FN-SHOP-004).
 * 결정(D-240): 재촉 표현(할인·한정·지금만)·강조 배너 없이, 다른 칸과 같은 모양의 차분한 안내 상자로 둔다.
 */
@Composable
fun DiamondSectionHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
        Text(
            text = stringResource(R.string.shop_diamond_section_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(DinoDimens.SpaceM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_account),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(DinoDimens.IconLarge),
            )
            Text(
                text = stringResource(R.string.shop_diamond_parent_notice),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Text(
            text = stringResource(R.string.shop_diamond_free_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 다이아 상품 한 줄: 다이아 아이콘 + "다이아 330개" + 가격 버튼(Play 가 준 가격 글자 그대로). */
@Composable
fun DiamondOfferCard(
    offer: DiamondOffer,
    enabled: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val diamonds = formatAmount(offer.diamonds)
    val description = stringResource(R.string.cd_shop_diamond_offer, diamonds, offer.formattedPrice)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CardBorder, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Box(
                modifier = Modifier
                    .size(IconBox)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_diamond),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
            Text(
                text = stringResource(R.string.shop_diamond_offer, diamonds),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onBuy,
                enabled = enabled,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .widthIn(min = PriceButtonWidth)
                    .heightIn(min = DinoDimens.MinTouchTarget)
                    .testTag(diamondOfferTag(offer.productId))
                    .clearAndSetSemantics { contentDescription = description },
            ) {
                Text(text = offer.formattedPrice, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/** 불러오는 중 / 결제를 쓸 수 없음(+ [다시 불러오기]). */
@Composable
fun DiamondShelfNote(loading: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(DinoDimens.IconLarge))
            Text(text = stringResource(R.string.shop_diamond_loading), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(text = stringResource(R.string.shop_diamond_unavailable), style = MaterialTheme.typography.bodyMedium)
            DinoSecondaryButton(
                text = stringResource(R.string.action_retry_load),
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 보류 중인 결제 안내(결제가 끝나면 다이아가 들어온다). */
@Composable
fun PendingDiamondNote(diamonds: Long, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_clock),
            contentDescription = null,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Text(
            text = stringResource(R.string.shop_diamond_pending, formatAmount(diamonds)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private val CardBorder = 2.dp
private val IconBox = 48.dp
private val PriceButtonWidth = 112.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DiamondSectionPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            DiamondSectionHeader()
            GameConfig.PaidDiamond.PRODUCTS.forEachIndexed { i, product ->
                DiamondOfferCard(
                    offer = DiamondOffer(product, listOf("₩1,200", "₩5,900", "₩12,000")[i]),
                    enabled = true,
                    onBuy = {},
                )
            }
            PendingDiamondNote(diamonds = 330)
            DiamondShelfNote(loading = false, onRetry = {})
        }
    }
}
