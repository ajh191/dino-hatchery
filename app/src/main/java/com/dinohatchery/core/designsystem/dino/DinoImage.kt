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
import androidx.compose.ui.graphics.ColorMatrix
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
 * - 앱의 모든 공룡 그림이 이 함수로 그린다(결정 D-207). 그림이 없는 id 는 아무것도 그리지 않는다.
 *
 * @param animate true 면 [pose] 대신 IDLE_A ↔ IDLE_B 를 0.5초마다 반복한다.
 * @param silhouette true 면 #2B2B2B 한 색으로 칠한 실루엣(미획득 공룡).
 * @param grayscale true 면 흑백(지금 고를 수 없는 공룡: 탐험 중). [silhouette] 가 우선이다.
 * @param name 공룡 이름(접근성 설명). 실루엣이면 이름 대신 "아직 만나지 못한 공룡". null 이고 실루엣이 아니면 장식용 그림.
 * @param revealProgress 부화 공개 연출(0 = 전부 실루엣 → 1 = 전부 색). 위에서부터 도트 한 줄씩 색이 채워진다.
 *   그리기 단계에서만 읽어서 값이 바뀌어도 다시 그리기만 한다. null 이면 쓰지 않는다.
 */
@Composable
fun DinoImage(
    speciesId: String,
    modifier: Modifier = Modifier,
    pose: DinoPose = DinoPose.IDLE_A,
    animate: Boolean = false,
    silhouette: Boolean = false,
    grayscale: Boolean = false,
    name: String? = null,
    revealProgress: (() -> Float)? = null,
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
            .drawBehind {
                if (image == null) return@drawBehind
                val colorFilter = when {
                    silhouette -> SilhouetteFilter
                    grayscale -> GrayscaleFilter
                    else -> null
                }
                if (revealProgress != null && !silhouette) {
                    drawDinoReveal(image, revealProgress(), colorFilter)
                } else {
                    drawDinoFrame(image, colorFilter)
                }
            },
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

internal val SilhouetteFilter = ColorFilter.tint(Color(DinoSpriteSpec.SILHOUETTE_ARGB))
private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private fun DrawScope.drawDinoFrame(image: ImageBitmap, colorFilter: ColorFilter?) {
    val placement = DinoSpriteLayout.place(size.width.toInt(), size.height.toInt(), image.width)
    drawRows(image, placement, fromRow = 0, toRow = image.height, colorFilter = colorFilter)
}

/** 위쪽 [progress] 만큼의 도트 줄은 색으로, 나머지는 실루엣으로. 줄 단위로 끊어서 반쯤 칠한 줄이 없다. */
private fun DrawScope.drawDinoReveal(image: ImageBitmap, progress: Float, colorFilter: ColorFilter?) {
    val placement = DinoSpriteLayout.place(size.width.toInt(), size.height.toInt(), image.width)
    val revealedRows = (progress.coerceIn(0f, 1f) * image.height).toInt()
    drawRows(image, placement, fromRow = 0, toRow = revealedRows, colorFilter = colorFilter)
    drawRows(image, placement, fromRow = revealedRows, toRow = image.height, colorFilter = SilhouetteFilter)
}

/** 스프라이트의 [fromRow]..[toRow) 줄만 정수 픽셀 위치에 그린다(흐림 없는 최근접 확대). */
private fun DrawScope.drawRows(
    image: ImageBitmap,
    placement: SpritePlacement,
    fromRow: Int,
    toRow: Int,
    colorFilter: ColorFilter?,
) {
    if (toRow <= fromRow) return
    val dstTop = placement.top + fromRow * placement.size / image.height
    val dstBottom = placement.top + toRow * placement.size / image.height
    if (dstBottom <= dstTop) return
    drawImage(
        image = image,
        srcOffset = IntOffset(0, fromRow),
        srcSize = IntSize(image.width, toRow - fromRow),
        dstOffset = IntOffset(placement.left, dstTop),
        dstSize = IntSize(placement.size, dstBottom - dstTop),
        filterQuality = FilterQuality.None,
        colorFilter = colorFilter,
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
            DinoImage(speciesId = DinoSprites.all.first().speciesId, modifier = Modifier.size(96.dp), revealProgress = { 0.5f })
        }
    }
}
