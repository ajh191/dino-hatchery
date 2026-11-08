package com.dinohatchery.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.dinohatchery.core.designsystem.DinoMotion
import com.dinohatchery.core.designsystem.formatAmount
import kotlin.math.roundToLong

/**
 * 0 에서 [target] 까지 숫자가 올라가는 글자 (명세 8절: 큰 재화 획득 시 카운트업).
 * [format] 으로 "골드 1,234" 처럼 감싼다. 애니메이션이 끝나면 정확히 [target] 을 보여 준다.
 */
@Composable
fun CountUpText(
    target: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    format: @Composable (String) -> String = { it },
) {
    val animated = remember { Animatable(0f) }
    // isRunning 으로 판단하면 애니메이션이 시작되기 전 첫 프레임에 목표 숫자가 번쩍 보인다.
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(target) {
        done = false
        animated.animateTo(target.toFloat(), tween(DinoMotion.COUNT_UP_MILLIS, easing = FastOutSlowInEasing))
        done = true
    }
    val shown = if (done) target else animated.value.roundToLong().coerceAtMost(target)
    Text(text = format(formatAmount(shown)), modifier = modifier, style = style, color = color)
}
