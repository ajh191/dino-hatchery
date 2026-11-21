package com.dinohatchery.core.designsystem.ability

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.ability.RunnerAbilityType

/**
 * 공룡 한 마리의 미니게임 능력 요약 (명세 12-2). 캐릭터 선택·도감 상세가 같이 쓴다.
 * @param runnerTypes 러닝 능력 종류(아이콘). 전설은 액티브, 패시브 순으로 2개.
 * @param trait "왜 이런 능력일까?" 한 줄.
 */
@Immutable
data class AbilitySummaryUi(
    val name: String,
    val description: String,
    val trait: String,
    val runnerTypes: List<RunnerAbilityType>,
    val bonusItem: BonusItemKind?,
    val meteorBonus: MeteorBonus,
)

fun DinoAbilities.toSummaryUi(): AbilitySummaryUi = AbilitySummaryUi(
    name = name,
    description = description,
    trait = trait,
    runnerTypes = runnerAbilities.map { it.type },
    bonusItem = runnerAbilities.firstNotNullOfOrNull { it.params.item },
    meteorBonus = meteorBonus,
)

/** 능력 아이콘(들). 전설은 2개를 나란히. */
@Composable
fun AbilityIconRow(summary: AbilitySummaryUi, iconSize: Dp, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(IconGap)) {
        summary.runnerTypes.forEach { AbilityIcon(type = it, bonusItem = summary.bonusItem, modifier = Modifier.size(iconSize)) }
    }
}

/**
 * 짧은 능력 요약: [아이콘] 능력 이름 / 한 줄 설명 / "운석 부수기: …" 작은 줄. 캐릭터 선택 카드 아래에 쓴다.
 * 한 덩어리로 읽어 준다(능력 이름, 설명, 운석 보너스).
 */
@Composable
fun AbilitySummaryCompact(summary: AbilitySummaryUi, modifier: Modifier = Modifier) {
    val meteorLabel = stringResource(R.string.meteor_bonus_label)
    val meteorText = meteorBonusText(summary.meteorBonus)
    val description = "${summary.name}. ${summary.description} $meteorLabel: $meteorText"
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(TextGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
            AbilityIconRow(summary, iconSize = CompactIconSize)
            Text(text = summary.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(text = summary.description, style = MaterialTheme.typography.bodySmall)
        Text(
            text = stringResource(R.string.ability_meteor_line, meteorLabel, meteorText),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val IconGap = 2.dp
private val TextGap = 2.dp
private val CompactIconSize = 24.dp

@Preview(showBackground = true, widthDp = 170)
@Composable
private fun AbilitySummaryCompactPreview() {
    DinoTheme {
        AbilitySummaryCompact(
            AbilitySummaryUi(
                name = "왕의 포효",
                description = "포효하면 장애물이 코인으로 바뀌어요! 코인도 더 많이!",
                trait = "아주 강한 턱을 가진 큰 육식 공룡이에요.",
                runnerTypes = listOf(RunnerAbilityType.CLEAR_SCREEN, RunnerAbilityType.COIN_BONUS),
                bonusItem = null,
                meteorBonus = MeteorBonus(MeteorBonusType.BITE, legendary = true),
            ),
            Modifier.padding(DinoDimens.SpaceS),
        )
    }
}
