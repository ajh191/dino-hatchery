package com.dinohatchery.feature.shop.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.objectLabelRes
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.DiamondOffer
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.feature.shop.ShopDialog

/**
 * 상점 팝업 하나를 그린다. 바깥 터치·뒤로 가기는 [onDismiss](닫기)와 같다.
 *
 * @param itemCount 가속 아이템 보유 수(구매 완료 팝업의 "이제 N개 있어요"). 모르면 null.
 * @param onGoMissions 다이아 부족 팝업의 [미션 보러 가기](무료 수급처 안내, FN-SHOP-004 — 결제 버튼은 넣지 않는다).
 * @param isGuest 게스트면 유료 다이아 구매 확인에 "앱을 지우면 다이아가 사라질 수 있어요" 한 줄.
 */
@Composable
fun ShopDialogHost(
    dialog: ShopDialog,
    wallet: Wallet?,
    isIncubatorEmpty: Boolean,
    onConfirmPurchase: () -> Unit,
    onPlaceOnIncubator: () -> Unit,
    onGoHatchery: () -> Unit,
    itemCount: (ItemType) -> Int?,
    onGoMiniGame: () -> Unit,
    onDismiss: () -> Unit,
    onGoMissions: () -> Unit = {},
    isGuest: Boolean = true,
) {
    when (dialog) {
        is ShopDialog.ConfirmItemPurchase -> {
            val title = stringResource(R.string.shop_item_confirm_title, stringResource(dialog.type.objectLabelRes()))
            DinoPopup(
                title = title,
                message = spendMessage(dialog.price, wallet),
                iconRes = dialog.type.iconRes(),
                confirmText = stringResource(R.string.action_buy),
                onConfirm = onConfirmPurchase,
                dismissText = stringResource(R.string.action_later),
                onDismissRequest = onDismiss,
            )
        }

        is ShopDialog.ItemPurchased -> {
            val t = itemPurchasedTexts(dialog.type, itemCount(dialog.type))
            DinoPopup(
                title = t.title,
                message = t.message,
                iconRes = dialog.type.iconRes(),
                confirmText = stringResource(R.string.action_go_hatchery),
                onConfirm = onGoHatchery,
                dismissText = stringResource(R.string.action_ok),
                onDismissRequest = onDismiss,
            )
        }

        is ShopDialog.ConfirmPurchase -> {
            val c = confirmPurchaseTexts(dialog.grade, dialog.price, wallet)
            DinoPopup(
                title = c.title,
                message = c.message,
                confirmText = stringResource(R.string.action_buy),
                onConfirm = onConfirmPurchase,
                dismissText = stringResource(R.string.action_later),
                onDismissRequest = onDismiss,
                content = { PopupEgg(grade = dialog.grade, colorVariant = 0) },
            )
        }

        is ShopDialog.NotEnough -> {
            val t = notEnoughTexts(dialog.price, dialog.shortfall)
            DinoPopup(
                title = t.title,
                message = t.message,
                iconRes = dialog.price.currency.iconRes(),
                // 결정(D-240): 다이아가 모자라면 무료로 다이아를 받는 미션으로, 골드면 미니게임으로. 결제 버튼은 넣지 않는다.
                confirmText = stringResource(
                    if (dialog.price.currency == Currency.DIAMOND) R.string.action_go_missions else R.string.action_go_minigame,
                ),
                onConfirm = if (dialog.price.currency == Currency.DIAMOND) onGoMissions else onGoMiniGame,
                dismissText = stringResource(R.string.action_later),
                onDismissRequest = onDismiss,
            )
        }

        is ShopDialog.Purchased -> {
            val t = purchasedTexts(dialog.egg.grade, isIncubatorEmpty)
            DinoPopup(
                title = t.title,
                message = t.message,
                confirmText = t.confirm,
                onConfirm = if (isIncubatorEmpty) onPlaceOnIncubator else onDismiss,
                dismissText = if (isIncubatorEmpty) stringResource(R.string.action_later) else null,
                onDismissRequest = onDismiss,
                content = { PopupEgg(grade = dialog.egg.grade, colorVariant = dialog.egg.colorVariant) },
            )
        }

        is ShopDialog.ConfirmDiamondPurchase -> DinoPopup(
            title = stringResource(R.string.shop_diamond_confirm_title),
            message = listOfNotNull(
                stringResource(R.string.shop_diamond_confirm_message),
                if (isGuest) stringResource(R.string.shop_diamond_confirm_guest) else null,
            ).joinToString(separator = PARAGRAPH_BREAK),
            confirmText = stringResource(R.string.action_buy_with_parent),
            onConfirm = onConfirmPurchase,
            dismissText = stringResource(R.string.action_not_buy),
            onDismissRequest = onDismiss,
            content = { DiamondOfferBig(dialog.offer) },
        )

        is ShopDialog.DiamondPurchased -> DinoPopup(
            title = stringResource(R.string.shop_diamond_purchased_title, formatAmount(dialog.diamonds)),
            message = stringResource(
                if (dialog.recovered) R.string.shop_diamond_recovered_message else R.string.shop_diamond_purchased_message,
            ),
            iconRes = R.drawable.ic_diamond,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )

        is ShopDialog.DiamondPending -> DinoPopup(
            title = stringResource(R.string.shop_diamond_pending_title),
            message = stringResource(R.string.shop_diamond_pending_message, formatAmount(dialog.diamonds)),
            iconRes = R.drawable.ic_clock,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )

        ShopDialog.DiamondCanceled -> DinoPopup(
            title = stringResource(R.string.shop_diamond_canceled_title),
            message = stringResource(R.string.shop_diamond_canceled_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )

        ShopDialog.DiamondFailed -> DinoPopup(
            title = stringResource(R.string.shop_diamond_failed_title),
            message = stringResource(R.string.shop_diamond_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )

        ShopDialog.PurchaseFailed -> DinoPopup(
            title = stringResource(R.string.shop_purchase_failed_title),
            message = stringResource(R.string.shop_purchase_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
    }
}

/** 구매 확인 팝업 가운데: 다이아 수와 가격을 크게(명세 FN-SHOP-004). */
@Composable
private fun DiamondOfferBig(offer: DiamondOffer) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
            Icon(
                painter = painterResource(R.drawable.ic_diamond),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(DiamondIcon),
            )
            Text(
                text = stringResource(R.string.shop_diamond_offer, formatAmount(offer.diamonds)),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        Text(
            text = stringResource(R.string.shop_diamond_confirm_price, offer.formattedPrice),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
    }
}

private val DiamondIcon = 40.dp

/** 팝업 안내 문장 사이 빈 줄. */
private const val PARAGRAPH_BREAK = "\n\n"

private data class PopupTexts(val title: String, val message: String, val confirm: String = "")

@Composable
private fun confirmPurchaseTexts(grade: EggGrade, price: CurrencyAmount, wallet: Wallet?): PopupTexts = PopupTexts(
    title = stringResource(R.string.shop_confirm_title, stringResource(grade.eggLabelRes())),
    message = spendMessage(price, wallet),
)

/** "골드 N개를 써요. 사고 나면 M개가 남아요." (D-104: 아이가 쓰는 양을 이해하게) */
@Composable
private fun spendMessage(price: CurrencyAmount, wallet: Wallet?): String {
    // 확인 팝업은 살 수 있을 때만 뜬다. 잔액이 그 사이 줄었어도 음수로 보이지 않게 0 에서 멈춘다.
    val left = ((wallet?.balanceOf(price.currency) ?: 0) - price.amount).coerceAtLeast(0)
    return stringResource(
        when (price.currency) {
            Currency.GOLD -> R.string.shop_confirm_gold
            Currency.DIAMOND -> R.string.shop_confirm_diamond
        },
        formatAmount(price.amount),
        formatAmount(left),
    )
}

@Composable
private fun itemPurchasedTexts(type: ItemType, count: Int?): PopupTexts = PopupTexts(
    title = stringResource(R.string.shop_item_purchased_title, stringResource(type.objectLabelRes())),
    message = if (count != null) {
        stringResource(R.string.shop_item_purchased_message, formatAmount(count.toLong()))
    } else {
        stringResource(R.string.shop_item_purchased_message_no_count)
    },
)

@Composable
private fun notEnoughTexts(price: CurrencyAmount, shortfall: Long): PopupTexts = when (price.currency) {
    Currency.GOLD -> PopupTexts(
        title = stringResource(R.string.shop_not_enough_gold_title),
        message = stringResource(R.string.shop_not_enough_gold_message, formatAmount(shortfall)),
    )
    // 결정: 다이아는 미니게임에서 얻을 수 없어서, 골드로 살 수 있는 알이 있다고 알려 준다.
    Currency.DIAMOND -> PopupTexts(
        title = stringResource(R.string.shop_not_enough_diamond_title),
        message = stringResource(R.string.shop_not_enough_diamond_message, formatAmount(shortfall)),
    )
}

@Composable
private fun purchasedTexts(grade: EggGrade, isIncubatorEmpty: Boolean): PopupTexts = PopupTexts(
    title = stringResource(R.string.shop_purchased_title, stringResource(grade.eggLabelRes())),
    message = stringResource(
        if (isIncubatorEmpty) R.string.shop_purchased_place_message else R.string.shop_purchased_busy_message,
    ),
    confirm = stringResource(if (isIncubatorEmpty) R.string.action_place_on_incubator else R.string.action_ok),
)

/** 팝업 안의 알 그림. 제목이 알 이름을 읽어 주므로 장식용. */
@Composable
private fun PopupEgg(grade: EggGrade, colorVariant: Int) {
    EggImage(
        grade = grade,
        colorVariant = colorVariant,
        modifier = Modifier
            .size(width = PopupEggWidth, height = PopupEggHeight)
            .clearAndSetSemantics {},
    )
}

private val PopupEggWidth = 96.dp
private val PopupEggHeight = 120.dp

// ─── 미리보기 ───

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ConfirmPurchasePreview() {
    DinoTheme {
        val t = confirmPurchaseTexts(EggGrade.RARE, CurrencyAmount(Currency.GOLD, 3_000), Wallet(gold = 4_200))
        DinoPopupContent(
            title = t.title,
            message = t.message,
            confirmText = stringResource(R.string.action_buy),
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
            content = { PopupEgg(EggGrade.RARE, 0) },
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun NotEnoughPreview() {
    DinoTheme {
        val t = notEnoughTexts(CurrencyAmount(Currency.GOLD, 500), shortfall = 120)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            iconRes = Currency.GOLD.iconRes(),
            confirmText = stringResource(R.string.action_go_minigame),
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ItemPurchasedPreview() {
    DinoTheme {
        val t = itemPurchasedTexts(ItemType.AUTO_HAMMER, count = 2)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            iconRes = ItemType.AUTO_HAMMER.iconRes(),
            confirmText = stringResource(R.string.action_go_hatchery),
            onConfirm = {},
            dismissText = stringResource(R.string.action_ok),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PurchasedPreview() {
    DinoTheme {
        val egg = Egg(eggId = 3, grade = EggGrade.LEGENDARY, colorVariant = 1, source = EggSource.SHOP, acquiredAt = 0)
        val t = purchasedTexts(egg.grade, isIncubatorEmpty = true)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            confirmText = t.confirm,
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
            content = { PopupEgg(egg.grade, egg.colorVariant) },
        )
    }
}
