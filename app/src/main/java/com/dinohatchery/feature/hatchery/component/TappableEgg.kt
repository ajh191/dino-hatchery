package com.dinohatchery.feature.hatchery.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.component.EggPalette
import com.dinohatchery.core.designsystem.component.EggPalettes
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 테스트에서 알을 찾을 때 쓰는 태그. */
const val TAPPABLE_EGG_TAG = "tappable_egg"

/**
 * 두드릴 수 있는 큰 알 (1.1.1, FN-MAIN-001).
 *
 * - 결정: 손가락이 닿는 순간(down)을 탭으로 센다(떼기를 기다리지 않아 연타 반응이 빠르다).
 *   멀티터치는 새로 닿은 손가락마다 한 번씩 [onTap] 을 부른다. 받아들일지는 ViewModel(속도 제한)이 정한다.
 * - 눌림·흔들림·파티클은 받아들여진 탭에만 [feedbackState] 를 통해 재생한다.
 * - TalkBack 사용자는 접근성 클릭 동작으로 두드릴 수 있다.
 * - [autoHammerActive] 면 알 오른쪽 위에 자동 망치를 그리고, 자동 망치가 칠 때마다 휘두른다(FN-MAIN-004).
 */
@Composable
fun TappableEgg(
    grade: EggGrade,
    colorVariant: Int,
    crackStage: CrackStage,
    feedbackState: EggTapFeedbackState,
    contentDescription: String,
    onTap: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    autoHammerActive: Boolean = false,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val palette = EggPalettes.of(grade, colorVariant)

    Box(
        modifier = modifier
            .testTag(TAPPABLE_EGG_TAG)
            .onSizeChanged { feedbackState.size = it }
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                if (enabled) {
                    onClick {
                        currentOnTap(feedbackState.size.width / 2f, feedbackState.size.height / 2f)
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
                                currentOnTap(change.position.x, change.position.y)
                            }
                        }
                    }
                }
            }
            .drawWithContent {
                drawContent()
                drawParticles(feedbackState.bursts, palette)
            },
    ) {
        EggImage(
            grade = grade,
            colorVariant = colorVariant,
            crackStage = crackStage,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = feedbackState.scale.value
                    scaleY = feedbackState.scale.value
                    rotationZ = feedbackState.rotation.value
                    // 알 아랫부분을 축으로 흔들려야 자연스럽다.
                    transformOrigin = EggPivot
                },
        )
        if (autoHammerActive) {
            // 장식용 그림이라 읽지 않는다(남은 초는 아이템 버튼이 읽어 준다).
            Image(
                painter = painterResource(R.drawable.ic_item_auto_hammer),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth(HAMMER_WIDTH_FRACTION)
                    .aspectRatio(1f)
                    .clearAndSetSemantics {}
                    // 바깥 층: 손잡이 끝(오른쪽 아래)을 축으로 알 쪽(왼쪽 아래)으로 휘두른다.
                    .graphicsLayer {
                        rotationZ = feedbackState.hammerSwing.value
                        transformOrigin = HammerPivot
                    }
                    // 안쪽 층: 그림의 망치 머리가 알 쪽(왼쪽 위)을 보도록 가운데를 축으로 좌우로 뒤집는다.
                    .graphicsLayer { scaleX = -1f },
            )
        }
    }
}

/** 탭 연출 상태: 눌림(크기), 흔들림(회전), 파티클. */
@Stable
class EggTapFeedbackState internal constructor(private val scope: CoroutineScope) {
    internal val scale = Animatable(1f)
    internal val rotation = Animatable(0f)
    internal val bursts = mutableStateListOf<ParticleBurst>()
    internal val hammerSwing = Animatable(HAMMER_REST_DEGREES)

    /** 알 영역 크기(px). 자동 망치·아이템 연출의 위치를 정할 때 쓴다. */
    internal var size by mutableStateOf(IntSize.Zero)

