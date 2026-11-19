package com.dinohatchery.feature.dex.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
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
import com.dinohatchery.core.designsystem.component.KoreanRibbon
import com.dinohatchery.core.designsystem.component.PixelFrameDefaults
import com.dinohatchery.core.designsystem.component.PixelFrameStyle
import com.dinohatchery.core.designsystem.component.pixelFrame
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.domain.model.EggGrade
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
) {
    val progress = remember { Animatable(1f) }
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
            .padding(bottom = PixelFrameDefaults.Thickness + DinoDimens.SpaceM),
        contentAlignment = Alignment.BottomCenter,
    ) {
        DinoImage(
            speciesId = speciesId,
            pose = if (jumping) DinoPose.JUMP else DinoPose.IDLE_A,
            animate = !jumping && !silhouette,
            silhouette = silhouette,
            name = name,
            modifier = Modifier
                .fillMaxWidth(IMAGE_WIDTH_FRACTION)
                .aspectRatio(1f)
                .graphicsLayer {
                    // 정수 픽셀만 움직인다 → 도트 경계가 흐려지지 않는다.
                    translationY = -(jumpPx * hopHeightFraction(progress.value)).roundToInt().toFloat()
                },
        )
        if (isKorean) {
            KoreanRibbon(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = PixelFrameDefaults.Thickness + DinoDimens.SpaceS),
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
