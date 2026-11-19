package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * "우리나라 공룡" 리본 (명세 11-1: isKorean 공룡 카드 위쪽). 양 끝이 도트 계단으로 갈라진 띠.
 * 결정(D-214): 글자는 읽어 주지 않는다 → 카드 설명에 "우리나라 공룡이에요" 를 붙인다(`R.string.cd_with_korean_ribbon`).
 * 좁은 카드에서는 글자를 조금씩 줄여 한 줄에 맞춘다.
 */
@Composable
fun KoreanRibbon(modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    BasicText(
        text = stringResource(R.string.dino_korean_ribbon),
        style = style,
        color = { Color.White },
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = MinFontSize, maxFontSize = style.fontSize, stepSize = FontStep),
        modifier = modifier
            .clearAndSetSemantics {}
            .clip(RibbonShape(TailNotch))
            .background(DinoColors.KoreanRibbon)
            .padding(horizontal = TailNotch * 2, vertical = 2.dp),
    )
}

/** 양 끝 가운데 1/3 을 한 칸 파낸 띠(제비꼬리를 도트로). */
private data class RibbonShape(val notch: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val n = with(density) { max(1, notch.toPx().roundToInt()) }.toFloat()
        val w = size.width
        val h = size.height
        val a = (h / 3).roundToInt().toFloat()
        val b = h - a
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, a)
            lineTo(w - n, a)
            lineTo(w - n, b)
            lineTo(w, b)
            lineTo(w, h)
            lineTo(0f, h)
            lineTo(0f, b)
            lineTo(n, b)
            lineTo(n, a)
            lineTo(0f, a)
            close()
        }
        return Outline.Generic(path)
    }
}

private val TailNotch = 3.dp
private val MinFontSize = 8.sp
private val FontStep = 0.5.sp

@Preview(showBackground = true)
@Composable
private fun KoreanRibbonPreview() {
    DinoTheme {
        KoreanRibbon()
    }
}
