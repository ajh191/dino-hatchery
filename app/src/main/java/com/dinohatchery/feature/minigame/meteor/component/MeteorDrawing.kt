package com.dinohatchery.feature.minigame.meteor.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import com.dinohatchery.domain.ability.MeteorWeakSpot
import com.dinohatchery.domain.model.CrackStage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/*
 * 운석 부수기 그림 (FN-GAME-002). 결정: 알·러너처럼 Canvas 로 직접 그린다(그림 파일 불필요, docs/ASSETS.md).
 * 운석 = 울퉁불퉁한 갈색 돌 + 구덩이 + 뒤의 주황 불빛. 남은 단단함 구간마다 균열이 늘고(D-020: 3단계),
 * 마지막 단계에서는 균열 사이로 용암빛이 새어 나온다. 부서지면 조각이 사방으로 튄다.
 * 그리기 단계에서만 애니메이션 값을 읽어서 탭마다 화면을 다시 구성하지 않는다.
 */

/** 테스트에서 운석(두드리는 곳)을 찾을 때 쓰는 태그. */
const val METEOR_TAG = "meteor"

/**
 * 두드리는 운석. 손가락이 닿는 순간(down)을 한 번으로 센다(알 D-046 과 같음): 멀티터치는 새로 닿은 손가락마다 한 번.
 * 받아들일지는 ViewModel(1초 20회 제한)이 정하고, 받아들인 탭만 [feedbackState] 로 연출한다.
 * TalkBack 사용자는 접근성 클릭으로 두드린다(약점이 보이면 약점을, 아니면 가운데를 누른 것으로 친다).
 *
 * 운석 보너스(명세 12-4) 그림: [weakSpot] = 반짝이는 약점(WEAK_SPOT), [finisher] = 마무리 구간이라 운석이 금빛으로 반짝(FINISHER).
 * [onTap] 의 fx·fy 는 누른 곳을 운석 칸 한 변에 대한 비율(0..1)로 준다(약점 판정용).
 */
@Composable
fun MeteorView(
    crackStage: CrackStage,
    feedbackState: MeteorFeedbackState,
    contentDescription: String,
    enabled: Boolean,
    onTap: (x: Float, y: Float, fx: Float, fy: Float) -> Unit,
    modifier: Modifier = Modifier,
    weakSpot: MeteorWeakSpot? = null,
    finisher: Boolean = false,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentStage by rememberUpdatedState(crackStage)
    val currentWeakSpot by rememberUpdatedState(weakSpot)
    val currentFinisher by rememberUpdatedState(finisher)
    // 약점·마무리 반짝임(0 → 1 → 0). 그리기 단계에서만 읽는다.
    val twinkle = rememberInfiniteTransition(label = "meteorTwinkle").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(TWINKLE_MILLIS), RepeatMode.Reverse),
        label = "twinkle",
    )
    fun tapAt(x: Float, y: Float) {
        val size = feedbackState.size
        val fx = if (size.width > 0) x / size.width else HALF
        val fy = if (size.height > 0) y / size.height else HALF
        currentOnTap(x, y, fx, fy)
    }
    Box(
        modifier = modifier
            .testTag(METEOR_TAG)
            .onSizeChanged { feedbackState.size = it }
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                if (enabled) {
                    onClick {
                        val size = feedbackState.size
                        val spot = currentWeakSpot?.center
                        tapAt(size.width * (spot?.x ?: HALF), size.height * (spot?.y ?: HALF))
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.changedToDown()) {
                                change.consume()
                                tapAt(change.position.x, change.position.y)
                            }
                        }
                    }
                }
            }
            .drawWithCache {
                val mid = Offset(size.width / 2, size.height / 2)
                val radius = min(size.width, size.height) * METEOR_RADIUS
                val outline = meteorOutline(mid, radius)
                val body = Brush.radialGradient(
                    colors = listOf(Palette.RockLight, Palette.Rock, Palette.RockDark),
                    center = mid + Offset(-radius * LIGHT_OFFSET, -radius * LIGHT_OFFSET),
                    radius = radius * BODY_GRADIENT_RADIUS,
                )
                val glow = Brush.radialGradient(
                    colors = listOf(Palette.Glow, Color.Transparent),
                    center = mid,
                    radius = radius * GLOW_RADIUS,
                )
                val crackPath = Path()
                onDrawBehind {
                    val explosion = feedbackState.explosion.value
                    if (explosion <= 0f) {
                        drawCircle(brush = glow, radius = radius * GLOW_RADIUS)
                        rotate(feedbackState.rotation.value, pivot = center) {
                            scale(feedbackState.scale.value, pivot = center) {
                                drawPath(outline, brush = body)
                                drawPath(outline, color = Palette.RockOutline, style = Stroke(width = radius * OUTLINE_WIDTH))
                                drawCraters(center, radius)
                                drawCracks(currentStage, center, radius, crackPath)
                                if (currentFinisher) drawFinisherGlow(outline, center, radius, twinkle.value)
                            }
                        }
                        // 약점은 흔들림과 상관없이 제자리에 그린다(누를 곳이 움직이지 않게).
                        currentWeakSpot?.let { drawWeakSpot(it, twinkle.value) }
                    } else {
                        drawExplosion(feedbackState.chunks, center, radius, explosion)
                    }
                    drawDebris(feedbackState.bursts, radius)
                }
            },
    )
}

