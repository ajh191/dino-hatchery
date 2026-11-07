package com.dinohatchery.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Canvas 로 직접 그린 공룡알 (명세 8절). 이미지 에셋이 필요 없다.
 * 등급별 색(일반 초록 / 희귀 보라·파랑 / 전설 금색) + 무늬(점 / 지그재그 띠 / 별) + 균열 3단계.
 * 바닥 그림자 공간이 있어서 가로:세로 = 4:5 비율에서 가장 보기 좋다.
 *
 * @param colorVariant EggEntity.colorVariant. 등급 안에서 색 조합을 고른다.
 * @param sparkle 전설 알의 반짝임 애니메이션. 작은 목록 아이콘에서는 꺼도 된다.
 */
@Composable
fun EggImage(
    grade: EggGrade,
    colorVariant: Int,
    modifier: Modifier = Modifier,
    crackStage: CrackStage = CrackStage.NONE,
    sparkle: Boolean = grade == EggGrade.LEGENDARY,
) {
    val palette = EggPalettes.of(grade, colorVariant)
    val sparklePhase: State<Float>? = if (sparkle) {
        rememberInfiniteTransition(label = "eggSparkle").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SPARKLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "sparklePhase",
        )
    } else {
        null
    }
    // 반짝임 값은 그리기 단계에서만 읽어 매 프레임 재구성 없이 다시 그리기만 한다.
    Canvas(modifier) { drawEgg(palette, grade, crackStage, sparklePhase?.value) }
}

/** 빈 부화대 자리: 점선 알 테두리. */
@Composable
fun EmptyEggSlot(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.width * OUTLINE_RATIO * 1.5f
        inset(left = stroke, top = stroke, right = stroke, bottom = size.height * SHADOW_AREA_RATIO) {
            drawPath(
                path = eggPath(size.width, size.height),
                color = color,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke * 2f, stroke * 1.6f)),
                ),
            )
        }
    }
}

/** 알 색 조합. [base] 몸통, [light] 하이라이트 쪽, [accent] 무늬·테두리. */
@Immutable
data class EggPalette(val base: Color, val light: Color, val accent: Color)

object EggPalettes {
    private val common = listOf(
        EggPalette(base = Color(0xFFB9E8B5), light = Color(0xFFF1FBEF), accent = Color(0xFF4CAF50)),
        EggPalette(base = Color(0xFFD6EDA0), light = Color(0xFFF7FCE8), accent = Color(0xFF7CB342)),
        EggPalette(base = Color(0xFFA8DEC9), light = Color(0xFFEEFAF5), accent = Color(0xFF26A69A)),
    )
    private val rare = listOf(
        EggPalette(base = Color(0xFFC9BFFF), light = Color(0xFFF2EFFF), accent = Color(0xFF6C5CE7)),
        EggPalette(base = Color(0xFFB3D7FF), light = Color(0xFFEEF6FF), accent = Color(0xFF3D7BF0)),
        EggPalette(base = Color(0xFFE0B8F5), light = Color(0xFFF9EFFF), accent = Color(0xFF9C4DCC)),
    )
    private val legendary = listOf(
        EggPalette(base = Color(0xFFFFD86B), light = Color(0xFFFFF7D6), accent = Color(0xFFE09A00)),
        EggPalette(base = Color(0xFFFFC27A), light = Color(0xFFFFF1DE), accent = Color(0xFFE07A00)),
        EggPalette(base = Color(0xFFFFE9A8), light = Color(0xFFFFFFF2), accent = Color(0xFFD4A017)),
    )

    init {
        val count = GameConfig.Egg.COLOR_VARIANT_COUNT
        check(common.size >= count && rare.size >= count && legendary.size >= count) {
            "등급마다 알 색 조합이 GameConfig.Egg.COLOR_VARIANT_COUNT($count)개 이상 있어야 해요"
        }
    }

    fun of(grade: EggGrade, colorVariant: Int): EggPalette {
        val list = when (grade) {
            EggGrade.COMMON -> common
            EggGrade.RARE -> rare
            EggGrade.LEGENDARY -> legendary
        }
        return list[colorVariant.mod(list.size)]
    }
}

