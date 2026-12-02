package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.dino.DinoFaceImage
import com.dinohatchery.domain.model.EggGrade

/**
 * 프로필 공룡 그림 (FN-SYS-006): 동그란 칸에 공룡 얼굴 + 등급 색 둥근 테두리.
 * 상단 바·프로필 화면·디버그 미리보기가 모두 이 함수로 그린다.
 * - 얼굴: [DinoFaceImage] (FilterQuality.None + 정수 배율).
 * - 테두리 색은 도트 카드 테두리([PixelFrameDefaults.grade])와 같다: 바깥 외곽선 + 안쪽은 빛을 받는 왼쪽 위 / 오른쪽 아래.
 *   결정(D-308): 등급은 dinosaurs.json 에만 있어서(그림 쪽에서 다시 정하지 않게) [grade] 로 받는다. 프로필 칸은 움직이지 않는다.
 * - 접근성 설명은 감싸는 쪽(버튼·격자 칸)이 맡는다.
 *
 * @param locked true 면 아직 만나지 못한 공룡: 실루엣 + 등급을 알 수 없는 회색 테두리.
 */
@Composable
fun DinoProfileImage(
    speciesId: String,
    grade: EggGrade,
    size: Dp,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
) {
    val style = if (locked) {
        PixelFrameDefaults.plain(MaterialTheme.colorScheme.outline)
    } else {
        PixelFrameDefaults.grade(grade)
    }
    val background = if (locked) MaterialTheme.colorScheme.surfaceVariant else DinoColors.gradeContainer(grade)
    DinoFaceImage(
        speciesId = speciesId,
        silhouette = locked,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .drawWithContent {
                drawContent()
                drawRing(style, ring = this.size.minDimension * PROFILE_RING_FRACTION)
            },
    )
}

private fun DrawScope.drawRing(style: PixelFrameStyle, ring: Float) {
    val outline = ring / OUTLINE_PARTS
    val band = ring - outline
    // 안쪽 띠: 왼쪽 위 절반은 밝은 색, 오른쪽 아래 절반은 등급 색(빛은 왼쪽 위에서 온다).
    val bandInset = outline + band / 2
    val bandTopLeft = Offset(bandInset, bandInset)
    val bandSize = Size(size.width - bandInset * 2, size.height - bandInset * 2)
    drawArc(style.light, LIGHT_START, HALF, useCenter = false, bandTopLeft, bandSize, style = Stroke(band))
    drawArc(style.dark, LIGHT_START + HALF, HALF, useCenter = false, bandTopLeft, bandSize, style = Stroke(band))
    drawCircle(style.outline, radius = (size.minDimension - outline) / 2, style = Stroke(outline))
}

/** 테두리 두께 = 지름의 7% (상단 바 44dp 에서 약 3dp). 그중 1/3 이 바깥 외곽선. */
internal const val PROFILE_RING_FRACTION = 0.07f
private const val OUTLINE_PARTS = 3
private const val LIGHT_START = 135f
private const val HALF = 180f

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DinoProfileImagePreview() {
    DinoTheme {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceS),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            DinoProfileImage("velociraptor", EggGrade.COMMON, size = 44.dp)
            DinoProfileImage("triceratops", EggGrade.RARE, size = 64.dp)
            DinoProfileImage("tyrannosaurus", EggGrade.LEGENDARY, size = 96.dp)
            DinoProfileImage("spinosaurus", EggGrade.LEGENDARY, size = 64.dp, locked = true)
        }
    }
}
