package com.dinohatchery.core.designsystem.dino

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoTheme
import kotlinx.coroutines.delay

/**
 * 공룡 도트 그림의 단일 진입점 (명세 11-2). 크기는 [modifier] 로 정한다.
 * - 흐림 없는 최근접 확대(FilterQuality.None) + 칸에 들어가는 가장 큰 정수 배율 + 가운데 정렬.
 * - res/drawable-nodpi/dino_{id}.png 스프라이트 시트가 있으면 그 그림을, 없으면 코드 격자를 쓴다([DinoSpriteCache]).
 * - 아직 도트가 없는 공룡은 아무것도 그리지 않는다(기존 화면은 Step 13 에서 이 함수로 바꾼다, 결정 D-192).
 *
 * @param animate true 면 [pose] 대신 IDLE_A ↔ IDLE_B 를 0.5초마다 반복한다.
 * @param silhouette true 면 #2B2B2B 한 색으로 칠한 실루엣(미획득 공룡).
 * @param name 공룡 이름(접근성 설명). 실루엣이면 이름 대신 "아직 만나지 못한 공룡". null 이고 실루엣이 아니면 장식용 그림.
 */
@Composable
fun DinoImage(
    speciesId: String,
    modifier: Modifier = Modifier,
    pose: DinoPose = DinoPose.IDLE_A,
    animate: Boolean = false,
    silhouette: Boolean = false,
    name: String? = null,
) {
    val shownPose = if (animate) rememberAnimatedDinoPose(DinoAnimation.IDLE) else pose
    val context = LocalContext.current
    val image = remember(speciesId, shownPose) { DinoSpriteCache.frame(context.applicationContext, speciesId, shownPose) }
    val description = if (silhouette) stringResource(R.string.cd_dino_unmet) else name
    val semanticsModifier = if (description != null) {
        Modifier.semantics {
            contentDescription = description
            role = Role.Image
        }
    } else {
        Modifier
    }
    Spacer(
        modifier = modifier
            .then(semanticsModifier)
            .drawBehind { if (image != null) drawDinoFrame(image, silhouette) },
    )
}

/** [animation] 의 프레임을 정해진 간격으로 돌려 가며 지금 보여 줄 포즈를 준다. */
@Composable
fun rememberAnimatedDinoPose(animation: DinoAnimation): DinoPose {
    val index by produceState(initialValue = 0, animation) {
        while (true) {
            delay(animation.frameMillis)
            value = (value + 1) % animation.frames.size
        }
    }
    return animation.frames[index % animation.frames.size]
}

private val SilhouetteFilter = ColorFilter.tint(Color(DinoSpriteSpec.SILHOUETTE_ARGB))

private fun DrawScope.drawDinoFrame(image: ImageBitmap, silhouette: Boolean) {
    val placement = DinoSpriteLayout.place(size.width.toInt(), size.height.toInt(), image.width)
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(placement.left, placement.top),
        dstSize = IntSize(placement.size, placement.size),
        filterQuality = FilterQuality.None,
        colorFilter = if (silhouette) SilhouetteFilter else null,
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DinoImagePreview() {
    DinoTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DinoSprites.all.forEach { sprite ->
                DinoImage(speciesId = sprite.speciesId, modifier = Modifier.size(96.dp))
            }
            DinoImage(speciesId = DinoSprites.all.first().speciesId, modifier = Modifier.size(96.dp), silhouette = true)
        }
    }
}