// ─── 그리기 ───

private const val SPARKLE_MILLIS = 1_800
private const val OUTLINE_RATIO = 0.022f
private const val CRACK_RATIO = 0.03f
private const val SHADOW_AREA_RATIO = 0.08f
private val CrackColor = Color(0xFF4A3B30)
private val ShadowColor = Color.Black.copy(alpha = 0.10f)
private val HighlightColor = Color.White.copy(alpha = 0.45f)

private fun DrawScope.drawEgg(palette: EggPalette, grade: EggGrade, crackStage: CrackStage, sparklePhase: Float?) {
    val outline = size.width * OUTLINE_RATIO
    // 바닥 그림자
    drawOval(
        color = ShadowColor,
        topLeft = Offset(size.width * 0.18f, size.height * 0.90f),
        size = Size(size.width * 0.64f, size.height * 0.08f),
    )
    inset(left = outline, top = outline, right = outline, bottom = size.height * SHADOW_AREA_RATIO) {
        val w = size.width
        val h = size.height
        val egg = eggPath(w, h)
        drawPath(
            path = egg,
            brush = Brush.radialGradient(
                colors = listOf(palette.light, palette.base),
                center = Offset(w * 0.38f, h * 0.30f),
                radius = maxOf(w, h) * 0.75f,
            ),
        )
        clipPath(egg) {
            drawPattern(grade, palette.accent, w, h)
            drawOval(HighlightColor, topLeft = Offset(w * 0.20f, h * 0.12f), size = Size(w * 0.17f, h * 0.22f))
            drawCracks(crackStage, w, h)
        }
        drawPath(egg, color = palette.accent.copy(alpha = 0.55f), style = Stroke(width = outline))
        if (sparklePhase != null) drawSparkles(sparklePhase, w, h)
    }
}

/** 위가 좁고 아래가 넓은 알 모양. (0,0)~(w,h) 안에 꽉 차게. */
private fun eggPath(w: Float, h: Float) = Path().apply {
    moveTo(0.5f * w, 0f)
    cubicTo(0.80f * w, 0f, w, 0.33f * h, w, 0.62f * h)
    cubicTo(w, 0.88f * h, 0.78f * w, h, 0.5f * w, h)
    cubicTo(0.22f * w, h, 0f, 0.88f * h, 0f, 0.62f * h)
    cubicTo(0f, 0.33f * h, 0.20f * w, 0f, 0.5f * w, 0f)
    close()
}

private fun DrawScope.drawPattern(grade: EggGrade, accent: Color, w: Float, h: Float) {
    when (grade) {
        // 일반: 동글동글 점
        EggGrade.COMMON -> COMMON_SPOTS.forEach { (x, y, r) ->
            drawCircle(accent.copy(alpha = 0.5f), radius = r * w, center = Offset(x * w, y * h))
        }
        // 희귀: 가운데 지그재그 띠 + 작은 점
        EggGrade.RARE -> {
            val band = Path().apply {
                ZIGZAG_TOP.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * w, y * h) else lineTo(x * w, y * h) }
                ZIGZAG_TOP.asReversed().forEach { (x, y) -> lineTo(x * w, (y + ZIGZAG_BAND_HEIGHT) * h) }
                close()
            }
            drawPath(band, accent.copy(alpha = 0.55f))
            RARE_DOTS.forEach { (x, y) -> drawCircle(accent.copy(alpha = 0.45f), radius = 0.035f * w, center = Offset(x * w, y * h)) }
        }
        // 전설: 별
        EggGrade.LEGENDARY -> LEGENDARY_STARS.forEach { (x, y, r) ->
            drawPath(starPath(x * w, y * h, r * w), accent.copy(alpha = 0.65f))
        }
    }
}

