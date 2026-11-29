package com.dinohatchery.feature.dex.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.KoreanRibbon
import com.dinohatchery.core.designsystem.component.PixelFrameDefaults
import com.dinohatchery.core.designsystem.component.PixelFrameStyle
import com.dinohatchery.core.designsystem.component.pixelFrame
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.feature.dex.DinoReaction
import com.dinohatchery.feature.dex.DinoReactionKind
import com.dinohatchery.domain.model.EggGrade
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 테스트에서 상세 화면의 공룡 그림을 찾을 때 쓰는 태그. */
const val DEX_DETAIL_IMAGE_TAG = "dex_detail_image"

/**
 * 상세 화면의 공룡 그림 무대: 도트 테두리 카드(등급 테두리) 위에서 공룡이 숨 쉬고(IDLE_A ↔ IDLE_B) 뛴다.
 * 결정: 무대 위쪽에 뛸 자리를 비워 둔다 → 스크롤 화면 맨 위에서 뛰어도 잘리지 않는다.
 *
 * 2.2.1 2D 모션: [onTap] 이 있으면 누를 때 JUMP 프레임으로 0.3초 동안 한 번 폴짝 뛰고 [onTap] 으로 울음소리를 낸다.
 * 결정(D-216): 도트가 들쭉날쭉해지지 않게 찌그러뜨리기(크기 바꾸기) 대신 프레임과 정수 픽셀 이동만 쓴다.
 * 뛰는 0.3초 동안 다시 누르면 무시한다 → 연타해도 울음소리가 겹쳐 시끄러워지지 않는다.
 * [onTap] 이 null 이면(미획득) 누를 수 없는 실루엣 그림이다.
 *
 * 16절 호감도:
 * - [reaction] 이 바뀔 때마다 짧은 반응을 한 번 보여 준다. 쓰다듬기 = 숨 들이쉰 자세로 살랑살랑 + 하트가 위로 떠오름,
 *   간식 먹기 = 통통 두 번 뛰기 + 하트, 안 먹음 = 고개를 좌우로 젓기. "♥ +3" 글자도 함께 떠오른다.
 *   결정(D-294): 스프라이트에 눈 감은 프레임이 없어서(명세 11-2 의 6프레임) 쓰다듬기는 IDLE_B(숨 들이쉼) + 살랑임으로 대신한다.
 *   움직임은 정수 픽셀만 쓴다(D-216).
 * - [onRub] 이 있으면 손가락으로 공룡을 문지를 때(한 번 끄는 동안 [RubDistance] 이상) 한 번 부른다 → 쓰다듬기(16-2).
 *
 * @param name 공룡 이름(그림 설명). null 이면 실루엣("아직 만나지 못한 공룡").
 */
@Composable
fun DinosaurStage(
    speciesId: String,
    name: String?,
    frame: PixelFrameStyle,
    background: Color,
    modifier: Modifier = Modifier,
    isKorean: Boolean = false,
    onTap: (() -> Unit)? = null,
    reaction: DinoReaction? = null,
    onRub: (() -> Unit)? = null,
) {
    val progress = remember { Animatable(1f) }
    val reactionProgress = remember { Animatable(1f) }
    var reacting by remember { mutableStateOf<DinoReaction?>(null) }
    LaunchedEffect(reaction?.id) {
        val r = reaction ?: return@LaunchedEffect
        reacting = r
        reactionProgress.snapTo(0f)
        reactionProgress.animateTo(1f, tween(REACTION_MILLIS, easing = LinearEasing))
        reacting = null
    }
    val currentOnRub by rememberUpdatedState(onRub)
    val rubPx = with(LocalDensity.current) { RubDistance.toPx() }
    val rubModifier = if (onRub != null) {
        Modifier.pointerInput(Unit) {
            var travelled = 0f
            var fired = false
            detectDragGestures(
                onDragStart = {
                    travelled = 0f
                    fired = false
                },
                onDrag = { change, amount ->
                    change.consume()
                    travelled += amount.getDistance()
                    if (!fired && travelled >= rubPx) {
                        fired = true
                        currentOnRub?.invoke()
                    }
                },
            )
        }
    } else {
        Modifier
    }
    val shakePx = with(LocalDensity.current) { ShakeDistance.toPx() }
    val scope = rememberCoroutineScope()
    var jumping by remember { mutableStateOf(false) }
    val jumpPx = with(LocalDensity.current) { HopHeight.toPx() }
    val silhouette = name == null

    val clickModifier = if (onTap != null) {
        // 누름 물결은 그리지 않는다: 공룡이 뛰는 것이 눌렀다는 표시이고, 물결의 흐린 무늬는 도트와 어울리지 않는다.
        Modifier.clickable(
            interactionSource = null,
            indication = null,
            onClickLabel = stringResource(R.string.action_roar),
            role = Role.Button,
        ) {
            if (jumping) return@clickable
            onTap()
            jumping = true
            scope.launch {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(JUMP_MILLIS, easing = LinearEasing))
                jumping = false
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .testTag(DEX_DETAIL_IMAGE_TAG)
            .pixelFrame(frame, background = background)
            .then(clickModifier)
            .then(rubModifier)
            .padding(bottom = PixelFrameDefaults.Thickness + DinoDimens.SpaceM),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val active = reacting
        DinoImage(
            speciesId = speciesId,
            pose = when {
                jumping -> DinoPose.JUMP
                active?.kind == DinoReactionKind.PET -> DinoPose.IDLE_B
                active?.kind == DinoReactionKind.EAT -> DinoPose.JUMP
                else -> DinoPose.IDLE_A
            },
            animate = !jumping && active == null && !silhouette,
            silhouette = silhouette,
            name = name,
            modifier = Modifier
                .fillMaxWidth(IMAGE_WIDTH_FRACTION)
                .aspectRatio(1f)
                .graphicsLayer {
                    // 정수 픽셀만 움직인다 → 도트 경계가 흐려지지 않는다.
                    val t = reactionProgress.value
                    val kind = reacting?.kind
                    val hop = when (kind) {
                        DinoReactionKind.EAT -> hopHeightFraction((t * EAT_HOPS) % 1f) * EAT_HOP_SCALE
                        else -> hopHeightFraction(progress.value)
                    }
                    translationY = -(jumpPx * hop).roundToInt().toFloat()
                    translationX = when (kind) {
                        DinoReactionKind.REFUSE -> (shakePx * sin(t * PI * 2 * SHAKES).toFloat() * (1f - t)).roundToInt().toFloat()
                        DinoReactionKind.PET -> (shakePx * WIGGLE_SCALE * sin(t * PI * 2 * WIGGLES).toFloat()).roundToInt().toFloat()
                        else -> 0f
                    }
                },
        )
        if (active != null && active.kind != DinoReactionKind.REFUSE) {
            FloatingHearts(progress = { reactionProgress.value }, gained = active.gained)
        }
        if (isKorean) {
            KoreanRibbon(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = PixelFrameDefaults.Thickness + DinoDimens.SpaceS),
            )
        }
    }
}