    fun onTapAccepted(x: Float, y: Float, strong: Boolean) {
        scope.launch {
            scale.snapTo(if (strong) STRONG_PRESSED_SCALE else PRESSED_SCALE)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        scope.launch { shake(strong) }
        addBurst(Offset(x, y), strong)
    }

    /** 자동 망치가 한 번 쳤다(FN-MAIN-004): 망치를 휘두르고, 맞은 자리에서 작은 조각이 튄다. */
    fun onAutoHammerHit(strong: Boolean) {
        scope.launch {
            hammerSwing.animateTo(HAMMER_HIT_DEGREES, tween(HAMMER_DOWN_MILLIS))
            hammerSwing.animateTo(HAMMER_REST_DEGREES, tween(HAMMER_UP_MILLIS))
        }
        scope.launch {
            scale.snapTo(if (strong) STRONG_PRESSED_SCALE else AUTO_PRESSED_SCALE)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        if (strong) scope.launch { shake(strong = true) }
        addBurst(Offset(size.width * HAMMER_HIT_X, size.height * HAMMER_HIT_Y), strong)
    }

    /** 부화 물약·부화 망치를 썼다: 알 가운데서 크게 터지고 세게 흔들린다. */
    fun onBoostApplied() {
        onTapAccepted(size.width / 2f, size.height / 2f, strong = true)
    }

    private fun addBurst(origin: Offset, strong: Boolean) {
        val burst = ParticleBurst(origin = origin, strong = strong)
        bursts += burst
        if (bursts.size > MAX_BURSTS) bursts.removeAt(0)
        scope.launch {
            burst.progress.animateTo(1f, tween(PARTICLE_MILLIS, easing = LinearOutSlowInEasing))
            bursts.remove(burst)
        }
    }

    private suspend fun shake(strong: Boolean) {
        val amplitude = if (strong) STRONG_SHAKE_DEGREES else SHAKE_DEGREES
        val swings = if (strong) STRONG_SHAKE_SWINGS else 1
        repeat(swings) { i ->
            val a = amplitude * (swings - i) / swings // 점점 잦아든다
            rotation.animateTo(a, tween(SHAKE_STEP_MILLIS))
            rotation.animateTo(-a, tween(SHAKE_STEP_MILLIS * 2))
        }
        rotation.animateTo(0f, tween(SHAKE_STEP_MILLIS))
    }

    private companion object {
        const val PRESSED_SCALE = 0.93f
        const val AUTO_PRESSED_SCALE = 0.97f
        const val STRONG_PRESSED_SCALE = 0.88f
        const val SHAKE_DEGREES = 3f
        const val STRONG_SHAKE_DEGREES = 12f
        const val STRONG_SHAKE_SWINGS = 3
        const val SHAKE_STEP_MILLIS = 40
        const val PARTICLE_MILLIS = 550
        const val MAX_BURSTS = 12
        const val HAMMER_DOWN_MILLIS = 60
        const val HAMMER_UP_MILLIS = 110

        /** 자동 망치가 알을 맞히는 자리(알 영역 대비 비율). */
        const val HAMMER_HIT_X = 0.68f
        const val HAMMER_HIT_Y = 0.24f
    }
}

@Composable
fun rememberEggTapFeedbackState(): EggTapFeedbackState {
    val scope = rememberCoroutineScope()
    return remember(scope) { EggTapFeedbackState(scope) }
}

/** 탭 한 번에 튀는 알 껍데기 조각들. 방향·속도는 만들 때 정해 두고 [progress] 로 날아간다. */
internal class ParticleBurst(val origin: Offset, strong: Boolean) {
    val progress = Animatable(0f)
    val particles: List<Particle> = List(if (strong) STRONG_COUNT else COUNT) { i ->
        val count = if (strong) STRONG_COUNT else COUNT
        val angle = 2 * PI * i / count + Random.nextDouble(-JITTER, JITTER)
        Particle(
            dx = cos(angle).toFloat(),
            dy = sin(angle).toFloat(),
            speed = (if (strong) STRONG_SPEED else SPEED) * Random.nextDouble(0.7, 1.3).toFloat(),
            radius = Random.nextDouble(0.016, 0.03).toFloat(),
            tone = i % TONES,
        )
    }

    private companion object {
        const val COUNT = 7
        const val STRONG_COUNT = 14
        const val SPEED = 0.28f
        const val STRONG_SPEED = 0.45f
        const val JITTER = 0.35
        const val TONES = 3
    }
}

/** 크기·속도는 알 너비 대비 비율. */
internal data class Particle(val dx: Float, val dy: Float, val speed: Float, val radius: Float, val tone: Int)

private fun DrawScope.drawParticles(bursts: List<ParticleBurst>, palette: EggPalette) {
    val w = size.width
    val colors = listOf(palette.light, palette.accent, Color.White)
    bursts.forEach { burst ->
        val p = burst.progress.value
        val alpha = 1f - p
        burst.particles.forEach { particle ->
            val distance = particle.speed * w * p
            val gravity = PARTICLE_GRAVITY * w * p * p
            drawCircle(
                color = colors[particle.tone].copy(alpha = alpha),
                radius = particle.radius * w * (1f - p * 0.5f),
                center = Offset(
                    burst.origin.x + particle.dx * distance,
                    burst.origin.y + particle.dy * distance + gravity,
                ),
            )
        }
    }
}

private const val PARTICLE_GRAVITY = 0.25f
private val EggPivot = TransformOrigin(0.5f, 0.9f)

/** 자동 망치 그림: 알 영역 폭의 이 비율. 쉬는 각도 → 치는 각도(음수 = 알 쪽). */
private const val HAMMER_WIDTH_FRACTION = 0.36f
private const val HAMMER_REST_DEGREES = 18f
private const val HAMMER_HIT_DEGREES = -32f
/** 뒤집은 그림에서 손잡이 끝 자리(ic_item_auto_hammer 의 (4.5, 19.5) / 24 를 좌우로 뒤집은 곳). */
private val HammerPivot = TransformOrigin(0.81f, 0.81f)
