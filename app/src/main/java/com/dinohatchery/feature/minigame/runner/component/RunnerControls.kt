package com.dinohatchery.feature.minigame.runner.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.TapHintFinger
import com.dinohatchery.core.designsystem.component.tipAt
import com.dinohatchery.domain.logic.runner.ObstacleHintAction

/** 테스트에서 조작 버튼을 찾을 때 쓰는 태그. */
const val RUNNER_JUMP_BUTTON_TAG = "runner_jump_button"
const val RUNNER_SLIDE_BUTTON_TAG = "runner_slide_button"

/**
 * 3.2.2 조작 버튼: [점프] [슬라이딩]. 화면 아래 땅 부분에 두 손 엄지로 누르기 좋게 양쪽으로 놓는다.
 * 결정: 기본은 왼쪽 점프·오른쪽 슬라이딩. 나중에 "버튼 위치 바꾸기" 설정을 만들면 [jumpOnLeft] 만 넘기면 된다.
 * [슬라이딩] 은 누르고 있는 동안 계속 숙이도록 누름([onSlidePress])과 뗌([onSlideRelease])을 따로 알린다.
 * [점프] 도 뗌([onJumpRelease])을 알린다 — 활공(GLIDE) 능력은 누르고 있는 동안만 천천히 내려온다.
 *
 * @param enabled false 면 흐리게 보이고 눌러도 아무 일도 없다(카운트다운·일시정지·결과 팝업 동안).
 * @param hint 첫 장애물 손가락 안내(R-6, D-322): 이 버튼 위에서 손가락이 톡톡. 그림만이라 버튼은 그대로 눌린다.
 */
@Composable
fun RunnerControls(
    enabled: Boolean,
    onJump: () -> Unit,
    onSlidePress: () -> Unit,
    onSlideRelease: () -> Unit,
    onJumpRelease: () -> Unit = {},
    modifier: Modifier = Modifier,
    jumpOnLeft: Boolean = true,
    hint: ObstacleHintAction? = null,
) {
    val jump: @Composable (Modifier) -> Unit = { buttonModifier ->
        HintedButton(showHint = hint == ObstacleHintAction.JUMP, modifier = buttonModifier) {
            RunnerControlButton(
                label = stringResource(R.string.action_jump),
                iconRes = R.drawable.ic_control_jump,
                color = MaterialTheme.colorScheme.primary,
                enabled = enabled,
                onPress = onJump,
                onRelease = onJumpRelease,
                modifier = Modifier.fillMaxWidth().testTag(RUNNER_JUMP_BUTTON_TAG),
            )
        }
    }
    val slide: @Composable (Modifier) -> Unit = { buttonModifier ->
        HintedButton(showHint = hint == ObstacleHintAction.SLIDE, modifier = buttonModifier) {
            RunnerControlButton(
                label = stringResource(R.string.action_slide),
                iconRes = R.drawable.ic_control_slide,
                color = MaterialTheme.colorScheme.tertiary,
                enabled = enabled,
                onPress = onSlidePress,
                onRelease = onSlideRelease,
                modifier = Modifier.fillMaxWidth().testTag(RUNNER_SLIDE_BUTTON_TAG),
            )
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DinoDimens.SpaceL),
        // 가운데를 비워 두면 왼손·오른손이 서로 다른 버튼을 누르기 쉽다.
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXXL),
    ) {
        if (jumpOnLeft) {
            jump(Modifier.weight(1f))
            slide(Modifier.weight(1f))
        } else {
            slide(Modifier.weight(1f))
            jump(Modifier.weight(1f))
        }
    }
}

/**
 * 버튼 위에 손가락 안내를 겹친다. 손가락은 버튼 아래로 조금 삐져나오므로 버튼(둥글게 잘림) 바깥 칸에 그린다.
 * 손가락 끝은 가운데보다 오른쪽([HintTip]) → 손이 버튼 이름("점프", "슬라이딩")과 화살표를 가리지 않는다.
 */
