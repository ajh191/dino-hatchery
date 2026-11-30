package com.dinohatchery.feature.hatchery.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.component.GradeBadge
import com.dinohatchery.core.designsystem.component.KoreanRibbon
import com.dinohatchery.core.designsystem.component.PixelFrameDefaults
import com.dinohatchery.core.designsystem.component.pixelFrame
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.Reward
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 1.3.1 부화 결과 팝업: 알 깨짐 연출 → 공룡 카드 등장(실루엣 → 한 줄씩 색 공개 → 통통 튀기, [HatchResultCard]).
 * 신규면 [NEW!] + "도감에 새로 등록됐어요!" + 작은 [프로필로 쓰기](FN-SYS-006), 중복이면 보유 수와 환급 보상. [확인] [도감에서 보기].
 * 화면이 짧거나 글자가 크면 카드가 스크롤된다 → 버튼이 하나 늘어도 [확인] 이 잘리지 않는다(D-312).
 * 결정: 아이가 연출을 끝까지 보도록 깨짐 단계에서는 바깥 터치·뒤로 가기로 닫히지 않는다.
 */
@Composable
fun HatchResultDialog(
    result: HatchResult.Hatched,
    onConfirm: () -> Unit,
    onViewInDex: () -> Unit,
    isProfile: Boolean,
    onUseAsProfile: () -> Unit,
) {
    var revealed by remember(result) { mutableStateOf(false) }
    Dialog(
        onDismissRequest = { if (revealed) onConfirm() },
        properties = DialogProperties(dismissOnClickOutside = false),
    ) {
        AnimatedContent(
            targetState = revealed,
            transitionSpec = { fadeIn(tween(REVEAL_FADE_MILLIS)) togetherWith fadeOut(tween(REVEAL_FADE_MILLIS)) },
            label = "hatchReveal",
        ) { isRevealed ->
            if (isRevealed) {
                HatchResultCard(
                    result = result,
                    onConfirm = onConfirm,
                    onViewInDex = onViewInDex,
                    isProfile = isProfile,
                    onUseAsProfile = onUseAsProfile,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            } else {
                CrackingEgg(
                    grade = result.species.grade,
                    colorVariant = result.eggColorVariant,
                    onFinished = { revealed = true },
                )
            }
        }
    }
}

/** 알이 마구 흔들리다 커지며 사라진다. */
@Composable
private fun CrackingEgg(grade: EggGrade, colorVariant: Int, onFinished: () -> Unit) {
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        repeat(CRACK_SHAKES) {
            rotation.animateTo(CRACK_SHAKE_DEGREES, tween(CRACK_SHAKE_STEP_MILLIS))
            rotation.animateTo(-CRACK_SHAKE_DEGREES, tween(CRACK_SHAKE_STEP_MILLIS * 2))
        }
        rotation.animateTo(0f, tween(CRACK_SHAKE_STEP_MILLIS))
        scale.animateTo(POP_SCALE, tween(POP_MILLIS))
        alpha.animateTo(0f, tween(POP_MILLIS))
        onFinished()
    }
    val description = stringResource(R.string.cd_cracking_egg)
    EggImage(
        grade = grade,
        colorVariant = colorVariant,
        crackStage = CrackStage.CRACK_2,
        modifier = Modifier
            .size(width = CrackingEggWidth, height = CrackingEggHeight)
            .semantics { contentDescription = description }
            .graphicsLayer {
                rotationZ = rotation.value
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
                transformOrigin = TransformOrigin(0.5f, 0.9f)
            },
    )
}

/**
 * 부화 결과 카드. 공룡 공개 연출(명세 11절 적용, 결정 D-215):
 * 1. 카드가 튀어나오며 공룡은 실루엣으로 먼저 보인다(잠깐 두근두근).
 * 2. 위에서 아래로 도트 한 줄씩 색이 채워진다(0.5초, [DinoImage] revealProgress).
 * 3. 두 번 통통 튄다(공중에서는 JUMP 프레임, 정수 픽셀 이동). 그 뒤로는 숨 쉰다(IDLE_A ↔ IDLE_B).
 * 이름·등급·메시지는 색이 다 채워진 뒤 나타난다 → 실루엣일 때 누구인지 미리 보이지 않는다.
 * @param isProfile [프로필로 쓰기] 를 눌러 저장됐다 → "프로필로 정했어요!" 로 바뀌고 다시 누를 수 없다.
 * @param animateReveal false 면 연출 없이 다 공개된 모습(미리보기용).
 */
