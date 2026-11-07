package com.dinohatchery.feature.hatchery.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.EmptyEggSlot
import com.dinohatchery.core.designsystem.component.primaryButtonWidth

/**
 * 빈 부화대. 알이 있으면 [다음 알 올리기](FN-MAIN-003), 없으면 [상점에 가기].
 * 결정: [다음 알 올리기] 는 바로 올리지 않고 보유 알 목록(1.2.1)을 열어 아이가 고르게 한다.
 */
@Composable
fun EmptyIncubator(
    hasEggs: Boolean,
    onNextEgg: () -> Unit,
    onGoShop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM, Alignment.CenterVertically),
    ) {
        val description = stringResource(R.string.cd_empty_incubator)
        EmptyEggSlot(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .size(width = SlotWidth, height = SlotHeight)
                .semantics { contentDescription = description },
        )
        Text(text = stringResource(R.string.incubator_empty_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(if (hasEggs) R.string.incubator_empty_has_eggs else R.string.incubator_empty_no_eggs),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (hasEggs) {
            DinoPrimaryButton(
                text = stringResource(R.string.action_next_egg),
                onClick = onNextEgg,
                iconRes = R.drawable.ic_tab_hatchery,
                modifier = Modifier.primaryButtonWidth(),
            )
        } else {
            DinoPrimaryButton(
                text = stringResource(R.string.action_go_shop),
                onClick = onGoShop,
                iconRes = R.drawable.ic_tab_shop,
                modifier = Modifier.primaryButtonWidth(),
            )
        }
    }
}

private val SlotWidth = 160.dp
private val SlotHeight = 200.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EmptyIncubatorPreview() {
    DinoTheme { EmptyIncubator(hasEggs = true, onNextEgg = {}, onGoShop = {}) }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EmptyIncubatorNoEggsPreview() {
    DinoTheme { EmptyIncubator(hasEggs = false, onNextEgg = {}, onGoShop = {}) }
}