/** 탭 연출 상태: 눌림(크기), 흔들림(회전), 튀는 돌 부스러기, 부서짐. */
@Stable
class MeteorFeedbackState internal constructor(private val scope: CoroutineScope) {
    internal val scale = Animatable(1f)
    internal val rotation = Animatable(0f)
    internal val explosion = Animatable(0f)
    internal val bursts = mutableStateListOf<DebrisBurst>()
    internal val chunks: List<Chunk> = List(CHUNK_COUNT) { i -> Chunk.create(i) }

    /** 운석 영역 크기(px). TalkBack 탭의 위치(가운데)를 정할 때 쓴다. */
    internal var size by mutableStateOf(IntSize.Zero)

    /** 맞았다. [golden] 이면 약점을 눌러 금빛 반짝이가 튄다(WEAK_SPOT). */
    fun onHit(x: Float, y: Float, strong: Boolean, golden: Boolean = false) {
        scope.launch {
            scale.snapTo(if (strong) STRONG_PRESSED_SCALE else PRESSED_SCALE)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        scope.launch { shake(if (strong) STRONG_SHAKE_DEGREES else SHAKE_DEGREES, if (strong) STRONG_SHAKE_SWINGS else 1) }
        val burst = DebrisBurst(Offset(x, y), strong, golden)
        bursts += burst
        if (bursts.size > MAX_BURSTS) bursts.removeAt(0)
        scope.launch {
            burst.progress.animateTo(1f, tween(DEBRIS_MILLIS, easing = LinearOutSlowInEasing))
            bursts.remove(burst)
        }
    }

    /** 부서졌다: 조각이 사방으로 튀고 빛이 번쩍한다. */
    fun onBroken() {
        scope.launch { explosion.animateTo(1f, tween(EXPLOSION_MILLIS, easing = FastOutSlowInEasing)) }
    }

    /** 시간 끝: 운석이 "도리도리" 크게 흔들린다(부서지지 않음). */
    fun onTimeUp() {
        scope.launch { shake(TIME_UP_SHAKE_DEGREES, TIME_UP_SHAKE_SWINGS) }
    }

    private suspend fun shake(amplitude: Float, swings: Int) {
        repeat(swings) { i ->
            val a = amplitude * (swings - i) / swings // 점점 잦아든다
            rotation.animateTo(a, tween(SHAKE_STEP_MILLIS))
            rotation.animateTo(-a, tween(SHAKE_STEP_MILLIS * 2))
        }
        rotation.animateTo(0f, tween(SHAKE_STEP_MILLIS))
    }

    private companion object {
        const val PRESSED_SCALE = 0.94f
        const val STRONG_PRESSED_SCALE = 0.86f
        const val SHAKE_DEGREES = 2.5f
        const val STRONG_SHAKE_DEGREES = 10f
        const val STRONG_SHAKE_SWINGS = 3
        const val TIME_UP_SHAKE_DEGREES = 8f
        const val TIME_UP_SHAKE_SWINGS = 4
        const val SHAKE_STEP_MILLIS = 40
        const val DEBRIS_MILLIS = 500
        const val EXPLOSION_MILLIS = 850
        const val MAX_BURSTS = 12
        const val CHUNK_COUNT = 10
    }
}

/** 다시하기([key] 가 바뀜)를 하면 새 상태를 만든다 → 부서진 운석이 새 판에서 다시 둥글게 나타난다. */
@Composable
fun rememberMeteorFeedbackState(key: Any?): MeteorFeedbackState {
    val scope = rememberCoroutineScope()
    return remember(scope, key) { MeteorFeedbackState(scope) }
}

/** 탭 한 번에 튀는 돌 부스러기. 방향·속도는 만들 때 정해 두고 [progress] 로 날아간다. */
internal class DebrisBurst(val origin: Offset, strong: Boolean, val golden: Boolean = false) {
    val progress = Animatable(0f)
    val particles: List<Debris> = List(if (strong) STRONG_COUNT else COUNT) { i ->
        val count = if (strong) STRONG_COUNT else COUNT
        val angle = 2 * PI * i / count + Random.nextDouble(-JITTER, JITTER)
        Debris(
            dx = cos(angle).toFloat(),
            dy = sin(angle).toFloat(),
            speed = (if (strong) STRONG_SPEED else SPEED) * Random.nextDouble(0.7, 1.3).toFloat(),
            radius = Random.nextDouble(0.035, 0.065).toFloat(),
            tone = i % DEBRIS_TONES,
        )
    }