@Composable
fun HatchResultCard(
    result: HatchResult.Hatched,
    onConfirm: () -> Unit,
    onViewInDex: () -> Unit,
    modifier: Modifier = Modifier,
    isProfile: Boolean = false,
    onUseAsProfile: () -> Unit = {},
    animateReveal: Boolean = true,
) {
    val species = result.species
    val start = if (animateReveal) 0f else 1f
    val cardScale = remember(result) { Animatable(if (animateReveal) CARD_START_SCALE else 1f) }
    val reveal = remember(result) { Animatable(start) }
    val hop = remember(result) { Animatable(1f) }
    val info = remember(result) { Animatable(start) }
    var settled by remember(result) { mutableStateOf(!animateReveal) }
    // 공룡이 공개되기 전(버튼이 보이지 않을 때)에는 [프로필로 쓰기] 가 눌리지 않는다.
    var revealed by remember(result) { mutableStateOf(!animateReveal) }
    LaunchedEffect(result) {
        if (!animateReveal) return@LaunchedEffect
        launch {
            cardScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        delay(SILHOUETTE_HOLD_MILLIS)
        reveal.animateTo(1f, tween(REVEAL_MILLIS, easing = LinearEasing))
        revealed = true
        launch { info.animateTo(1f, tween(INFO_FADE_MILLIS)) }
        hop.snapTo(0f)
        hop.animateTo(1f, tween(HOPS_MILLIS, easing = LinearEasing))
        settled = true
    }
    val hopPx = with(LocalDensity.current) { HopHeight.toPx() }
    val airborne = hopsHeightFraction(hop.value) > AIRBORNE_FRACTION

    DinoPopupContent(
        title = stringResource(R.string.hatch_result_title),
        confirmText = stringResource(R.string.action_ok),
        onConfirm = onConfirm,
        dismissText = stringResource(R.string.action_view_in_dex),
        onDismiss = onViewInDex,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = cardScale.value
                scaleY = cardScale.value
            },
        ) {
            Box(
                modifier = Modifier
                    .size(DinoImageSize)
                    .pixelFrame(PixelFrameDefaults.grade(species.grade), DinoColors.gradeContainer(species.grade))
                    .padding(PixelFrameDefaults.Thickness),
                contentAlignment = Alignment.Center,
            ) {
                DinoImage(
                    speciesId = species.id,
                    pose = if (airborne) DinoPose.JUMP else DinoPose.IDLE_A,
                    animate = settled,
                    name = stringResource(R.string.cd_dinosaur_image, species.nameKo),
                    revealProgress = { reveal.value },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // 정수 픽셀만 움직인다 → 도트 경계가 흐려지지 않는다.
                            translationY = -(hopPx * hopsHeightFraction(hop.value)).roundToInt().toFloat()
                        },
                )
            }
            if (species.isKorean) {
                KoreanRibbon(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = PixelFrameDefaults.Thickness + DinoDimens.SpaceXS)
                        .graphicsLayer { alpha = info.value },
                )
            }
            if (result.isNew) {
                NewBadge(
                    Modifier
                        .align(Alignment.TopEnd)
                        .graphicsLayer { alpha = info.value },
                )
            }
        }
        val infoModifier = Modifier.graphicsLayer { alpha = info.value }
        Column(modifier = infoModifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = species.nameKo, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                text = species.nameEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        GradeBadge(grade = species.grade, modifier = infoModifier)
        Text(
            modifier = infoModifier,
            text = if (result.isNew) {
                stringResource(R.string.hatch_result_new_message)
            } else {
                stringResource(R.string.hatch_result_duplicate_message, formatAmount(result.ownedCount.toLong()))
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        result.refund?.let { RefundRow(it, infoModifier) }
        if (result.isNew) {
            DinoSecondaryButton(
                text = stringResource(if (isProfile) R.string.hatch_profile_done else R.string.hatch_use_as_profile),
                onClick = onUseAsProfile,
                enabled = revealed && !isProfile,
                iconRes = if (isProfile) R.drawable.ic_check else R.drawable.ic_account,
                modifier = infoModifier.testTag(HATCH_USE_AS_PROFILE_TAG),
            )
        }
    }
}

/** 테스트에서 [프로필로 쓰기] 버튼을 찾을 때 쓰는 태그. */
const val HATCH_USE_AS_PROFILE_TAG = "hatch_use_as_profile"

/** 진행도 t(0~1) 동안 점점 낮게 [HOP_COUNT] 번 튄다. 0 = 바닥, 1 = 가장 높이. */
internal fun hopsHeightFraction(t: Float): Float {
    if (t <= 0f || t >= 1f) return 0f
    return abs(sin(t * PI.toFloat() * HOP_COUNT)) * (1f - t * HOP_DECAY)
}

@Composable
private fun NewBadge(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_hatch_result_new)
    Text(
        text = stringResource(R.string.hatch_result_new_badge),
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        modifier = modifier
            .graphicsLayer { rotationZ = NEW_BADGE_TILT }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceXS)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun RefundRow(refund: Reward, modifier: Modifier = Modifier) {
    val (iconRes, text) = when (refund) {
        is Reward.Gold -> R.drawable.ic_gold to stringResource(R.string.hatch_refund_gold, formatAmount(refund.amount))
        is Reward.Diamond -> R.drawable.ic_diamond to stringResource(R.string.hatch_refund_diamond, formatAmount(refund.amount))
        // 환급은 골드·다이아뿐이다(GameConfig.DuplicateRefund).
        is Reward.Egg, is Reward.Item -> return
    }
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
            tint = Color.Unspecified,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Text(text = text, style = MaterialTheme.typography.titleSmall)
    }
}

