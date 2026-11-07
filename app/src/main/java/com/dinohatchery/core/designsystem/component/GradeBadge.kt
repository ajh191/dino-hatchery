package com.dinohatchery.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.EggGrade

/**
 * 등급 뱃지 (명세 8절: 일반 = 초록, 희귀 = 보라, 전설 = 금색 + 반짝임).
 * @param label 기본값은 등급 이름("일반"). 알에는 "일반 알" 처럼 바꿔 넣는다.
 */
@Composable
fun GradeBadge(
    grade: EggGrade,
    modifier: Modifier = Modifier,
    label: String = stringResource(grade.labelRes()),
) {
    val color = DinoColors.grade(grade)
    val background = if (grade == EggGrade.LEGENDARY) {
        val shimmer by rememberInfiniteTransition(label = "legendaryShimmer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmer",
        )
        Modifier.drawBehind {
            // 금색 위로 밝은 띠가 왼쪽 → 오른쪽으로 지나간다.
            val bandWidth = size.width * SHIMMER_BAND_RATIO
            val x = -bandWidth + (size.width + bandWidth * 2) * shimmer
            drawRect(color)
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color.Transparent, ShimmerHighlight, Color.Transparent),
                    start = Offset(x - bandWidth, 0f),
                    end = Offset(x + bandWidth, size.height),
                ),
            )
        }
    } else {
        Modifier.background(color)
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .then(background)
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceXS),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

private const val SHIMMER_MILLIS = 1_600
private const val SHIMMER_BAND_RATIO = 0.35f
private val ShimmerHighlight = Color.White.copy(alpha = 0.6f)

@Preview(showBackground = true)
@Composable
private fun GradeBadgePreview() {
    DinoTheme {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            EggGrade.entries.forEach { GradeBadge(grade = it) }
        }
    }
}
