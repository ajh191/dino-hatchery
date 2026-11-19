package com.dinohatchery.feature.shop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.formatPercent
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.feature.shop.HatchOddsUi
import com.dinohatchery.feature.shop.OddsSpeciesUi

/**
 * 등급별 등장 가능 공룡 목록 + 확률 (명세 9절 확률 공개).
 * 결정: 확률 공개가 도감의 비밀보다 우선이라 아직 못 만난 공룡도 이름과 확률을 보여 준다.
 * 그림만 실루엣으로 두어 처음 부화했을 때 모습을 보는 재미는 남긴다. 이미 모은 공룡에는 "모았어요".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HatchOddsSheet(
    odds: HatchOddsUi,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        HatchOddsContent(odds = odds)
    }
}

@Composable
fun HatchOddsContent(
    odds: HatchOddsUi,
    modifier: Modifier = Modifier,
) {
    val chance = formatPercent(odds.chancePercentEach)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = DinoDimens.SpaceL, end = DinoDimens.SpaceL, bottom = DinoDimens.SpaceXL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(
            text = stringResource(R.string.odds_title, stringResource(odds.grade.eggLabelRes())),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.odds_summary, formatAmount(odds.speciesCount.toLong()), chance),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = refundText(odds.duplicateRefund),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(
                R.string.odds_owned_progress,
                formatAmount(odds.ownedCount.toLong()),
                formatAmount(odds.speciesCount.toLong()),
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        LazyColumn(
            modifier = Modifier.heightIn(max = SheetListMaxHeight),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            items(odds.species, key = { it.speciesId }) { species ->
                OddsRow(species = species, grade = odds.grade, chance = chance)
            }
        }
    }
}

@Composable
private fun refundText(refund: Reward): String = when (refund) {
    is Reward.Gold -> stringResource(R.string.odds_refund_gold, formatAmount(refund.amount))
    is Reward.Diamond -> stringResource(R.string.odds_refund_diamond, formatAmount(refund.amount))
    // GameConfig.DuplicateRefund 는 골드·다이아만 쓴다. 나중에 바뀌면 문구 없이 둔다.
    is Reward.Egg, is Reward.Item -> ""
}

@Composable
private fun OddsRow(species: OddsSpeciesUi, grade: EggGrade, chance: String) {
    val description = stringResource(
        if (species.owned) R.string.cd_odds_row_owned else R.string.cd_odds_row_new,
        species.name,
        chance,
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = RowMinHeight)
                .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Box(modifier = Modifier.clearAndSetSemantics {}) { // 줄 설명이 대신 읽어 준다
                DinoImage(
                    speciesId = species.speciesId,
                    silhouette = !species.owned,
                    modifier = Modifier
                        .size(ImageSize)
                        .clip(MaterialTheme.shapes.small)
                        .background(
                            if (species.owned) DinoColors.gradeContainer(grade) else MaterialTheme.colorScheme.surface,
                        ),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Text(text = species.name, style = MaterialTheme.typography.titleMedium)
                if (species.owned) {
                    Text(
                        text = stringResource(R.string.odds_owned_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                            .padding(horizontal = DinoDimens.SpaceS, vertical = BadgeVerticalPadding),
                    )
                }
            }
            Text(
                text = stringResource(R.string.odds_chance, chance),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private val SheetListMaxHeight = 420.dp
private val RowMinHeight = 64.dp
/** 결정(D-207): 도트 64픽셀이 2배(128px)로 들어가게 안쪽 여백 없이 56dp (420dpi 기준 147px). */
private val ImageSize = 56.dp
private val BadgeVerticalPadding = 2.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun HatchOddsContentPreview() {
    DinoTheme {
        HatchOddsContent(
            odds = HatchOddsUi(
                grade = EggGrade.LEGENDARY,
                chancePercentEach = 20.0,
                species = listOf(
                    OddsSpeciesUi("brachiosaurus", "브라키오사우루스", owned = true),
                    OddsSpeciesUi("tyrannosaurus", "티라노사우루스", owned = false),
                    OddsSpeciesUi("spinosaurus", "스피노사우루스", owned = false),
                    OddsSpeciesUi("giganotosaurus", "기가노토사우루스", owned = false),
                    OddsSpeciesUi("argentinosaurus", "아르헨티노사우루스", owned = false),
                ),
                duplicateRefund = Reward.Diamond(20),
            ),
        )
    }
}
