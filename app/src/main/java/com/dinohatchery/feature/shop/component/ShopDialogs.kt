package com.dinohatchery.feature.shop.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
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
 * @param onGoMissions 다이아 부족 팝업의 [미션 보러 가기](다이아를 받는 곳 안내).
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

        // 16-5 간식: 부화장이 아니라 도감에서 준다 → [확인] 만.
        is ShopDialog.ItemPurchased -> if (dialog.type.isSnack) {
            DinoPopup(
                title = stringResource(R.string.shop_item_purchased_title, stringResource(dialog.type.objectLabelRes())),
                message = itemCount(dialog.type)?.let {
                    stringResource(R.string.shop_snack_purchased_message, formatAmount(it.toLong()))
                } ?: stringResource(R.string.shop_snack_purchased_message_no_count),
                iconRes = dialog.type.iconRes(),
                confirmText = stringResource(R.string.action_ok),
                onConfirm = onDismiss,
                onDismissRequest = onDismiss,
                sound = PopupSound.NONE,
            )
        } else {
            val t = itemPurchasedTexts(dialog.type, itemCount(dialog.type))
            DinoPopup(
                title = t.title,
                message = t.message,
                iconRes = dialog.type.iconRes(),
                confirmText = stringResource(R.string.action_go_hatchery),
                onConfirm = onGoHatchery,
                dismissText = stringResource(R.string.action_ok),
                onDismissRequest = onDismiss,
                // 산 순간 purchase_ok 가 난다.
                sound = PopupSound.NONE,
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
                // 결정(D-240): 다이아가 모자라면 다이아를 받는 미션으로, 골드면 미니게임으로.
                confirmText = stringResource(
                    if (dialog.price.currency == Currency.DIAMOND) R.string.action_go_missions else R.string.action_go_minigame,
                ),
                onConfirm = if (dialog.price.currency == Currency.DIAMOND) onGoMissions else onGoMiniGame,
                dismissText = stringResource(R.string.action_later),
                onDismissRequest = onDismiss,
                sound = PopupSound.SOFT_ERROR,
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
                sound = PopupSound.NONE,
                content = { PopupEgg(grade = dialog.egg.grade, colorVariant = dialog.egg.colorVariant) },
            )
        }

        ShopDialog.PurchaseFailed -> DinoPopup(
            title = stringResource(R.string.shop_purchase_failed_title),
            message = stringResource(R.string.shop_purchase_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
    }
}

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