@Composable
private fun HintedButton(showHint: Boolean, modifier: Modifier, button: @Composable () -> Unit) {
    Box(modifier) {
        button()
        if (showHint) {
            val offset = tipAt(HintTip)
            TapHintFinger(
                modifier = Modifier.align(Alignment.Center).offset(x = offset.x, y = offset.y),
                rippleColor = Color.White,
            )
        }
    }
}

/**
 * 누르는 순간 바로 동작하는 큰 게임 버튼(손을 뗄 때가 아니라 → 점프가 늦지 않다).
 * 누르면 버튼 윗면이 쑥 들어간다. 손가락마다 따로 받으므로 두 버튼을 동시에 눌러도 둘 다 동작한다.
 * TalkBack 에서는 두 번 탭하면 눌렀다 뗀 것과 같다.
 *
 * @param onRelease 손을 뗐을 때. 손가락이 버튼 밖으로 나가거나, 팝업이 떠서 취소되거나,
 *   버튼이 비활성으로 바뀌어도 반드시 한 번 불린다 → "누르고 있음" 이 남지 않는다.
 */
@Composable
private fun RunnerControlButton(
    label: String,
    @DrawableRes iconRes: Int,
    color: Color,
    enabled: Boolean,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    onRelease: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    val press by rememberUpdatedState(onPress)
    val release by rememberUpdatedState(onRelease)
    val faceDrop by animateDpAsState(
        targetValue = if (pressed) ButtonDepth else 0.dp,
        animationSpec = tween(PRESS_ANIM_MILLIS),
        label = "controlPress",
    )
    val shape = MaterialTheme.shapes.extraLarge

    Box(
        modifier = modifier
            .height(ButtonHeight)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(label = label) {
                    if (enabled) {
                        press()
                        release()
                    }
                    enabled
                }
                if (!enabled) disabled()
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    try {
                        press()
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        release()
                    }
                }
            }
            // 버튼 아랫면(진한 색) 위에 윗면이 떠 있다가 누르면 내려앉는다.
            .clip(shape)
            .background(Color.Black.copy(alpha = EDGE_SHADE).compositeOver(color)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = faceDrop, bottom = ButtonDepth - faceDrop)
                .clip(shape)
                .background(color),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null, // 아래 글자가 버튼 이름을 읽어 준다
                tint = Color.White,
                modifier = Modifier.size(IconSize),
            )
            Text(text = label, style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
    }
}

/** 명세 8절 최소 56dp 보다 훨씬 크게: 게임 중에는 화면을 보느라 버튼을 정확히 노리기 어렵다. */
private val ButtonHeight = 104.dp

/** 손가락 안내 끝: 버튼 가운데에서 오른쪽으로(가장 긴 이름 "슬라이딩" 의 반 폭보다 멀리), 살짝 아래. */
private val HintTip = DpOffset(60.dp, 8.dp)
private val ButtonDepth = 6.dp
private val IconSize = 36.dp
private const val EDGE_SHADE = 0.25f
private const val DISABLED_ALPHA = 0.45f
private const val PRESS_ANIM_MILLIS = 60

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91, widthDp = 360)
@Composable
private fun RunnerControlsPreview() {
    DinoTheme {
        RunnerControls(enabled = true, onJump = {}, onSlidePress = {}, onSlideRelease = {}, modifier = Modifier.padding(vertical = DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91, widthDp = 360)
@Composable
private fun RunnerControlsDisabledPreview() {
    DinoTheme {
        RunnerControls(enabled = false, onJump = {}, onSlidePress = {}, onSlideRelease = {}, modifier = Modifier.padding(vertical = DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91, widthDp = 360)
@Composable
private fun RunnerControlsJumpHintPreview() {
    DinoTheme {
        RunnerControls(
            enabled = true,
            onJump = {},
            onSlidePress = {},
            onSlideRelease = {},
            hint = ObstacleHintAction.JUMP,
            modifier = Modifier.padding(vertical = DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91, widthDp = 360)
@Composable
private fun RunnerControlsSlideHintPreview() {
    DinoTheme {
        RunnerControls(
            enabled = true,
            onJump = {},
            onSlidePress = {},
            onSlideRelease = {},
            hint = ObstacleHintAction.SLIDE,
            modifier = Modifier.padding(vertical = DinoDimens.SpaceL),
        )
    }
}
