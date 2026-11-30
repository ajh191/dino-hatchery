package com.dinohatchery.core.designsystem.dino

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoTheme

/**
 * 공룡 얼굴 도트 그림 (프로필, FN-SYS-005). IDLE_A 프레임에서 [DinoSprite.profileCrop] 자리를 크게 보여 준다.
 * [DinoImage] 와 같이 흐림 없는 최근접 확대(FilterQuality.None) + 정수 배율 + 정수 px 위치만 쓴다.
 * 프레임은 [DinoSpriteCache] 에서 가져오므로 PNG 시트로 바꾸면 얼굴도 따라 바뀐다.
 * 칸 모양(원 등)은 [modifier] 의 clip 으로 정한다. 얼굴 자리나 그림이 없는 공룡은 아무것도 그리지 않는다.
 * 옆에 이름이 있는 장식용 그림이라 접근성 설명은 없다(설명은 감싸는 버튼이 맡는다).
 */
@Composable
fun DinoFaceImage(speciesId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val crop = remember(speciesId) { DinoSprites.find(speciesId)?.profileCrop }
    val image = remember(speciesId) { DinoSpriteCache.frame(context.applicationContext, speciesId, DinoPose.IDLE_A) }
    Spacer(
        modifier = modifier.drawBehind {
            if (crop == null || image == null) return@drawBehind
            val placement = DinoSpriteLayout.placeCrop(size.width.toInt(), size.height.toInt(), crop, image.width)
            drawImage(
                image = image,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(image.width, image.height),
                dstOffset = IntOffset(placement.left, placement.top),
                dstSize = IntSize(placement.size, placement.size),
                filterQuality = FilterQuality.None,
            )
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun DinoFaceImagePreview() {
    DinoTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(44.dp, 64.dp, 96.dp).forEach { size ->
                DinoFaceImage(
                    speciesId = GameConfig.Character.DEFAULT_SPECIES_ID,
                    modifier = Modifier.size(size).clip(CircleShape),
                )
            }
        }
    }
}