private fun DrawScope.drawCracks(stage: CrackStage, w: Float, h: Float) {
    val lines = when (stage) {
        CrackStage.NONE -> return
        CrackStage.CRACK_1 -> CRACK_1_LINES
        CrackStage.CRACK_2 -> CRACK_1_LINES + CRACK_2_LINES
    }
    val stroke = Stroke(width = w * CRACK_RATIO, cap = StrokeCap.Round, join = StrokeJoin.Round)
    lines.forEach { points ->
        val path = Path().apply {
            points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * w, y * h) else lineTo(x * w, y * h) }
        }
        drawPath(path, CrackColor, style = stroke)
    }
}

private fun DrawScope.drawSparkles(phase: Float, w: Float, h: Float) {
    SPARKLES.forEachIndexed { i, (x, y) ->
        val wave = sin(2 * PI * (phase + i / SPARKLES.size.toFloat())).toFloat()
        val alpha = ((wave + 1f) / 2f).coerceIn(0f, 1f)
        val r = w * 0.06f * (0.6f + 0.4f * alpha)
        val cx = x * w
        val cy = y * h
        val sparkle = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx, cy, cx + r, cy)
            quadraticTo(cx, cy, cx, cy + r)
            quadraticTo(cx, cy, cx - r, cy)
            quadraticTo(cx, cy, cx, cy - r)
            close()
        }
        drawPath(sparkle, Color.White.copy(alpha = alpha))
    }
}

private fun starPath(cx: Float, cy: Float, r: Float) = Path().apply {
    val inner = r * 0.45f
    for (i in 0 until STAR_POINTS * 2) {
        val angle = -PI / 2 + i * PI / STAR_POINTS
        val radius = if (i % 2 == 0) r else inner
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private const val STAR_POINTS = 5
private const val ZIGZAG_BAND_HEIGHT = 0.09f

// 알 영역 기준 비율 좌표 (x, y[, 반지름 = 폭 대비]).
private val COMMON_SPOTS = listOf(
    Triple(0.30f, 0.30f, 0.07f), Triple(0.66f, 0.22f, 0.05f), Triple(0.73f, 0.52f, 0.08f),
    Triple(0.28f, 0.66f, 0.06f), Triple(0.53f, 0.82f, 0.07f), Triple(0.47f, 0.47f, 0.045f),
)
private val ZIGZAG_TOP = (0..11).map { i -> (-0.05f + i * 0.1f) to (if (i % 2 == 0) 0.50f else 0.58f) }
private val RARE_DOTS = listOf(0.35f to 0.26f, 0.65f to 0.22f, 0.30f to 0.80f, 0.52f to 0.84f, 0.72f to 0.78f)
private val LEGENDARY_STARS = listOf(
    Triple(0.32f, 0.32f, 0.09f), Triple(0.69f, 0.46f, 0.11f), Triple(0.37f, 0.71f, 0.08f), Triple(0.70f, 0.80f, 0.06f),
)
private val SPARKLES = listOf(0.16f to 0.18f, 0.86f to 0.28f, 0.84f to 0.82f, 0.12f to 0.70f)

/** 균열 1단계: 꼭대기에서 내려오는 금 하나. */
private val CRACK_1_LINES = listOf(
    listOf(0.50f to 0.05f, 0.45f to 0.15f, 0.53f to 0.22f, 0.47f to 0.31f, 0.54f to 0.38f),
)

/** 균열 2단계: 1단계 금이 길어지고 가지 + 양옆 금. */
private val CRACK_2_LINES = listOf(
    listOf(0.54f to 0.38f, 0.48f to 0.46f, 0.55f to 0.53f),
    listOf(0.53f to 0.22f, 0.62f to 0.26f, 0.66f to 0.34f),
    listOf(1.00f to 0.55f, 0.86f to 0.58f, 0.90f to 0.65f, 0.78f to 0.69f),
    listOf(0.00f to 0.60f, 0.14f to 0.62f, 0.10f to 0.70f, 0.22f to 0.74f),
)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EggImagePreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            EggGrade.entries.forEach { grade ->
                Row(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM)) {
                    CrackStage.entries.forEachIndexed { i, stage ->
                        EggImage(
                            grade = grade,
                            colorVariant = i,
                            crackStage = stage,
                            sparkle = false,
                            modifier = Modifier.size(width = 96.dp, height = 120.dp),
                        )
                    }
                }
            }
        }
    }
}
