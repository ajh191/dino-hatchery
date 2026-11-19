package com.dinohatchery.core.designsystem.component

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.model.EggGrade
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/** 테두리 움직임: 없음 / 깜빡이는 반짝이 픽셀(희귀) / 테두리를 따라 도는 빛 픽셀(전설). */
enum class PixelFrameEffect { NONE, TWINKLE, ORBIT }

/**
 * 각진 도트 카드 테두리의 색 (명세 11-1, 결정 D-213).
 * 2칸 두께: 바깥 칸 = [outline], 안쪽 칸 = 빛을 받는 위·왼쪽 [light] / 아래·오른쪽 [dark] (스프라이트처럼 빛은 왼쪽 위).
 */
@Immutable
data class PixelFrameStyle(
    val outline: Color,
    val light: Color,
    val dark: Color,
    val effect: PixelFrameEffect = PixelFrameEffect.NONE,
    /** 반짝이·빛 픽셀 가운데 색. */
    val sparkle: Color = DinoColors.FrameSparkleCore,
    /** 반짝이 팔·빛 꼬리 색. */
    val glow: Color = DinoColors.FrameSparkleCore,
)

object PixelFrameDefaults {
    /** 테두리 도트 한 칸 크기. 화면 픽셀로 반올림해 정수 칸으로 그린다. */
    val Pixel: Dp = 3.dp

    /** 테두리 두께(2칸). 안쪽 내용은 이보다 더 띄운다. */
    val Thickness: Dp = Pixel * 2

    /** 카드 안쪽 여백: 테두리(6dp) 안쪽으로 2dp 더. 예전 둥근 카드 여백(8dp)과 같아 이름 글자 폭이 그대로다. */
    val CardPadding: Dp = Thickness + 2.dp

    /** 등급 테두리: 일반 = 초록 / 희귀 = 파랑-보라 + 반짝이 / 전설 = 금색 + 도는 빛. */
    fun grade(grade: EggGrade): PixelFrameStyle = when (grade) {
        EggGrade.COMMON -> PixelFrameStyle(
            outline = DinoColors.FrameCommonOutline,
            light = DinoColors.FrameCommonLight,
            dark = DinoColors.GradeCommon,
        )
        EggGrade.RARE -> PixelFrameStyle(
            outline = DinoColors.FrameRareOutline,
            light = DinoColors.FrameRareLight,
            dark = DinoColors.FrameRareDark,
            effect = PixelFrameEffect.TWINKLE,
            glow = DinoColors.FrameRareSparkle,
        )
        EggGrade.LEGENDARY -> PixelFrameStyle(
            outline = DinoColors.FrameLegendaryOutline,
            light = DinoColors.FrameLegendaryLight,
            dark = DinoColors.GradeLegendary,
            effect = PixelFrameEffect.ORBIT,
            glow = DinoColors.FrameLegendaryGlow,
        )
    }

    /** 등급이 없는 테두리(미획득·고를 수 없음·고름 표시): 한 색 + 밝은 안쪽 칸. */
    fun plain(color: Color): PixelFrameStyle = PixelFrameStyle(
        outline = color,
        light = lerp(color, Color.White, PLAIN_LIGHTEN),
        dark = lerp(color, Color.White, PLAIN_LIGHTEN / 2),
    )

    private const val PLAIN_LIGHTEN = 0.55f
}

/**
 * 도트 카드 테두리 + 바탕. 모서리 한 칸을 깎은 사각형으로 자르고(누름 물결도 그 안에서만),
 * 내용 위에 2칸 두께 테두리를 그린다. 안쪽 내용은 [PixelFrameDefaults.Thickness] 보다 넉넉히 띄운다.
 *
 * 결정(D-213): 움직이는 테두리(희귀·전설)는 그리기만 다시 한다(화면 재구성 없음). 칸 단위로 움직일 때만 다시 그린다.
 */
fun Modifier.pixelFrame(
    style: PixelFrameStyle,
    background: Color,
    pixel: Dp = PixelFrameDefaults.Pixel,
): Modifier = this
    .clip(PixelNotchShape(pixel))
    .then(PixelFrameElement(style, pixel))
    .background(background)

/** 모서리 한 칸([pixel])을 깎은 사각형. 도트 테두리 바깥 모양과 같다. */
data class PixelNotchShape(val pixel: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val n = with(density) { max(1, pixel.toPx().roundToInt()) }.toFloat()
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(n, 0f)
            lineTo(w - n, 0f)
            lineTo(w - n, n)
            lineTo(w, n)
            lineTo(w, h - n)
            lineTo(w - n, h - n)
            lineTo(w - n, h)
            lineTo(n, h)
            lineTo(n, h - n)
            lineTo(0f, h - n)
            lineTo(0f, n)
            lineTo(n, n)
            close()
        }
        return Outline.Generic(path)
    }
}

