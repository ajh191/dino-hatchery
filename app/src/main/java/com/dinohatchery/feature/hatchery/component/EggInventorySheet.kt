package com.dinohatchery.feature.hatchery.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource

/**
 * 1.2.1 보유 알 목록 바텀시트. 알을 골라 부화대에 올린다.
 * 부화대에 진행 중인 알이 있으면 [canPlaceEgg] = false → 이유를 보여 주고 [올리기] 를 끈다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EggInventorySheet(
    eggs: List<Egg>,
    canPlaceEgg: Boolean,
    onPlaceEgg: (eggId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        EggInventoryContent(eggs = eggs, canPlaceEgg = canPlaceEgg, onPlaceEgg = onPlaceEgg)
    }
}

@Composable
fun EggInventoryContent(
    eggs: List<Egg>,
    canPlaceEgg: Boolean,
    onPlaceEgg: (eggId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = DinoDimens.SpaceL, end = DinoDimens.SpaceL, bottom = DinoDimens.SpaceXL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Text(
            text = stringResource(R.string.egg_sheet_title, formatAmount(eggs.size.toLong())),
            style = MaterialTheme.typography.headlineSmall,
        )
        when {
            eggs.isEmpty() -> Text(
                text = stringResource(R.string.egg_sheet_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = DinoDimens.SpaceXL),
            )

            else -> {
                if (!canPlaceEgg) {
                    Text(
                        text = stringResource(R.string.egg_sheet_busy),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = SheetListMaxHeight),
                    verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                ) {
                    items(eggs, key = { it.eggId }) { egg ->
                        EggRow(egg = egg, canPlaceEgg = canPlaceEgg, onPlace = { onPlaceEgg(egg.eggId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun EggRow(egg: Egg, canPlaceEgg: Boolean, onPlace: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = RowMinHeight)
                .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            // 이름 글자가 같은 내용을 읽어 주므로 알 그림은 장식용.
            EggImage(
                grade = egg.grade,
                colorVariant = egg.colorVariant,
                sparkle = false,
                modifier = Modifier
                    .size(width = EggIconWidth, height = EggIconHeight)
                    .clearAndSetSemantics {},
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(egg.grade.eggLabelRes()), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        R.string.egg_required_taps,
                        formatAmount(GameConfig.Egg.requiredTaps(egg.grade).toLong()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DinoPrimaryButton(text = stringResource(R.string.action_place_egg), onClick = onPlace, enabled = canPlaceEgg)
        }
    }
}

private val SheetListMaxHeight = 420.dp
private val RowMinHeight = 72.dp
private val EggIconWidth = 48.dp
private val EggIconHeight = 60.dp

private val PreviewEggs = listOf(
    Egg(eggId = 1, grade = EggGrade.COMMON, colorVariant = 0, source = EggSource.START, acquiredAt = 0),
    Egg(eggId = 2, grade = EggGrade.RARE, colorVariant = 1, source = EggSource.SHOP, acquiredAt = 0),
    Egg(eggId = 3, grade = EggGrade.LEGENDARY, colorVariant = 2, source = EggSource.REWARD, acquiredAt = 0),
)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EggInventoryContentPreview() {
    DinoTheme { EggInventoryContent(eggs = PreviewEggs, canPlaceEgg = true, onPlaceEgg = {}) }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EggInventoryContentBusyPreview() {
    DinoTheme { EggInventoryContent(eggs = PreviewEggs, canPlaceEgg = false, onPlaceEgg = {}) }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EggInventoryContentEmptyPreview() {
    DinoTheme { EggInventoryContent(eggs = emptyList(), canPlaceEgg = true, onPlaceEgg = {}) }
}
