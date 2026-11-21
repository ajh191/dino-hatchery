package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount

/** 테스트에서 일시정지 버튼을 찾을 때 쓰는 태그. */
const val RUNNER_PAUSE_TAG = "runner_pause"

/**
 * 러너 상단 표시: 달린 거리(+ 최고 기록), 모은 코인, 일시정지 버튼.
 * 숫자 칸은 누를 수 없는 표시라 Surface 대신 가벼운 Box 로 그린다.
 */
@Composable
fun RunnerHud(
    distanceMeters: Int,
    coins: Int,
    bestScore: Long,
    canPause: Boolean,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val distance = formatAmount(distanceMeters.toLong())
    val distanceDescription = stringResource(R.string.cd_runner_distance, distance)
    val coinDescription = stringResource(R.string.cd_runner_coins, formatAmount(coins.toLong()))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(DinoDimens.SpaceL),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        HudChip(modifier = Modifier.clearAndSetSemantics { contentDescription = distanceDescription }) {
            Column {
                Text(text = stringResource(R.string.runner_distance, distance), style = MaterialTheme.typography.titleLarge)
                if (bestScore > 0) {
                    Text(
                        text = stringResource(R.string.runner_best, formatAmount(bestScore)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HudChip(modifier = Modifier.clearAndSetSemantics { contentDescription = coinDescription }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gold),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(DinoDimens.Icon),
                )
                Text(text = formatAmount(coins.toLong()), style = MaterialTheme.typography.titleLarge)
            }
        }
        Spacer(Modifier.weight(1f))
        if (canPause) {
            FilledTonalIconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(DinoDimens.MinTouchTarget)
                    .testTag(RUNNER_PAUSE_TAG),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pause),
                    contentDescription = stringResource(R.string.cd_pause),
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
        }
    }
}

/**
 * 상단 표시 + 그 아래 왼쪽에 남은 보호막·부활 아이콘(명세 12-2).
 * 결정: [RunnerHud] 는 그대로 두고 아래에 한 줄을 덧붙인다 → 보호막이 없는 공룡은 예전과 똑같다.
 */
@Composable
fun RunnerHudWithStatus(
    distanceMeters: Int,
    coins: Int,
    bestScore: Long,
    canPause: Boolean,
    onPause: () -> Unit,
    shields: Int,
    revives: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RunnerHud(distanceMeters, coins, bestScore, canPause, onPause)
        RunnerAbilityStatus(shields = shields, revives = revives, modifier = Modifier.padding(start = DinoDimens.SpaceL))
    }
}

@Composable
private fun HudChip(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = DinoDimens.MinTouchTarget)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = CHIP_ALPHA))
            .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceXS),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

private const val CHIP_ALPHA = 0.9f

@Preview(showBackground = true, backgroundColor = 0xFFBDE6FF, widthDp = 360)
@Composable
private fun RunnerHudPreview() {
    DinoTheme {
        RunnerHud(distanceMeters = 123, coins = 7, bestScore = 456, canPause = true, onPause = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFBDE6FF, widthDp = 360)
@Composable
private fun RunnerHudFirstRunPreview() {
    DinoTheme {
        RunnerHud(distanceMeters = 0, coins = 0, bestScore = 0, canPause = false, onPause = {}, modifier = Modifier.padding(0.dp))
    }
}