    private companion object {
        const val COUNT = 6
        const val STRONG_COUNT = 12
        const val SPEED = 0.55f
        const val STRONG_SPEED = 0.9f
        const val JITTER = 0.4
    }
}

/** 크기·속도는 운석 반지름 대비 비율. */
internal data class Debris(val dx: Float, val dy: Float, val speed: Float, val radius: Float, val tone: Int)

/** 부서질 때 날아가는 큰 조각. 각도·속도·크기는 조각 번호로 정해 둔다(늘 같은 모양으로 부서짐). */
internal data class Chunk(val angle: Float, val speed: Float, val size: Float, val spin: Float, val tone: Int) {
    companion object {
        private val SPEEDS = floatArrayOf(1.6f, 1.25f, 1.8f, 1.4f, 1.1f, 1.7f, 1.3f, 1.55f, 1.2f, 1.75f)
        private val SIZES = floatArrayOf(0.3f, 0.22f, 0.26f, 0.18f, 0.28f, 0.2f, 0.24f, 0.17f, 0.27f, 0.21f)

        fun create(index: Int): Chunk = Chunk(
            angle = (2 * PI * index / SPEEDS.size + CHUNK_ANGLE_OFFSET).toFloat(),
            speed = SPEEDS[index % SPEEDS.size],
            size = SIZES[index % SIZES.size],
            spin = if (index % 2 == 0) CHUNK_SPIN else -CHUNK_SPIN,
            tone = index % DEBRIS_TONES,
        )
    }
}

// ─── 그리기 ───

/** 운석 둘레 꼭짓점 반지름 흔들림(돌처럼 울퉁불퉁). 늘 같은 모양이다. */
private val OutlineJitter = floatArrayOf(
    0.04f, -0.03f, 0.06f, 0f, -0.05f, 0.03f, 0.05f, -0.02f,
    0.02f, -0.06f, 0.04f, 0.01f, -0.03f, 0.05f, -0.01f, 0.02f,
)

/** 꼭짓점 사이를 이웃 꼭짓점 가운데로 부드럽게 이어서 둥근 돌 모양을 만든다. */
private fun meteorOutline(center: Offset, radius: Float): Path {
    val n = OutlineJitter.size
    val points = List(n) { i ->
        val angle = 2 * PI * i / n
        val r = radius * (1f + OutlineJitter[i])
        Offset(center.x + r * cos(angle).toFloat(), center.y + r * sin(angle).toFloat())
    }
    fun mid(a: Offset, b: Offset) = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
    return Path().apply {
        val start = mid(points[n - 1], points[0])
        moveTo(start.x, start.y)
        for (i in 0 until n) {
            val next = mid(points[i], points[(i + 1) % n])
            quadraticTo(points[i].x, points[i].y, next.x, next.y)
        }
        close()
    }
}

/** 구덩이 (가운데 기준 x, y, 반지름 — 운석 반지름 대비). */
private val Craters = listOf(
    floatArrayOf(-0.38f, -0.18f, 0.17f),
    floatArrayOf(0.32f, 0.3f, 0.21f),
    floatArrayOf(0.08f, -0.5f, 0.1f),
    floatArrayOf(-0.18f, 0.5f, 0.12f),
    floatArrayOf(0.52f, -0.12f, 0.09f),
)

private fun DrawScope.drawCraters(center: Offset, radius: Float) {
    Craters.forEach { (x, y, r) ->
        val c = Offset(center.x + x * radius, center.y + y * radius)
        drawCircle(color = Palette.CraterRim, radius = r * radius, center = c)
        drawCircle(
            color = Palette.Crater,
            radius = r * radius * CRATER_INNER,
            center = c + Offset(r * radius * CRATER_SHIFT, r * radius * CRATER_SHIFT),
        )
    }
}

/** 균열 1단계: 오른쪽 위에서 가운데로 들어오는 금 + 곁가지. */
private val Crack1 = listOf(
    floatArrayOf(0.66f, -0.6f, 0.4f, -0.36f, 0.44f, -0.12f, 0.18f, 0.04f),
    floatArrayOf(0.4f, -0.36f, 0.12f, -0.44f),
)

/** 균열 2단계: 왼쪽·아래로 금이 이어져 운석을 가로지른다. */
private val Crack2 = Crack1 + listOf(
    floatArrayOf(-0.9f, 0.06f, -0.52f, 0.02f, -0.38f, 0.28f, -0.08f, 0.22f, 0.18f, 0.04f),
    floatArrayOf(0.18f, 0.04f, 0.24f, 0.4f, 0.5f, 0.52f, 0.62f, 0.76f),
    floatArrayOf(-0.38f, 0.28f, -0.46f, 0.62f),
    floatArrayOf(-0.52f, 0.02f, -0.6f, -0.34f),
)

private fun DrawScope.drawCracks(stage: CrackStage, center: Offset, radius: Float, path: Path) {
    val lines = when (stage) {
        CrackStage.NONE -> return
        CrackStage.CRACK_1 -> Crack1
        CrackStage.CRACK_2 -> Crack2
    }
    path.reset()
    lines.forEach { line ->
        path.moveTo(center.x + line[0] * radius, center.y + line[1] * radius)
        var i = 2
        while (i < line.size) {
            path.lineTo(center.x + line[i] * radius, center.y + line[i + 1] * radius)
            i += 2
        }
    }
    drawPath(
        path,
        color = Palette.CrackDark,
        style = Stroke(width = radius * CRACK_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    if (stage == CrackStage.CRACK_2) {
        // 거의 다 부쉈다: 금 사이로 뜨거운 용암빛이 새어 나온다.
        drawPath(
            path,
            color = Palette.Magma,
            style = Stroke(width = radius * MAGMA_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * WEAK_SPOT 약점: 금빛 원 + 하얀 가운데 + 네 갈래 반짝이. [t] 로 숨 쉬듯 커졌다 작아진다.
 * 위치·크기는 계산기가 정한 비율 그대로(누르는 곳과 그림이 같다).
 */
private fun DrawScope.drawWeakSpot(spot: MeteorWeakSpot, t: Float) {
    val c = Offset(spot.center.x * size.width, spot.center.y * size.height)
    val r = spot.radius * size.width
    drawCircle(color = Palette.WeakGlow.copy(alpha = WEAK_GLOW_MIN_ALPHA + WEAK_GLOW_ALPHA * t), radius = r * (1f + WEAK_GLOW_GROW * t), center = c)
    drawCircle(color = Palette.WeakSpot, radius = r * WEAK_BODY, center = c)
    drawCircle(color = Palette.WeakRim, radius = r * WEAK_BODY, center = c, style = Stroke(width = r * WEAK_RIM_WIDTH))
    drawCircle(color = Color.White, radius = r * WEAK_CORE * (1f + WEAK_CORE_GROW * t), center = c)
    // 네 갈래 반짝이(＋ 모양)
    val arm = r * (WEAK_ARM_MIN + WEAK_ARM_GROW * t)
    val stroke = r * WEAK_ARM_WIDTH
    drawLine(Color.White, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), strokeWidth = stroke, cap = StrokeCap.Round)
}

/** FINISHER 마무리 구간: 운석 둘레가 금빛으로 반짝이고 둘레에 별이 깜빡인다. */
private fun DrawScope.drawFinisherGlow(outline: Path, center: Offset, radius: Float, t: Float) {
    drawPath(
        outline,
        color = Palette.FinisherGlow.copy(alpha = FINISHER_MIN_ALPHA + (1f - FINISHER_MIN_ALPHA) * t),
        style = Stroke(width = radius * FINISHER_WIDTH, join = StrokeJoin.Round),
    )
    repeat(FINISHER_SPARKLES) { i ->
        val angle = (2 * PI * i / FINISHER_SPARKLES + FINISHER_SPARKLE_OFFSET).toFloat()
        val on = if (i % 2 == 0) t else 1f - t // 번갈아 깜빡
        drawCircle(
            color = Palette.Sparkle.copy(alpha = on),
            radius = radius * FINISHER_SPARKLE_RADIUS,
            center = Offset(center.x + cos(angle) * radius * FINISHER_SPARKLE_DISTANCE, center.y + sin(angle) * radius * FINISHER_SPARKLE_DISTANCE),
        )
    }
}

private fun DrawScope.drawDebris(bursts: List<DebrisBurst>, radius: Float) {
    bursts.forEach { burst ->
        val colors = if (burst.golden) Palette.GoldenTones else Palette.DebrisTones
        val p = burst.progress.value
        val alpha = 1f - p
        burst.particles.forEach { d ->
            val distance = d.speed * radius * p
            val gravity = DEBRIS_GRAVITY * radius * p * p
            drawCircle(
                color = colors[d.tone].copy(alpha = alpha),
                radius = d.radius * radius * (1f - p * 0.5f),
                center = Offset(burst.origin.x + d.dx * distance, burst.origin.y + d.dy * distance + gravity),
            )
        }
    }
}

/** 부서짐: 번쩍이는 빛 + 사방으로 날아가며 도는 조각 + 반짝이. [p] = 0 → 1. */
private fun DrawScope.drawExplosion(chunks: List<Chunk>, center: Offset, radius: Float, p: Float) {
    val fade = 1f - p
    drawCircle(
        color = Palette.Flash.copy(alpha = FLASH_ALPHA * fade),
        radius = radius * (FLASH_START + FLASH_GROW * p),
        center = center,
    )
    chunks.forEach { chunk ->
        val distance = chunk.speed * radius * p
        val c = Offset(
            center.x + cos(chunk.angle) * distance,
            center.y + sin(chunk.angle) * distance + CHUNK_GRAVITY * radius * p * p,
        )
        val size = chunk.size * radius
        rotate(chunk.spin * p, pivot = c) {
            drawRoundRect(
                color = Palette.DebrisTones[chunk.tone].copy(alpha = fade),
                topLeft = Offset(c.x - size / 2, c.y - size / 2),
                size = Size(size, size * CHUNK_ASPECT),
                cornerRadius = CornerRadius(size * CHUNK_CORNER),
            )
        }
    }
    // 반짝이: 조각 사이에서 별이 퍼진다.
    repeat(SPARKLE_COUNT) { i ->
        val angle = (2 * PI * i / SPARKLE_COUNT).toFloat()
        val distance = radius * SPARKLE_DISTANCE * p
        drawCircle(
            color = Palette.Sparkle.copy(alpha = fade),
            radius = radius * SPARKLE_RADIUS * (1f - p * 0.5f),
            center = Offset(center.x + cos(angle) * distance, center.y + sin(angle) * distance),
        )
    }
}

/**
 * 밤하늘 배경: 위는 짙은 남색, 아래는 보랏빛. 별은 늘 같은 자리(시드 고정).
 * 결정: 운석 부수기는 우주에서 날아오는 운석을 막는 이야기라 밤하늘로 한다. 글자·버튼은 밝은 바탕 칸에 올려 잘 보이게 한다.
 */
@Composable
fun MeteorSky(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val sky = Brush.verticalGradient(listOf(Palette.SkyTop, Palette.SkyMiddle, Palette.SkyBottom))
            val random = Random(STAR_SEED)
            val stars = List(STAR_COUNT) {
                Triple(random.nextFloat() * size.width, random.nextFloat() * size.height, random.nextFloat())
            }
            val baseRadius = min(size.width, size.height) * STAR_RADIUS
            onDrawBehind {
                drawRect(brush = sky)
                stars.forEach { (x, y, t) ->
                    drawCircle(
                        color = Color.White.copy(alpha = STAR_MIN_ALPHA + (1f - STAR_MIN_ALPHA) * t),
                        radius = baseRadius * (STAR_MIN_SIZE + t),
                        center = Offset(x, y),
                    )
                }
            }
        },
    )
}

private object Palette {
    val SkyTop = Color(0xFF141A3E)
    val SkyMiddle = Color(0xFF2E2560)
    val SkyBottom = Color(0xFF5A2E6E)
    val Glow = Color(0x88FF9800)
    val RockLight = Color(0xFFB08A78)
    val Rock = Color(0xFF7B5446)
    val RockDark = Color(0xFF4E342E)
    val RockOutline = Color(0xFF3E2723)
    val CraterRim = Color(0xFF8D6E63)
    val Crater = Color(0xFF5D4037)
    val CrackDark = Color(0xFF26160F)
    val Magma = Color(0xFFFFB74D)
    val Flash = Color(0xFFFFF3C4)
    val Sparkle = Color(0xFFFFE082)
    val DebrisTones = listOf(Color(0xFF8D6E63), Color(0xFF5D4037), Color(0xFFFFB74D))
    val GoldenTones = listOf(Color(0xFFFFE066), Color(0xFFFFFFFF), Color(0xFFFFB300))
    val WeakGlow = Color(0xFFFFF59D)
    val WeakSpot = Color(0xFFFFD54F)
    val WeakRim = Color(0xFFFF8F00)
    val FinisherGlow = Color(0xFFFFE066)
}

/** 운석 반지름 = 운석 영역 짧은 변 × 이 비율(나머지는 불빛·흔들림 여백). */
private const val METEOR_RADIUS = 0.38f
private const val LIGHT_OFFSET = 0.35f
private const val BODY_GRADIENT_RADIUS = 1.5f
private const val GLOW_RADIUS = 1.3f
private const val OUTLINE_WIDTH = 0.025f
private const val CRATER_INNER = 0.78f
private const val CRATER_SHIFT = 0.12f
private const val CRACK_WIDTH = 0.06f
private const val MAGMA_WIDTH = 0.022f
private const val DEBRIS_GRAVITY = 0.5f
private const val DEBRIS_TONES = 3
private const val CHUNK_ANGLE_OFFSET = 0.3
private const val CHUNK_SPIN = 220f
private const val CHUNK_GRAVITY = 0.4f
private const val CHUNK_ASPECT = 0.8f
private const val CHUNK_CORNER = 0.3f
private const val FLASH_ALPHA = 0.85f
private const val FLASH_START = 0.6f
private const val FLASH_GROW = 1.2f
private const val SPARKLE_COUNT = 8
private const val SPARKLE_DISTANCE = 1.3f
private const val SPARKLE_RADIUS = 0.05f
private const val STAR_SEED = 42
private const val STAR_COUNT = 48
private const val STAR_RADIUS = 0.004f
private const val STAR_MIN_SIZE = 0.6f
private const val STAR_MIN_ALPHA = 0.35f
private const val HALF = 0.5f
private const val TWINKLE_MILLIS = 350
private const val WEAK_GLOW_MIN_ALPHA = 0.35f
private const val WEAK_GLOW_ALPHA = 0.4f
private const val WEAK_GLOW_GROW = 0.25f
private const val WEAK_BODY = 0.8f
private const val WEAK_RIM_WIDTH = 0.12f
private const val WEAK_CORE = 0.32f
private const val WEAK_CORE_GROW = 0.25f
private const val WEAK_ARM_MIN = 0.55f
private const val WEAK_ARM_GROW = 0.3f
private const val WEAK_ARM_WIDTH = 0.12f
private const val FINISHER_MIN_ALPHA = 0.35f
private const val FINISHER_WIDTH = 0.07f
private const val FINISHER_SPARKLES = 6
private const val FINISHER_SPARKLE_OFFSET = 0.5
private const val FINISHER_SPARKLE_RADIUS = 0.045f
private const val FINISHER_SPARKLE_DISTANCE = 1.18f
