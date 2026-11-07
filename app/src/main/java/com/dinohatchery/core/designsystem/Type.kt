package com.dinohatchery.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 명세 8절: 굵고 둥근 서체.
 * 결정: 폰트 파일이 아직 없어 시스템 기본 서체를 굵게(Bold/ExtraBold) 쓴다.
 * 둥근 서체(.ttf)를 res/font 에 추가하면 [DinoFontFamily] 만 바꾸면 된다.
 */
val DinoFontFamily: FontFamily = FontFamily.Default

private fun style(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = DinoFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

// 아동 가독성을 위해 Material 기본보다 한 단계씩 크게 잡는다.
val DinoTypography = Typography(
    displayLarge = style(48, 56, FontWeight.ExtraBold),
    displayMedium = style(40, 48, FontWeight.ExtraBold),
    displaySmall = style(34, 42, FontWeight.ExtraBold),
    headlineLarge = style(30, 38, FontWeight.ExtraBold),
    headlineMedium = style(26, 34, FontWeight.ExtraBold),
    headlineSmall = style(22, 30, FontWeight.ExtraBold),
    titleLarge = style(22, 28, FontWeight.Bold),
    titleMedium = style(18, 24, FontWeight.Bold),
    titleSmall = style(16, 22, FontWeight.Bold),
    bodyLarge = style(18, 26, FontWeight.Medium),
    bodyMedium = style(16, 24, FontWeight.Medium),
    bodySmall = style(14, 20, FontWeight.Medium),
    labelLarge = style(16, 22, FontWeight.Bold),
    labelMedium = style(14, 20, FontWeight.Bold),
    labelSmall = style(13, 18, FontWeight.Bold),
)
