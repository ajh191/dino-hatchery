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
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.description
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.feature.shop.BoostItemShopUi

/** 테스트에서 아이템 가격 버튼을 찾을 때 쓰는 태그. */
fun itemPriceButtonTag(type: ItemType): String = "item_price_${type.name}"

/**
 * 4.1.2 가속 아이템 카드: 아이템 그림 + 이름 + 한 줄 설명 + 보유 수량 + 가격 버튼.
 * 결정(D-103 과 같음): 잔액이 모자라도 가격 버튼을 누를 수 있다(눌러야 "골드가 조금 모자라요!" 안내를 받는다).
 *
 * 16-5 간식도 이 카드를 쓴다: [eaters] 에 먹는 식성을 주면 식성 그림 + "초식 · 잡식 공룡이 먹어요" 한 줄을 더한다.
 *
 * @param owned 지금 가진 수. 불러오기 전이면 null(문구를 숨긴다).
 */
@Composable
fun BoostItemCard(
    item: BoostItemShopUi,
    owned: Int?,
    affordable: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
    eaters: List<Diet>? = null,
) {
    val name = stringResource(item.type.labelRes())
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CardBorder, MaterialTheme.colorScheme.tertiary),
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
            ) {
                ItemIconBox(type = item.type)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(text = item.type.description(), style = MaterialTheme.typography.bodyLarge)
                    if (!eaters.isNullOrEmpty()) SnackEaters(eaters)
                    if (owned != null) {
                        Text(
                            text = stringResource(R.string.shop_item_owned, formatAmount(owned.toLong())),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            ItemPriceButton(
                item = item,
                name = name,
                affordable = affordable,
                onClick = onBuy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(itemPriceButtonTag(item.type)),
            )
        }
    }
}

/**
 * 팔지 않는 부화 망치 안내 (D-018). 부화장에서 0개일 때도 같은 안내를 하므로, 상점에서 먼저 알려 준다.
 */
@Composable
fun HatchHammerNoteCard(owned: Int?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            ItemIconBox(type = ItemType.HATCH_HAMMER)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
            ) {
                Text(
                    text = stringResource(ItemType.HATCH_HAMMER.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        R.string.shop_hatch_hammer_note,
                        formatAmount(GameConfig.Runner.HATCH_HAMMER_BONUS_DISTANCE_METERS.toLong()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (owned != null) {
                    Text(
                        text = stringResource(R.string.shop_item_owned, formatAmount(owned.toLong())),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** 간식을 먹는 식성: 식성 그림 + "초식 · 잡식 공룡이 먹어요" (16-5 "어떤 공룡이 좋아하는지 아이콘으로"). */
@Composable
private fun SnackEaters(diets: List<Diet>) {
    val names = diets.map { stringResource(it.labelRes()) }.joinToString(stringResource(R.string.shop_snack_diet_separator))
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        diets.forEach { diet ->
            Icon(
                painter = painterResource(diet.iconRes()),
                contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
                tint = Color.Unspecified,
                modifier = Modifier.size(DinoDimens.IconSmall),
            )
        }
        Text(
            text = stringResource(R.string.shop_snack_eaters, names),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** 옆의 이름이 같은 내용을 읽어 주므로 그림은 장식용. */
@Composable
private fun ItemIconBox(type: ItemType) {
    Box(
        modifier = Modifier
            .size(IconBoxSize)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(type.iconRes()),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier
                .size(IconSize)
                .clearAndSetSemantics {},
        )
    }
}

/** 재화 아이콘 + 가격. TalkBack 은 "골드 800개로 자동 망치 사기" 한 문장으로 읽는다. */
@Composable
private fun ItemPriceButton(
    item: BoostItemShopUi,
    name: String,
    affordable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        when (item.price.currency) {
            Currency.GOLD -> R.string.cd_shop_buy_with_gold
            Currency.DIAMOND -> R.string.cd_shop_buy_with_diamond
        },
        name,
        formatAmount(item.price.amount),
    )
    Button(
        onClick = withUiSound(SoundKey.UI_TAP, onClick),
        modifier = modifier
            .heightIn(min = DinoDimens.MinTouchTarget)
            .semantics { contentDescription = description },
        shape = MaterialTheme.shapes.large,
        colors = if (affordable) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
        contentPadding = PriceButtonPadding,
    ) {
        Icon(
            painter = painterResource(item.price.currency.iconRes()),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Spacer(Modifier.width(DinoDimens.SpaceS))
        Text(
            text = formatAmount(item.price.amount),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private val CardBorder = 2.dp
private val IconBoxSize = 72.dp
private val IconSize = 48.dp
private val PriceButtonPadding = PaddingValues(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceS)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun BoostItemCardPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            BoostItemShopUi.ALL.forEachIndexed { index, item ->
                BoostItemCard(item = item, owned = index, affordable = index == 0, onBuy = {})
            }
            HatchHammerNoteCard(owned = 2)
        }
    }
}
