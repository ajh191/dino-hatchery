package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ability.AbilityIcon
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.RunnerAbilityType

/** 테스트에서 능력 안내 말풍선을 찾을 때 쓰는 태그. */
const val RUNNER_ABILITY_TIP_TAG = "runner_ability_tip"

/** 능력 안내 말풍선에 들어갈 내용. */
data class RunnerAbilityTip(
    val speciesId: String,
    val abilityName: String,
    val description: String,
    val iconType: RunnerAbilityType,
    val bonusItem: BonusItemKind?,
)

/**
 * 처음 그 공룡으로 할 때 한 번만 나오는 능력 안내 (명세 12-2): 공룡(말하는 쪽) + 꼬리 달린 말풍선
 * "이 친구는 ○○ 능력이 있어요! (설명)". 시작 안내 패널 맨 위에 붙는다.
 */
@Composable
fun RunnerAbilityTipBubble(tip: RunnerAbilityTip, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_runner_ability_tip, tip.abilityName, tip.description)
    val bubble = MaterialTheme.colorScheme.primaryContainer
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(RUNNER_ABILITY_TIP_TAG)
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DinoImage(speciesId = tip.speciesId, animate = true, modifier = Modifier.size(SpeakerSize))
        // 말풍선 꼬리(공룡 쪽을 가리킨다).
        Canvas(modifier = Modifier.size(TailWidth, TailHeight)) {
            val path = Path().apply {
                moveTo(0f, size.height / 2)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, bubble)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .background(bubble)
                .padding(DinoDimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                AbilityIcon(type = tip.iconType, bonusItem = tip.bonusItem, modifier = Modifier.size(IconSize))
                Text(text = tip.abilityName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(text = stringResource(R.string.runner_ability_tip, tip.abilityName, tip.description), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val SpeakerSize = 56.dp
private val TailWidth = 10.dp
private val TailHeight = 16.dp
private val IconSize = 24.dp

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun RunnerAbilityTipBubblePreview() {
    DinoTheme {
        RunnerAbilityTipBubble(
            RunnerAbilityTip("stegosaurus", "꼬리 가시", "꼬리 가시로 앞 장애물을 쳐 내요!", RunnerAbilityType.SMASH_FRONT, null),
            Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
