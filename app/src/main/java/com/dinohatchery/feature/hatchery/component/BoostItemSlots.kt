package com.dinohatchery.feature.hatchery.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.core.designsystem.subjectLabelRes
import com.dinohatchery.domain.model.ItemType

/** 테스트에서 아이템 버튼을 찾을 때 쓰는 태그. */
fun itemSlotTag(type: ItemType): String = "item_slot_${type.name}"

/**
 * 1.1.3 가속 도구 슬롯: [자동 망치] [부화 물약] [부화 망치] 버튼 + 보유 수량.
 *
 * - 결정: 수량이 0 이어도 누를 수 있다(눌러야 "상점에서 구매할까요?" 안내를 받는다). 대신 그림을 흐리게 그린다.
 * - 자동 망치가 작동 중이면 수량 대신 남은 초를 보여 주고, 눌러도 아무 일도 없다(ViewModel 이 무시).
 * - 알을 연타하다 잘못 누르지 않게 알과 떨어진 아래쪽에 둔다.
 */
@Composable
fun BoostItemSlots(
    counts: Map<ItemType, Int>,
    autoHammerSecondsLeft: Int?,
    enabled: Boolean,
    onItemClick: (ItemType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        ItemType.entries.forEach { type ->
            BoostItemSlot(
                type = type,
                count = counts[type] ?: 0,
                activeSecondsLeft = autoHammerSecondsLeft.takeIf { type == ItemType.AUTO_HAMMER },
                enabled = enabled,
                onClick = { onItemClick(type) },
                modifier = Modifier
                    .weight(1f)
                    .testTag(itemSlotTag(type)),
            )
        }
    }
}

@Composable
private fun BoostItemSlot(
    type: ItemType,
    count: Int,
    activeSecondsLeft: Int?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(type.labelRes())
    val active = activeSecondsLeft != null
    val description = when {
        activeSecondsLeft != null -> stringResource(
            R.string.cd_item_slot_active,
            stringResource(type.subjectLabelRes()),
            formatAmount(activeSecondsLeft.toLong()),
        )
        count > 0 -> stringResource(R.string.cd_item_slot, label, formatAmount(count.toLong()))
        else -> stringResource(R.string.cd_item_slot_empty, label)
    }
    Surface(
        onClick = onClick,
        enabled = enabled && !active,
        modifier = modifier
            .heightIn(min = SlotMinHeight)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            },
        shape = MaterialTheme.shapes.medium,
        color = if (active) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(SlotBorder, if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DinoDimens.SpaceXS, vertical = DinoDimens.SpaceS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(type.iconRes()),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier
                        .size(DinoDimens.IconLarge)
                        .alpha(if (count > 0 || active) 1f else EMPTY_ALPHA),
                )
                CountBadge(
                    text = if (activeSecondsLeft != null) {
                        stringResource(R.string.item_active_seconds, formatAmount(activeSecondsLeft.toLong()))
                    } else {
                        stringResource(R.string.item_count, formatAmount(count.toLong()))
                    },
                    highlighted = active || count > 0,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = BadgeOffsetX, y = BadgeOffsetY),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun CountBadge(text: String, highlighted: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clearAndSetSemantics {},
        shape = CircleShape,
        color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = DinoDimens.SpaceS - 2.dp, vertical = 1.dp),
        )
    }
}

private val SlotMinHeight = 72.dp
private val SlotBorder = 1.5.dp
private val BadgeOffsetX = 22.dp
private val BadgeOffsetY = (-6).dp
private const val EMPTY_ALPHA = 0.4f

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun BoostItemSlotsPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            BoostItemSlots(
                counts = mapOf(ItemType.AUTO_HAMMER to 2, ItemType.POTION to 1, ItemType.HATCH_HAMMER to 0),
                autoHammerSecondsLeft = null,
                enabled = true,
                onItemClick = {},
            )
            BoostItemSlots(
                counts = mapOf(ItemType.AUTO_HAMMER to 1, ItemType.POTION to 0, ItemType.HATCH_HAMMER to 3),
                autoHammerSecondsLeft = 45,
                enabled = true,
                onItemClick = {},
            )
        }
    }
}