private val DinoImageSize = 160.dp
private val CrackingEggWidth = 200.dp
private val CrackingEggHeight = 250.dp
private const val CRACK_SHAKES = 4
private const val CRACK_SHAKE_DEGREES = 10f
private const val CRACK_SHAKE_STEP_MILLIS = 50
private const val POP_SCALE = 1.3f
private const val POP_MILLIS = 180
private const val REVEAL_FADE_MILLIS = 200
private const val CARD_START_SCALE = 0.6f
private const val NEW_BADGE_TILT = 12f

/** 공개 연출(D-215): 실루엣으로 기다림 → 한 줄씩 색 채우기(명세 0.5초) → 두 번 튀기. */
private const val SILHOUETTE_HOLD_MILLIS = 450L
private const val REVEAL_MILLIS = 500
private const val HOPS_MILLIS = 700
private const val HOP_COUNT = 2
private const val HOP_DECAY = 0.5f
private const val INFO_FADE_MILLIS = 250
private val HopHeight = 24.dp

/** 이 높이(최고 높이 대비)보다 높이 떠 있으면 JUMP 프레임. 땅에 닿을 때는 서 있는 프레임. */
private const val AIRBORNE_FRACTION = 0.15f

private val PreviewSpecies = DinosaurSpecies(
    id = "triceratops",
    nameKo = "트리케라톱스",
    nameEn = "Triceratops",
    grade = EggGrade.RARE,
    period = Period.CRETACEOUS,
    periodDetail = "후기 백악기",
    diet = Diet.HERBIVORE,
    lengthM = 8.0,
    lengthMaxM = 9.0,
    region = "미국, 캐나다",
    isKorean = false,
    facts = listOf("뿔이 세 개 있어요.", "프릴이 있어요."),
    imageRes = "dino_triceratops",
    soundRes = "roar_triceratops",
)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun HatchResultCardNewPreview() {
    DinoTheme {
        HatchResultCard(
            result = HatchResult.Hatched(PreviewSpecies, isNew = true, ownedCount = 1, refund = null, eggColorVariant = 0),
            onConfirm = {},
            onViewInDex = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
            animateReveal = false,
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun HatchResultCardDuplicatePreview() {
    DinoTheme {
        HatchResultCard(
            result = HatchResult.Hatched(
                PreviewSpecies,
                isNew = false,
                ownedCount = 2,
                refund = Reward.Gold(300),
                eggColorVariant = 0,
            ),
            onConfirm = {},
            onViewInDex = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
            animateReveal = false,
        )
    }
}
