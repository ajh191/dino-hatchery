package com.dinohatchery.feature.dex.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ability.AbilityIconRow
import com.dinohatchery.core.designsystem.ability.AbilitySummaryUi
import com.dinohatchery.core.designsystem.ability.meteorBonusText
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.ability.RunnerAbilityType

/** 테스트에서 도감 상세의 능력 칸을 찾을 때 쓰는 태그. */
const val DEX_ABILITY_CARD_TAG = "dex_ability_card"

/**
 * 도감 상세의 "미니게임 능력" 칸 (명세 12-2): 능력 아이콘 + 이름 + 설명, 운석 부수기 보너스, "왜 이런 능력일까?" 한 줄.
 * 능력이 공룡의 실제 특징에서 나왔다는 것을 아이가 자연스럽게 읽게 한다.
 */
@Composable
fun DexAbilityCard(ability: AbilitySummaryUi, modifier: Modifier = Modifier) {
    DexInfoCard(
        modifier = modifier.testTag(DEX_ABILITY_CARD_TAG),
        title = stringResource(R.string.dex_ability_title),
        titleIconRes = R.drawable.ic_game_runner,
    ) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            AbilityIconRow(ability, iconSize = IconSize)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = ability.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(text = ability.description, style = MaterialTheme.typography.bodyMedium)
            }
        }
        LabeledLine(label = stringResource(R.string.meteor_bonus_label), text = meteorBonusText(ability.meteorBonus))
        LabeledLine(label = stringResource(R.string.dex_ability_why), text = ability.trait)
    }
}

/** 미획득 공룡: 능력도 "???" 로 가린다(명세 12-2). */
@Composable
fun DexAbilityLockedCard(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_dex_ability_locked)
    DexInfoCard(
        modifier = modifier.testTag(DEX_ABILITY_CARD_TAG),
        title = stringResource(R.string.dex_ability_title),
        titleIconRes = R.drawable.ic_game_runner,
    ) {
        Column(modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
            Text(text = stringResource(R.string.dex_unknown_name), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.dex_ability_locked),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LabeledLine(label: String, text: String) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

private val IconSize = 36.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexAbilityCardPreview() {
    DinoTheme {
        DexAbilityCard(
            AbilitySummaryUi(
                name = "물보라 질주",
                description = "부수며 달리는 동안 코인이 2배! 미끄러질 때도 코인이 2배!",
                trait = "물가에 살며 물고기를 잡아먹었을 것으로 추정돼요.",
                runnerTypes = listOf(RunnerAbilityType.CHARGE, RunnerAbilityType.SLIDE_COIN),
                bonusItem = null,
                meteorBonus = MeteorBonus(MeteorBonusType.BITE, legendary = true),
            ),
            Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexAbilityLockedCardPreview() {
    DinoTheme { DexAbilityLockedCard(Modifier.padding(DinoDimens.SpaceL)) }
}
