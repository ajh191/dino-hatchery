package com.dinohatchery.feature.minigame.meteor.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

/** 테스트에서 남은 시간·단단함·일시정지 버튼을 찾을 때 쓰는 태그. 숫자는 contentDescription 에 들어 있다. */
const val METEOR_TIMER_TAG = "meteor_timer"
const val METEOR_DURABILITY_TAG = "meteor_durability"
const val METEOR_PAUSE_TAG = "meteor_pause"

/**
 * 운석 부수기 상단 표시: 남은 시간(초) + 일시정지 버튼, 부드럽게 줄어드는 시간 막대, 운석 단단함 막대.
 * 마지막 3초(FN-GAME-002)는 시간 칸·막대가 빨갛게 바뀌고 숫자가 두근두근 커졌다 작아진다.
 *
 * @param timeFraction 남은 시간 비율(1 → 0). 그릴 때마다 읽는다.
 * @param frameTick 프레임 시각. 그리기 단계에서만 읽어서 막대만 다시 그린다(화면 구성은 그대로).
 */
@Composable
fun MeteorHud(
    secondsLeft: Int,
    isTimerWarning: Boolean,
    timeFraction: () -> Float,
    frameTick: () -> Long,
    remainingDurability: Int,
    durability: Int,
    canPause: Boolean,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimerChip(secondsLeft = secondsLeft, isWarning = isTimerWarning)
            Spacer(Modifier.weight(1f))
            if (canPause) {
                FilledTonalIconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(DinoDimens.MinTouchTarget)
                        .testTag(METEOR_PAUSE_TAG),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pause),
                        contentDescription = stringResource(R.string.cd_pause),
                        modifier = Modifier.size(DinoDimens.IconLarge),
                    )
                }
            } else {
                // 버튼이 사라져도 줄 높이가 같게 자리를 남긴다(아래 막대가 출렁이지 않음).
                Spacer(Modifier.size(DinoDimens.MinTouchTarget))
            }
        }
        TimeBar(timeFraction = timeFraction, frameTick = frameTick, isWarning = isTimerWarning)
        DurabilityPanel(remaining = remainingDurability, total = durability)
    }
}

@Composable
private fun TimerChip(secondsLeft: Int, isWarning: Boolean) {
    val seconds = formatAmount(secondsLeft.toLong())
    val description = stringResource(R.string.cd_meteor_time_left, seconds)
    // 두근두근은 마지막 3초에만 돌린다(그 전에는 애니메이션 프레임을 쓰지 않는다).
    val pulse = if (isWarning) warningPulse() else 1f
    Row(
        modifier = Modifier
            .testTag(METEOR_TIMER_TAG)
            .clearAndSetSemantics { contentDescription = description }
            .heightIn(min = DinoDimens.MinTouchTarget)
            .clip(MaterialTheme.shapes.medium)
            .background(if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surface)
            .padding(horizontal = DinoDimens.SpaceL),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info_period),
            contentDescription = null,
            tint = if (isWarning) Color.White else Color.Unspecified,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Text(
            text = stringResource(R.string.meteor_time_left, seconds),
            style = MaterialTheme.typography.headlineSmall,
            color = if (isWarning) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        )
    }
}

@Composable
private fun warningPulse(): Float {
    val pulse by rememberInfiniteTransition(label = "timerPulse").animateFloat(
        initialValue = 1f,
        targetValue = WARNING_PULSE_SCALE,
        animationSpec = infiniteRepeatable(tween(WARNING_PULSE_MILLIS), RepeatMode.Reverse),
        label = "pulse",
    )
    return pulse
}

/** 남은 시간 막대. 프레임마다 그리기만 다시 한다. */
@Composable
private fun TimeBar(timeFraction: () -> Float, frameTick: () -> Long, isWarning: Boolean) {
    val track = Color.White.copy(alpha = TRACK_ALPHA)
    val fill = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(TimeBarHeight)
            .drawBehind {
                frameTick() // 프레임 시각을 읽어 둔다 → 바뀌면 막대만 다시 그린다.
                val corner = CornerRadius(size.height / 2)
                drawRoundRect(color = track, cornerRadius = corner)
                val width = size.width * timeFraction().coerceIn(0f, 1f)
                if (width > 0f) drawRoundRect(color = fill, size = Size(width, size.height), cornerRadius = corner)
            },
    )
}

/** "운석 단단함 95 / 120" + 줄어드는 막대. */
@Composable
private fun DurabilityPanel(remaining: Int, total: Int) {
    val remainingText = formatAmount(remaining.toLong())
    val totalText = formatAmount(total.toLong())
    val description = stringResource(R.string.cd_meteor_durability, remainingText, totalText)
    val fraction by animateFloatAsState(
        targetValue = if (total <= 0) 0f else remaining.toFloat() / total,
        animationSpec = tween(DURABILITY_ANIM_MILLIS),
        label = "durability",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(METEOR_DURABILITY_TAG)
            .clearAndSetSemantics { contentDescription = description }
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.meteor_durability_label),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.meteor_durability, remainingText, totalText),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DurabilityBarHeight)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

private const val TRACK_ALPHA = 0.25f
private const val WARNING_PULSE_SCALE = 1.18f
private const val WARNING_PULSE_MILLIS = 250
private const val DURABILITY_ANIM_MILLIS = 120
private val TimeBarHeight = 14.dp
private val DurabilityBarHeight = 12.dp

@Preview(showBackground = true, backgroundColor = 0xFF2E2560, widthDp = 360)
@Composable
private fun MeteorHudPreview() {
    DinoTheme {
        MeteorHud(
            secondsLeft = 9,
            isTimerWarning = false,
            timeFraction = { 0.6f },
            frameTick = { 0L },
            remainingDurability = 72,
            durability = 120,
            canPause = true,
            onPause = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF2E2560, widthDp = 360)
@Composable
private fun MeteorHudWarningPreview() {
    DinoTheme {
        MeteorHud(
            secondsLeft = 3,
            isTimerWarning = true,
            timeFraction = { 0.18f },
            frameTick = { 0L },
            remainingDurability = 14,
            durability = 120,
            canPause = true,
            onPause = {},
        )
    }
}
