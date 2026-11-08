package com.dinohatchery.feature.minigame.runner.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.formatAmount

/**
 * 시작 전 안내: 톡 = 점프, 아래로 쓱 = 슬라이딩, "화면을 누르면 시작해요!".
 * 결정: 누를 수 있는 요소가 없는 그림이라 터치는 아래의 게임 화면으로 그대로 간다 → 어디를 눌러도 시작.
 */
@Composable
fun RunnerReadyOverlay(modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "readyPulse").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_SCALE,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
        label = "pulse",
    )
    Column(
        modifier = modifier
            .padding(horizontal = DinoDimens.SpaceXL)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = PANEL_ALPHA))
            .padding(DinoDimens.SpaceXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Text(text = stringResource(R.string.minigame_runner_title), style = MaterialTheme.typography.headlineMedium)
        GuideRow(R.drawable.ic_gesture_tap, stringResource(R.string.runner_ready_jump))
        GuideRow(R.drawable.ic_gesture_swipe_down, stringResource(R.string.runner_ready_slide))
        Text(
            text = stringResource(R.string.runner_ready_start),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        )
    }
}

@Composable
private fun GuideRow(@DrawableRes iconRes: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(DinoDimens.IconLarge),
        )
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

/** 다시 달리기 전 3, 2, 1. 숫자가 바뀔 때마다 톡 튀어나온다. */
@Composable
fun RunnerCountdownOverlay(secondsLeft: Int, modifier: Modifier = Modifier) {
    val scale = remember(secondsLeft) { Animatable(COUNTDOWN_START_SCALE) }
    LaunchedEffect(secondsLeft) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    val description = stringResource(R.string.cd_runner_countdown, formatAmount(secondsLeft.toLong()))
    Text(
        text = formatAmount(secondsLeft.toLong()),
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            }
            .graphicsLayer {
                scaleX = scale.value * COUNTDOWN_SIZE
                scaleY = scale.value * COUNTDOWN_SIZE
            },
    )
}

/** 일시정지 팝업. 바깥을 누르거나 뒤로 가기 = 계속하기. [그만하기] = 여기까지 정산. */
@Composable
fun RunnerPauseDialog(onResume: () -> Unit, onQuit: () -> Unit) {
    DinoPopup(
        title = stringResource(R.string.runner_paused_title),
        message = stringResource(R.string.runner_paused_message),
        confirmText = stringResource(R.string.action_resume),
        onConfirm = onResume,
        onDismissRequest = onResume,
        dismissText = stringResource(R.string.action_quit),
        onDismiss = onQuit,
    )
}

private const val PANEL_ALPHA = 0.92f
private const val PULSE_SCALE = 1.08f
private const val PULSE_MILLIS = 700
private const val COUNTDOWN_START_SCALE = 0.4f
private const val COUNTDOWN_SIZE = 1.6f

@Preview(showBackground = true, backgroundColor = 0xFFBDE6FF, widthDp = 360)
@Composable
private fun RunnerReadyOverlayPreview() {
    DinoTheme { RunnerReadyOverlay(Modifier.padding(vertical = DinoDimens.SpaceXL)) }
}

@Preview(showBackground = true, backgroundColor = 0xFFBDE6FF)
@Composable
private fun RunnerCountdownOverlayPreview() {
    DinoTheme { RunnerCountdownOverlay(secondsLeft = 3, modifier = Modifier.padding(DinoDimens.SpaceXXL)) }
}