/**
 * 쓰다듬기·먹기 연출: 하트 3개가 공룡 위로 떠오르며 사라지고, 점수가 오르면 "♥ +3" 글자도 떠오른다.
 * 장식이라 TalkBack 은 읽지 않는다(오른 점수는 호감도 칸이 바뀌어 알려 준다).
 */
@Composable
private fun FloatingHearts(progress: () -> Float, gained: Int) {
    val risePx = with(LocalDensity.current) { HeartRise.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        HeartOffsets.forEachIndexed { index, x ->
            Icon(
                painter = painterResource(R.drawable.ic_heart),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .offset(x = x)
                    .size(FloatingHeartSize)
                    .graphicsLayer {
                        val t = (progress() - index * HEART_STAGGER).coerceIn(0f, 1f)
                        translationY = -(risePx * t).roundToInt().toFloat()
                        alpha = if (t <= 0f) 0f else 1f - t
                    },
            )
        }
        if (gained > 0) {
            Text(
                text = stringResource(R.string.affection_plus, formatAmount(gained.toLong())),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PlusTextColor,
                modifier = Modifier.offset { IntOffset(0, -(risePx * (PLUS_START + progress() * (1f - PLUS_START))).roundToInt()) },
            )
        }
    }
}

/** 진행도 t(0~1) 동안 한 번 폴짝: 0 = 바닥, 1 = 가장 높이(t = 0.5). */
internal fun hopHeightFraction(t: Float): Float {
    if (t <= 0f || t >= 1f) return 0f
    return HOP_CURVE * t * (1f - t)
}

/**
 * 무대 폭 대비 공룡 그림 폭. 무대가 정사각형일 때 위쪽 빈자리 = 무대 × (1 − 0.72) − 아래 여백
 * → 220dp 무대에서 약 40dp 로, 가장 높이 뛰는 높이(28dp)보다 넉넉하다.
 */
private const val IMAGE_WIDTH_FRACTION = 0.72f
private val HopHeight = 28.dp

/** 명세: 공룡 터치 시 JUMP 프레임 0.3초. */
private const val JUMP_MILLIS = 300

/** 호감도 반응 연출 길이(쓰다듬기·먹기·고개 젓기). */
private const val REACTION_MILLIS = 900

/** 먹기: 두 번 통통, 높이는 폴짝의 절반. 고개 젓기: 세 번, 쓰다듬기: 두 번 살랑. */
private const val EAT_HOPS = 2f
private const val EAT_HOP_SCALE = 0.5f
private const val SHAKES = 3f
private const val WIGGLES = 2f
private const val WIGGLE_SCALE = 0.35f
private const val HEART_STAGGER = 0.15f
private const val PLUS_START = 0.4f

/** 이만큼 문지르면 쓰다듬기 한 번(한 번 끄는 동안 한 번만). */
private val RubDistance = 120.dp
private val ShakeDistance = 8.dp
private val HeartRise = 72.dp
private val FloatingHeartSize = 28.dp
private val HeartOffsets = listOf((-36).dp, 0.dp, 36.dp)
private val PlusTextColor = Color(0xFFD94A6E)

/** 4t(1 − t): t = 0.5 에서 1. */
private const val HOP_CURVE = 4f
private val PreviewStageSize = 220.dp

@Preview(showBackground = true, widthDp = 520)
@Composable
private fun DinosaurStagePreview() {
    DinoTheme {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            DinosaurStage(
                speciesId = "koreanosaurus",
                name = "코리아노사우루스",
                frame = PixelFrameDefaults.grade(EggGrade.COMMON),
                background = DinoColors.gradeContainer(EggGrade.COMMON),
                isKorean = true,
                onTap = {},
                modifier = Modifier.size(PreviewStageSize),
            )
            DinosaurStage(
                speciesId = "tyrannosaurus",
                name = null,
                frame = PixelFrameDefaults.plain(MaterialTheme.colorScheme.outline),
                background = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(PreviewStageSize),
            )
        }
    }
}