private data class PixelFrameElement(
    val style: PixelFrameStyle,
    val pixel: Dp,
) : ModifierNodeElement<PixelFrameNode>() {
    override fun create(): PixelFrameNode = PixelFrameNode(style, pixel)

    override fun update(node: PixelFrameNode) = node.update(style, pixel)

    override fun InspectorInfo.inspectableProperties() {
        name = "pixelFrame"
        properties["style"] = style
        properties["pixel"] = pixel
    }
}

private class PixelFrameNode(
    var style: PixelFrameStyle,
    var pixel: Dp,
) : Modifier.Node(), DrawModifierNode {

    /** 움직임 칸 번호(시간 / 한 칸 시간). 바뀔 때만 다시 그린다. */
    private var tick = 0L
    private var job: Job? = null

    override fun onAttach() = startEffect()

    fun update(style: PixelFrameStyle, pixel: Dp) {
        val effectChanged = style.effect != this.style.effect
        this.style = style
        this.pixel = pixel
        if (effectChanged && isAttached) {
            job?.cancel()
            startEffect()
        }
        invalidateDraw()
    }

    private fun startEffect() {
        val stepMillis = when (style.effect) {
            PixelFrameEffect.NONE -> return
            PixelFrameEffect.TWINKLE -> TWINKLE_STEP_MILLIS
            PixelFrameEffect.ORBIT -> ORBIT_STEP_MILLIS
        }
        job = coroutineScope.launch {
            while (isActive) {
                // 무한 애니메이션용 프레임: UI 테스트에서는 멈춰 있어도 되는 애니메이션으로 다룬다.
                withInfiniteAnimationFrameMillis { now ->
                    val next = now / stepMillis
                    if (next != tick) {
                        tick = next
                        invalidateDraw()
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        drawPixelFrame(style, cell = max(1, pixel.toPx().roundToInt()), tick = tick)
    }
}

/** 테두리 2칸 + 효과. 모든 사각형이 정수 픽셀 위치·크기라 흐린 가장자리가 없다. */
private fun DrawScope.drawPixelFrame(style: PixelFrameStyle, cell: Int, tick: Long) {
    val w = size.width.toInt()
    val h = size.height.toInt()
    val p = cell
    if (w < p * MIN_CELLS || h < p * MIN_CELLS) return

    // 바깥 칸(외곽선): 모서리 칸은 비워 둔다(각진 둥근 모서리).
    rect(style.outline, p, 0, w - 2 * p, p)
    rect(style.outline, p, h - p, w - 2 * p, p)
    rect(style.outline, 0, p, p, h - 2 * p)
    rect(style.outline, w - p, p, p, h - 2 * p)
    // 안쪽 칸 모서리는 외곽선 색 → 계단이 이어진다.
    rect(style.outline, p, p, p, p)
    rect(style.outline, w - 2 * p, p, p, p)
    rect(style.outline, p, h - 2 * p, p, p)
    rect(style.outline, w - 2 * p, h - 2 * p, p, p)
    // 안쪽 칸: 위·왼쪽은 밝게, 아래·오른쪽은 등급 색.
    rect(style.light, 2 * p, p, w - 4 * p, p)
    rect(style.light, p, 2 * p, p, h - 4 * p)
    rect(style.dark, 2 * p, h - 2 * p, w - 4 * p, p)
    rect(style.dark, w - 2 * p, 2 * p, p, h - 4 * p)

    val ring = FrameRing(w, h, p)
    when (style.effect) {
        PixelFrameEffect.NONE -> Unit
        PixelFrameEffect.TWINKLE -> drawTwinkles(style, ring, tick)
        PixelFrameEffect.ORBIT -> drawOrbit(style, ring, tick)
    }
}

/** 희귀: 테두리 몇 군데에서 반짝이가 차례로 켜졌다 꺼진다(작게 → 크게(+ 모양) → 작게 → 꺼짐). */
private fun DrawScope.drawTwinkles(style: PixelFrameStyle, ring: FrameRing, tick: Long) {
    for (j in TWINKLE_SPOTS.indices) {
        val phase = ((tick + j * TWINKLE_STAGGER) % TWINKLE_CYCLE).toInt()
        if (phase > TWINKLE_SMALL_AGAIN) continue
        val index = (ring.count * TWINKLE_SPOTS[j]).toInt()
        val (x, y) = ring.cellAt(index)
        if (phase == TWINKLE_BIG) {
            val (ox, oy) = ring.outward(index)
            ring.cellAt(index - 1).let { (ax, ay) -> rect(style.glow, ax, ay, ring.cell, ring.cell) }
            ring.cellAt(index + 1).let { (ax, ay) -> rect(style.glow, ax, ay, ring.cell, ring.cell) }
            rect(style.glow, x + ox, y + oy, ring.cell, ring.cell)
            rect(style.glow, x - ox, y - oy, ring.cell, ring.cell)
        }
        rect(style.sparkle, x, y, ring.cell, ring.cell)
    }
}

/**
 * 전설: 빛 픽셀 하나가 꼬리를 달고 시계 방향으로 테두리를 돈다. 밝은 금색 위에서도 잘 보이게
 * 빛은 테두리 두 칸(바깥 외곽선 칸 + 안쪽 칸)을 함께 밝힌다.
 */
private fun DrawScope.drawOrbit(style: PixelFrameStyle, ring: FrameRing, tick: Long) {
    val head = (tick % ring.count).toInt()
    for (k in ORBIT_TRAIL downTo 0) {
        val index = head - k
        val color = if (k == 0) style.sparkle else style.glow
        val (x, y) = ring.cellAt(index)
        val (ox, oy) = ring.outward(index)
        rect(color, x, y, ring.cell, ring.cell)
        rect(color, x + ox, y + oy, ring.cell, ring.cell)
    }
}

/**
 * 안쪽 테두리 칸들을 시계 방향(왼쪽 위 → 오른쪽 위 → 오른쪽 아래 → 왼쪽 아래)으로 센 것.
 * 변의 길이가 칸 크기로 나누어떨어지지 않으면 마지막 칸을 변 끝에 맞춘다(겹쳐도 칸 밖으로 나가지 않는다).
 */
internal class FrameRing(private val w: Int, private val h: Int, val cell: Int) {
    private val across = max(1, ceilDiv(w - 4 * cell, cell))
    private val down = max(1, ceilDiv(h - 4 * cell, cell))
    val count: Int = 2 * (across + down)

    /** [index] 번째 칸의 왼쪽 위(px). 범위를 넘으면 한 바퀴 돌려서 센다. */
    fun cellAt(index: Int): Pair<Int, Int> {
        val i = Math.floorMod(index, count)
        val p = cell
        return when {
            i < across -> minOf(2 * p + i * p, w - 3 * p) to p
            i < across + down -> (w - 2 * p) to minOf(2 * p + (i - across) * p, h - 3 * p)
            i < 2 * across + down -> maxOf(w - 3 * p - (i - across - down) * p, 2 * p) to (h - 2 * p)
            else -> p to maxOf(h - 3 * p - (i - 2 * across - down) * p, 2 * p)
        }
    }

    /** [index] 칸에서 테두리 바깥쪽으로 한 칸(px). */
    fun outward(index: Int): Pair<Int, Int> {
        val i = Math.floorMod(index, count)
        return when {
            i < across -> 0 to -cell
            i < across + down -> cell to 0
            i < 2 * across + down -> 0 to cell
            else -> -cell to 0
        }
    }

    private fun ceilDiv(a: Int, b: Int): Int = (a + b - 1) / b
}

private fun DrawScope.rect(color: Color, x: Int, y: Int, width: Int, height: Int) {
    if (width <= 0 || height <= 0) return
    drawRect(color, topLeft = Offset(x.toFloat(), y.toFloat()), size = Size(width.toFloat(), height.toFloat()))
}

/** 테두리를 그릴 수 있는 가장 작은 크기(칸): 바깥 2 + 안쪽 2 + 가운데 1. */
private const val MIN_CELLS = 5
private const val TWINKLE_STEP_MILLIS = 130L
private const val TWINKLE_CYCLE = 12L
private const val TWINKLE_STAGGER = 3L
private const val TWINKLE_BIG = 1
private const val TWINKLE_SMALL_AGAIN = 2

/** 반짝이 자리: 테두리 한 바퀴 중 위치(0~1). */
private val TWINKLE_SPOTS = floatArrayOf(0.1f, 0.35f, 0.6f, 0.85f)
private const val ORBIT_STEP_MILLIS = 30L
private const val ORBIT_TRAIL = 3

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PixelFramePreview() {
    DinoTheme {
        Row(modifier = Modifier.padding(DinoDimens.SpaceL)) {
            EggGrade.entries.forEach { grade ->
                Box(
                    modifier = Modifier
                        .padding(DinoDimens.SpaceXS)
                        .size(96.dp)
                        .pixelFrame(PixelFrameDefaults.grade(grade), DinoColors.gradeContainer(grade)),
                )
            }
            Box(
                modifier = Modifier
                    .padding(DinoDimens.SpaceXS)
                    .size(96.dp)
                    .pixelFrame(PixelFrameDefaults.plain(Color.Gray), Color.White),
            )
        }
    }
}
