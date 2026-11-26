package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.dino.DinoSpriteLayout

/**
 * 앱 아이콘과 같은 도트 얼굴 로고 (명세 15절). 시작 화면(0.0) 위쪽 로고 자리에 쓴다(D-275).
 * - 그림: res/drawable-nodpi/app_icon_face.png (32×32). tools/icongen 이 design/icon/icon_face.txt 로 만든 결과물이라
 *   직접 고치지 않고 격자를 고쳐 다시 만든다.
 * - 배경: 아이콘과 같은 배경색 원(@color/ic_launcher_background, 지금은 흰색 — D-279).
 * - [com.dinohatchery.core.designsystem.dino.DinoImage] 와 같이 흐림 없는 최근접 확대(FilterQuality.None) +
 *   들어가는 가장 큰 정수 배율 + 정수 px 가운데 정렬. 소수 배율은 픽셀 크기가 들쭉날쭉해지므로 쓰지 않는다.
 * - 바로 아래에 앱 이름 글자가 있어 장식용 그림으로 둔다(접근성 설명 없음).
 */
@Composable
fun AppIconLogo(modifier: Modifier = Modifier) {
    val face = ImageBitmap.imageResource(R.drawable.app_icon_face)
    val background = colorResource(R.color.ic_launcher_background)
    Spacer(
        modifier = modifier.drawBehind {
            drawCircle(color = background)
            // 그림 칸 = 원 지름 × 56/72: 런처가 보여 주는 72dp 안에서 그림 56dp 가 차지하는 비율과 같다(D-280).
            val box = (size.minDimension * ART_TO_CIRCLE).toInt()
            val placement = DinoSpriteLayout.place(box, box, face.width)
            val left = ((size.width.toInt() - box) / 2) + placement.left
            val top = ((size.height.toInt() - box) / 2) + placement.top
            drawImage(
                image = face,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(face.width, face.height),
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(placement.size, placement.size),
                filterQuality = FilterQuality.None,
            )
        },
    )
}

/** 적응형 아이콘: 그림 56dp(도트 32칸 × 1.75dp) ÷ 런처에 보이는 72dp. */
private const val ART_TO_CIRCLE = 56f / 72f

@Preview(showBackground = true)
@Composable
private fun AppIconLogoPreview() {
    DinoTheme {
        AppIconLogo(modifier = Modifier.size(200.dp))
    }
}
