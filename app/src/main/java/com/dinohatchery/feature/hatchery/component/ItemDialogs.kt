package com.dinohatchery.feature.hatchery.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.objectLabelRes
import com.dinohatchery.core.designsystem.subjectLabelRes
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.feature.hatchery.HatcheryDialog

/**
 * 부화장 아이템 팝업 (FN-MAIN-004).
 *
 * @param confirmTaps 확인 팝업에서 "지금 쓰면 N번 줄어요" 의 N. 자동 망치는 null.
 * @param remainingTaps 지금 남은 탭. N 이 이 값과 같으면 "바로 깨어나요!" 로 알려 준다.
 * @param onGoShop 수량 0 팝업의 [상점에 가기] → 상점의 가속 아이템 목록으로.
 * @param onGoMiniGame 부화 망치 0개 팝업의 [미니게임 하러 가기] (부화 망치는 팔지 않는다).
 */
@Composable
fun HatcheryDialogHost(
    dialog: HatcheryDialog,
    confirmTaps: Int?,
    remainingTaps: Int,
    onConfirmUse: () -> Unit,
    onGoShop: () -> Unit,
    onGoMiniGame: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        is HatcheryDialog.ConfirmUseItem -> {
            val t = confirmUseTexts(dialog.type, confirmTaps, remainingTaps)
            DinoPopup(
                title = t.title,
                message = t.message,
                iconRes = dialog.type.iconRes(),
                confirmText = stringResource(R.string.action_use),
                onConfirm = onConfirmUse,
                dismissText = stringResource(R.string.action_later),
                onDismissRequest = onDismiss,
            )
        }

        is HatcheryDialog.NoItem -> {
            val t = noItemTexts(dialog.type)
            val sold = GameConfig.ItemPrice.forType(dialog.type) != null
            DinoPopup(
                title = t.title,
                message = t.message,
                iconRes = dialog.type.iconRes(),
                confirmText = stringResource(if (sold) R.string.action_go_shop else R.string.action_go_minigame),
                onConfirm = if (sold) onGoShop else onGoMiniGame,
                dismissText = stringResource(R.string.action_later),
                onDismissRequest = onDismiss,
                sound = PopupSound.SOFT_ERROR,
            )
        }

        HatcheryDialog.UseFailed -> DinoPopup(
            title = stringResource(R.string.item_use_failed_title),
            message = stringResource(R.string.item_use_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
    }
}

private data class PopupTexts(val title: String, val message: String)

@Composable
private fun confirmUseTexts(type: ItemType, confirmTaps: Int?, remainingTaps: Int): PopupTexts {
    val title = stringResource(R.string.item_use_title, stringResource(type.objectLabelRes()))
    val message = when {
        type == ItemType.AUTO_HAMMER -> stringResource(
            R.string.item_use_auto_hammer_message,
            formatAmount(GameConfig.Accelerator.AUTO_HAMMER_DURATION_SECONDS.toLong()),
            formatAmount(GameConfig.Accelerator.AUTO_HAMMER_TAPS_PER_SECOND.toLong()),
        )
        confirmTaps != null && confirmTaps >= remainingTaps -> stringResource(R.string.item_use_hatch_now_message)
        type == ItemType.POTION -> stringResource(
            R.string.item_use_potion_message,
            formatAmount(GameConfig.Accelerator.POTION_REMAINING_PERCENT.toLong()),
            formatAmount((confirmTaps ?: 0).toLong()),
        )
        else -> stringResource(R.string.item_use_taps_message, formatAmount((confirmTaps ?: 0).toLong()))
    }
    return PopupTexts(title, message)
}

@Composable
private fun noItemTexts(type: ItemType): PopupTexts = PopupTexts(
    title = stringResource(R.string.item_empty_title, stringResource(type.subjectLabelRes())),
    message = if (GameConfig.ItemPrice.forType(type) != null) {
        stringResource(R.string.item_empty_shop_message)
    } else {
        // 결정(D-018): 부화 망치는 팔지 않으므로 상점 대신 받을 수 있는 곳(공룡 러닝)을 알려 준다.
        stringResource(
            R.string.item_empty_hatch_hammer_message,
            formatAmount(GameConfig.Runner.HATCH_HAMMER_BONUS_DISTANCE_METERS.toLong()),
        )
    },
)

// ─── 미리보기 ───

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ConfirmPotionPreview() {
    DinoTheme {
        val t = confirmUseTexts(ItemType.POTION, confirmTaps = 17, remainingTaps = 58)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            iconRes = ItemType.POTION.iconRes(),
            confirmText = stringResource(R.string.action_use),
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ConfirmAutoHammerPreview() {
    DinoTheme {
        val t = confirmUseTexts(ItemType.AUTO_HAMMER, confirmTaps = null, remainingTaps = 400)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            iconRes = ItemType.AUTO_HAMMER.iconRes(),
            confirmText = stringResource(R.string.action_use),
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun NoItemPreview() {
    DinoTheme {
        val t = noItemTexts(ItemType.AUTO_HAMMER)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            iconRes = ItemType.AUTO_HAMMER.iconRes(),
            confirmText = stringResource(R.string.action_go_shop),
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun NoHatchHammerPreview() {
    DinoTheme {
        val t = noItemTexts(ItemType.HATCH_HAMMER)
        DinoPopupContent(
            title = t.title,
            message = t.message,
            iconRes = ItemType.HATCH_HAMMER.iconRes(),
            confirmText = stringResource(R.string.action_go_minigame),
            onConfirm = {},
            dismissText = stringResource(R.string.action_later),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
