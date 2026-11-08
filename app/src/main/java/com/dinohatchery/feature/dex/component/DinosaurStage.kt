package com.dinohatchery.feature.dex.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinosaurImage
import com.dinohatchery.domain.model.EggGrade
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** 테스트에서 상세 화면의 공룡 그림을 찾을 때 쓰는 태그. */
const val DEX_DETAIL_IMAGE_TAG = "dex_detail_image"

/**
 * 상세 화면의 공룡 그림 무대: 색 바탕(무대)은 가만히 있고 공룡만 그 위에서 튄다.
 * 결정: 무대 위쪽에 뛸 자리를 비워 둔다 → 스크롤 화면 맨 위에서 튀어도 잘리지 않는다.
 *
 * 2.2.1 2D 모션: [onTap] 이 있으면 누를 때 공룡이 통통 세 번 튀어 오르고 [onTap] 으로 울음소리를 낸다.
 * 결정: 튀는 동안(약 0.9초) 다시 누르면 무시한다 → 연타해도 울음소리가 겹쳐 시끄러워지지 않는다.
 * [onTap] 이 null 이면(미획득) 누를 수 없는 그림이다.
 */
@Composable
fun DinosaurStage(
    imageRes: String,
    contentDescription: String,
    background: Color,
    modifier: Modifier = Modifier,
    silhouette: Boolean = false,
    onTap: (() -> Unit)? = null,
) {
    val progress = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var bounceJob by remember { mutableStateOf<Job?>(null) }
    val jumpPx = with(LocalDensity.current) { BounceHeight.toPx() }

    val clickModifier = if (onTap != null) {
        Modifier.clickable(onClickLabel = stringResource(R.string.action_roar), role = Role.Button) {
            if (bounceJob?.isActive == true) return@clickable
            onTap()
            bounceJob = scope.launch {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(BOUNCE_MILLIS, easing = LinearEasing))
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .testTag(DEX_DETAIL_IMAGE_TAG)
            .clip(MaterialTheme.shapes.large)
            .background(background)
            .then(clickModifier)
            .padding(bottom = DinoDimens.SpaceM),
        contentAlignment = Alignment.BottomCenter,
    ) {
        DinosaurImage(
            imageRes = imageRes,
            contentDescription = contentDescription,
            silhouette = silhouette,
            modifier = Modifier
                .fillMaxWidth(IMAGE_WIDTH_FRACTION)
                .aspectRatio(1f)
                .graphicsLayer {
                    val t = progress.value
                    translationY = -jumpPx * bounceHeightFraction(t)
                    val squash = squashFraction(t)
                    scaleX = 1f + squash
                    scaleY = 1f - squash
                    // 발밑을 기준으로 찌그러져야 땅에 닿는 느낌이 난다.
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
        )
    }
}

/** 진행도 t(0~1) 동안 점점 낮아지는 세 번의 뜀. 0 = 바닥, 1 = 가장 높이. */
internal fun bounceHeightFraction(t: Float): Float {
    if (t <= 0f || t >= 1f) return 0f
    return abs(sin(t * PI.toFloat() * BOUNCE_COUNT)) * (1f - t)
}

/** 바닥에 닿을 때 옆으로 퍼지는 정도. 처음(웅크림)과 착지 순간에 크고, 끝으로 갈수록 0. */
internal fun squashFraction(t: Float): Float {
    if (t >= 1f) return 0f
    val airborne = abs(sin(t * PI.toFloat() * BOUNCE_COUNT))
    val nearGround = (1f - airborne).let { it * it * it * it }
    return MAX_SQUASH * nearGround * (1f - t)
}

/**
 * 무대 폭 대비 공룡 그림 폭. 무대가 정사각형일 때 위쪽 빈자리 = 무대 × (1 − 0.72) − 아래 여백
 * → 220dp 무대에서 약 50dp 로, 가장 높이 뛰는 높이(약 40dp)보다 넉넉하다.
 */
private const val IMAGE_WIDTH_FRACTION = 0.72f
private val BounceHeight = 48.dp
private const val BOUNCE_MILLIS = 900
private const val BOUNCE_COUNT = 3
private const val MAX_SQUASH = 0.08f
private val PreviewStageSize = 220.dp

@Preview(showBackground = true)
@Composable
private fun DinosaurStagePreview() {
    DinoTheme {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            DinosaurStage(
                imageRes = "dino_velociraptor",
                contentDescription = stringResource(R.string.cd_dinosaur_image, "dino_velociraptor"),
                background = DinoColors.gradeContainer(EggGrade.COMMON),
                onTap = {},
                modifier = Modifier.size(PreviewStageSize),
            )
            DinosaurStage(
                imageRes = "dino_tyrannosaurus",
                contentDescription = stringResource(R.string.cd_dex_silhouette),
                background = MaterialTheme.colorScheme.surfaceVariant,
                silhouette = true,
                modifier = Modifier.size(PreviewStageSize),
            )
        }
    }
}
