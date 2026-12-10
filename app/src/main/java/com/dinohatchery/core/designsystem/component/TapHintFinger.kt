package com.dinohatchery.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.dinohatchery.core.designsystem.Cocoa
import com.dinohatchery.core.designsystem.CreamVariant
import com.dinohatchery.core.designsystem.DinoTheme
import kotlin.math.roundToInt

/** UI 테스트에서 손가락 안내를 찾을 때 쓰는 태그. */
const val TAP_HINT_TAG = "tap_hint_finger"

/**
 * "여기를 눌러요" 손가락 안내 (docs/RELEASE_CHECKLIST.md R-6, D-322). 글을 못 읽는 아이도 알 수 있게 글자 없이,
 * 공룡처럼 도트로 그린 검지 손가락이 톡 누르고 누른 자리에 동그라미가 퍼진다.
 *
 * 그림만 그리고 터치는 받지 않는다 → 아래에 있는 알·버튼이 그대로 눌린다. 읽어 줄 글도 없다(옆의 안내 문구·버튼 이름이 읽힌다).
 * 손가락 끝은 이 칸의 위쪽 [TipFromLeft] 지점이다. 부르는 쪽은 [tipAt] 으로 손가락 끝이 놓일 자리를 맞춘다.
 *
 * @param rippleColor 누른 자리에 퍼지는 동그라미 색.
 */
@Composable
fun TapHintFinger(
    modifier: Modifier = Modifier,
    rippleColor: Color = MaterialTheme.colorScheme.primary,
) {
    val phase = rememberInfiniteTransition(label = "tapHint").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "tapHintPhase",
    )
    // 박자 값은 그리기 단계에서만 읽는다 → 매 프레임 재구성 없이 다시 그리기만 한다.
    Canvas(modifier.size(FingerWidth, FingerHeight + PressTravel).testTag(TAP_HINT_TAG)) {
        drawTapHint(phase.value, rippleColor)
    }
}

/**
 * 손가락 끝을 부모 칸의 가운데에서 [tip] 만큼 떨어진 곳에 두는 오프셋. `Modifier.align(Alignment.Center).offset(...)` 과 함께 쓴다.
 * 예: `tipAt(DpOffset(0.dp, 10.dp))` = 손가락 끝이 가운데보다 10dp 아래.
 */
fun tipAt(tip: DpOffset): DpOffset = DpOffset(
    x = tip.x + FingerWidth / 2 - TipFromLeft,
    y = tip.y + (FingerHeight + PressTravel) / 2,
)

private fun DrawScope.drawTapHint(phase: Float, rippleColor: Color) {
    // 픽셀이 흐려지지 않게 한 칸을 정수 px 로 맞춘다(공룡 도트와 같은 규칙, 명세 11-2).
    val cell = PixelSize.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val press = pressAmount(phase)
    val top = (PressTravel.toPx() * press).roundToInt().toFloat()
    val tipX = TIP_COLUMN * cell

    rippleProgress(phase)?.let { p ->
        drawCircle(
            color = rippleColor.copy(alpha = RIPPLE_ALPHA * (1f - p)),
            radius = cell * (RIPPLE_START_CELLS + (RIPPLE_END_CELLS - RIPPLE_START_CELLS) * p),
            center = Offset(tipX, top),
            style = Stroke(width = cell * RIPPLE_STROKE_CELLS),
        )
    }
    FINGER.forEachIndexed { row, line ->
        line.forEachIndexed { column, ch ->
            val color = when (ch) {
                'O' -> Cocoa
                'W' -> Color.White
                'S' -> CreamVariant
                else -> return@forEachIndexed
            }
            drawRect(color, topLeft = Offset(column * cell, top + row * cell), size = Size(cell, cell))
        }
    }
}

/** 0 = 들고 있음, 1 = 다 눌렀음. 한 박자: 잠깐 쉼 → 누름 → 잠깐 머묾 → 듦. */
internal fun pressAmount(phase: Float): Float = when {
    phase < PRESS_START -> 0f
    phase < PRESS_DOWN -> (phase - PRESS_START) / (PRESS_DOWN - PRESS_START)
    phase < PRESS_HOLD -> 1f
    phase < PRESS_UP -> 1f - (phase - PRESS_HOLD) / (PRESS_UP - PRESS_HOLD)
    else -> 0f
}

/** 다 누른 순간부터 퍼지는 동그라미의 진행(0~1). 퍼지지 않을 때는 null. */
internal fun rippleProgress(phase: Float): Float? =
    if (phase < PRESS_DOWN || phase >= RIPPLE_END) null else (phase - PRESS_DOWN) / (RIPPLE_END - PRESS_DOWN)

/** 위를 가리키는 검지 손가락 12×16 칸. O = 테두리, W = 흰 손, S = 그늘(오른쪽·아래). */
private val FINGER = listOf(
    "....OO......",
    "...OWWO.....",
    "...OWSO.....",
    "...OWSO.....",
    "...OWSOOO...",
    "...OWSOWSOO.",
    ".OOOWSOWSOWO",
    "OWWOWSOWSOSO",
    "OWWOWWWWWWSO",
    "OWWWWWWWWWSO",
    "OWWWWWWWWWSO",
    ".OWWWWWWWWSO",
    ".OWWWWWWWSO.",
    "..OWWWWWWSO.",
    "..OWWWWWSO..",
    "...OOOOOO...",
)
private const val COLUMNS = 12
private const val ROWS = 16

/** 손가락 끝 = 4·5번 칸 사이(왼쪽에서 5칸). */
private const val TIP_COLUMN = 5

private val PixelSize: Dp = 4.dp
private val FingerWidth: Dp = PixelSize * COLUMNS
private val FingerHeight: Dp = PixelSize * ROWS
private val TipFromLeft: Dp = PixelSize * TIP_COLUMN

/** 누를 때 손가락이 내려가는 거리. */
private val PressTravel: Dp = 6.dp

private const val CYCLE_MILLIS = 1_200
private const val PRESS_START = 0.25f
private const val PRESS_DOWN = 0.4f
private const val PRESS_HOLD = 0.55f
private const val PRESS_UP = 0.75f
private const val RIPPLE_END = 0.9f
private const val RIPPLE_ALPHA = 0.7f
private const val RIPPLE_START_CELLS = 2f
private const val RIPPLE_END_CELLS = 6f
private const val RIPPLE_STROKE_CELLS = 0.75f

@Preview(showBackground = true, widthDp = 160, heightDp = 160)
@Composable
private fun TapHintFingerPreview() {
    DinoTheme {
        Box(Modifier.padding(48.dp)) { TapHintFinger() }
    }
}
