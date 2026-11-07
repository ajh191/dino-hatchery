package com.dinohatchery.feature.hatchery.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.dinohatchery.core.designsystem.component.DinosaurImage
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.component.GradeBadge
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.Reward

/**
 * 1.3.1 부화 결과 팝업: 알 깨짐 연출 → 공룡 카드 등장.
 * 신규면 [NEW!] + "도감에 새로 등록됐어요!", 중복이면 보유 수와 환급 보상. [확인] [도감에서 보기].
 * 결정: 아이가 연출을 끝까지 보도록 깨짐 단계에서는 바깥 터치·뒤로 가기로 닫히지 않는다.
 */
@Composable
fun HatchResultDialog(
    result: HatchResult.Hatched,
    onConfirm: () -> Unit,
    onViewInDex: () -> Unit,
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
                HatchResultCard(result = result, onConfirm = onConfirm, onViewInDex = onViewInDex)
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

@Composable
fun HatchResultCard(
    result: HatchResult.Hatched,
    onConfirm: () -> Unit,
    onViewInDex: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val species = result.species
    val cardScale = remember(result) { Animatable(CARD_START_SCALE) }
    LaunchedEffect(result) {
        cardScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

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
            DinosaurImage(
                imageRes = species.imageRes,
                contentDescription = stringResource(R.string.cd_dinosaur_image, species.nameKo),
                modifier = Modifier
                    .size(DinoImageSize)
                    .clip(MaterialTheme.shapes.large)
                    .background(DinoColors.gradeContainer(species.grade))
                    .padding(DinoDimens.SpaceS),
            )
            if (result.isNew) NewBadge(Modifier.align(Alignment.TopEnd))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = species.nameKo, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                text = species.nameEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        GradeBadge(grade = species.grade)
        Text(
            text = if (result.isNew) {
                stringResource(R.string.hatch_result_new_message)
            } else {
                stringResource(R.string.hatch_result_duplicate_message, formatAmount(result.ownedCount.toLong()))
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        result.refund?.let { RefundRow(it) }
    }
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
private fun RefundRow(refund: Reward) {
    val (iconRes, text) = when (refund) {
        is Reward.Gold -> R.drawable.ic_gold to stringResource(R.string.hatch_refund_gold, formatAmount(refund.amount))
        is Reward.Diamond -> R.drawable.ic_diamond to stringResource(R.string.hatch_refund_diamond, formatAmount(refund.amount))
        // 환급은 골드·다이아뿐이다(GameConfig.DuplicateRefund).
        is Reward.Egg, is Reward.Item -> return
    }
    Row(
        modifier = Modifier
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
        )
    }
}
