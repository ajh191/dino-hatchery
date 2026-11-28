package com.dinohatchery.feature.minigame.meteor.component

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.formatAmount

/**
 * 시작 전 안내(운석 아래에 놓는다): 규칙 + "운석을 톡 누르면 시작해요!".
 * 쉬었다 이어 할 때는 규칙 없이 "운석을 톡 누르면 이어서 해요!".
 * 결정: 누를 수 없는 Column 이라 터치를 막지 않는다 → 안내 위를 눌러도 아래 운석에는 영향이 없고, 운석은 늘 비어 있다.
 */
@Composable
fun MeteorReadyPanel(
    isResume: Boolean,
    modifier: Modifier = Modifier,
    timeLimitMillis: Long = GameConfig.Meteor.TIME_LIMIT_MILLIS,
    tapsToBreak: Int = GameConfig.Meteor.DURABILITY / GameConfig.Meteor.DAMAGE_PER_TAP,
) {
    val pulse by rememberInfiniteTransition(label = "readyPulse").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_SCALE,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
        label = "pulse",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .padding(DinoDimens.SpaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        if (!isResume) {
            Text(text = stringResource(R.string.minigame_meteor_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    R.string.meteor_ready_message,
                    // 공룡 보너스(TIME·COMBO·FINISHER·BITE)가 반영된 이 판의 시간·탭 수.
                    formatAmount(timeLimitMillis / MILLIS_PER_SECOND),
                    formatAmount(tapsToBreak.toLong()),
                ),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = stringResource(if (isResume) R.string.meteor_ready_resume else R.string.meteor_ready_start),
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

/** 부쉈을 때 "쾅! 부쉈어요!", 시간이 끝났을 때 "시간 끝!" 큰 글자. 톡 튀어나온다. TalkBack 이 바로 읽는다. */
@Composable
fun MeteorFinishBanner(broken: Boolean, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(BANNER_START_SCALE) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    Text(
        text = stringResource(if (broken) R.string.meteor_broken_banner else R.string.meteor_time_up_banner),
        style = MaterialTheme.typography.displaySmall,
        color = if (broken) BrokenBannerColor else Color.White,
        textAlign = TextAlign.Center,
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
    )
}

/**
 * 하는 중 운석 아래 한 줄(명세 12-4): 마무리 구간이면 "마무리 한 방! 2배로 세게!"(FINISHER),
 * 아니면 콤보가 이어지는 동안 "콤보 12!"(COMBO), 약점이 보이면 "반짝이는 약점을 눌러 봐요!"(WEAK_SPOT).
 * 보여 줄 것이 없으면 아무것도 그리지 않는다. 콤보 숫자는 오를 때마다 통 튄다.
 *
 * @param finisherTimes 마무리 구간의 배율 글자(예 "2"). null 이면 마무리 구간이 아니다.
 * @param combo 보여 줄 콤보 수. null 이면 보여 주지 않는다.
 */
@Composable
fun MeteorBonusStatus(
    finisherTimes: String?,
    combo: Int?,
    showWeakSpotHint: Boolean,
    modifier: Modifier = Modifier,
) {
    val (text, color) = when {
        finisherTimes != null -> stringResource(R.string.meteor_finisher_active, finisherTimes) to BrokenBannerColor
        combo != null -> stringResource(R.string.meteor_combo, formatAmount(combo.toLong())) to ComboColor
        showWeakSpotHint -> stringResource(R.string.meteor_weak_spot_hint) to Color.White
        else -> return
    }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(combo, finisherTimes) {
        scale.snapTo(STATUS_BUMP_SCALE)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    Text(
        text = text,
        style = if (finisherTimes != null || combo != null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
        color = color,
        textAlign = TextAlign.Center,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

/**
 * 쉬는 팝업. 바깥을 누르거나 뒤로 가기 = 계속하기.
 * 결정: [그만하기] 는 정산 없이 로비로 돌아간다. 운석 부수기 보상은 결과(부숨/시간 끝)에 따라 정해지므로
 * 도중에 그만두면 받을 것이 없고, 실패 보상(골드 30)을 몇 초 만에 받는 일도 막는다. 팝업에 미리 알려 준다.
 */
@Composable
fun MeteorPauseDialog(onResume: () -> Unit, onQuit: () -> Unit) {
    DinoPopup(
        title = stringResource(R.string.runner_paused_title),
        message = stringResource(R.string.meteor_paused_message),
        confirmText = stringResource(R.string.action_resume),
        onConfirm = onResume,
        onDismissRequest = onResume,
        dismissText = stringResource(R.string.action_quit),
        onDismiss = onQuit,
    )
}

private const val MILLIS_PER_SECOND = 1_000L
private const val PULSE_SCALE = 1.08f
private const val PULSE_MILLIS = 700
private const val BANNER_START_SCALE = 0.4f
private val BrokenBannerColor = Color(0xFFFFE082)
private val ComboColor = Color(0xFF80DEEA)
private const val STATUS_BUMP_SCALE = 1.25f

@Preview(showBackground = true, backgroundColor = 0xFF2E2560, widthDp = 360)
@Composable
private fun MeteorComboStatusPreview() {
    DinoTheme { MeteorBonusStatus(finisherTimes = null, combo = 12, showWeakSpotHint = false, modifier = Modifier.padding(DinoDimens.SpaceL)) }
}

@Preview(showBackground = true, backgroundColor = 0xFF2E2560, widthDp = 360)
@Composable
private fun MeteorFinisherStatusPreview() {
    DinoTheme { MeteorBonusStatus(finisherTimes = "2", combo = null, showWeakSpotHint = false, modifier = Modifier.padding(DinoDimens.SpaceL)) }
}

@Preview(showBackground = true, backgroundColor = 0xFF2E2560, widthDp = 360)
@Composable
private fun MeteorReadyPanelPreview() {
    DinoTheme { MeteorReadyPanel(isResume = false, modifier = Modifier.padding(DinoDimens.SpaceL)) }
}

@Preview(showBackground = true, backgroundColor = 0xFF2E2560, widthDp = 360)
@Composable
private fun MeteorResumePanelPreview() {
    DinoTheme { MeteorReadyPanel(isResume = true, modifier = Modifier.padding(DinoDimens.SpaceL)) }
}

@Preview(showBackground = true, backgroundColor = 0xFF2E2560)
@Composable
private fun MeteorFinishBannerPreview() {
    DinoTheme { MeteorFinishBanner(broken = true, modifier = Modifier.padding(DinoDimens.SpaceXL)) }
}
