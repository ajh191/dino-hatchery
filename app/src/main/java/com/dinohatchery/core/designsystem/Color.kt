package com.dinohatchery.core.designsystem

import androidx.compose.ui.graphics.Color
import com.dinohatchery.domain.model.EggGrade

// 명세 8절: 밝고 둥근 파스텔 + 선명한 포인트 컬러. 다크모드 미지원(라이트 고정).

// 포인트(주황) — 주요 버튼, 선택된 탭
internal val Coral = Color(0xFFFF7A2F)
internal val CoralContainer = Color(0xFFFFE1CC)
internal val OnCoralContainer = Color(0xFF5A2300)

// 보조(초록 잎) — 보조 버튼, 칩
internal val Leaf = Color(0xFF3FA66B)
internal val LeafContainer = Color(0xFFD5F2E1)
internal val OnLeafContainer = Color(0xFF0F3D24)

// 3차(하늘) — 정보성 강조
internal val Sky = Color(0xFF3D9BF0)
internal val SkyContainer = Color(0xFFD7EBFF)
internal val OnSkyContainer = Color(0xFF0B3460)

// 바탕
internal val Cream = Color(0xFFFFFBF0) // res/values/colors.xml window_background 와 동일
internal val CreamVariant = Color(0xFFFFF0D4)
internal val Cocoa = Color(0xFF3B2F2A) // 기본 글자색: 검정보다 부드러운 진갈색
internal val CocoaVariant = Color(0xFF6E5D52)
internal val Sand = Color(0xFFE6D3B5) // 테두리
internal val Berry = Color(0xFFE5484D) // 에러

/** 게임 고유 색상. Material ColorScheme 에 없는 것만 둔다. */
object DinoColors {
    val Gold = Color(0xFFF4B400)
    val Diamond = Color(0xFF29B6F6)

    // 명세 8절 등급 컬러: 일반 = 초록, 희귀 = 파랑/보라, 전설 = 금색
    val GradeCommon = Color(0xFF4CAF50)
    val GradeCommonContainer = Color(0xFFDDF3DE)
    val GradeRare = Color(0xFF6C5CE7)
    val GradeRareContainer = Color(0xFFE3DFFF)
    val GradeLegendary = Color(0xFFF2A900)
    val GradeLegendaryContainer = Color(0xFFFFF0C2)

    fun grade(grade: EggGrade): Color = when (grade) {
        EggGrade.COMMON -> GradeCommon
        EggGrade.RARE -> GradeRare
        EggGrade.LEGENDARY -> GradeLegendary
    }

    fun gradeContainer(grade: EggGrade): Color = when (grade) {
        EggGrade.COMMON -> GradeCommonContainer
        EggGrade.RARE -> GradeRareContainer
        EggGrade.LEGENDARY -> GradeLegendaryContainer
    }

    // 도트 카드 테두리(명세 11-1, 결정 D-213): 외곽선 / 빛을 받는 위·왼쪽 / 아래·오른쪽(= 등급 색)
    val FrameCommonOutline = Color(0xFF2E7D32)
    val FrameCommonLight = Color(0xFF8BD88E)
    val FrameRareOutline = Color(0xFF332A8C)
    val FrameRareLight = Color(0xFF5B9BF5) // 파랑
    val FrameRareDark = Color(0xFF8E6CF0) // 보라
    val FrameRareSparkle = Color(0xFFCFE3FF)
    val FrameLegendaryOutline = Color(0xFF946000)
    val FrameLegendaryLight = Color(0xFFFFD54F)
    val FrameLegendaryGlow = Color(0xFFFFF3B0)
    val FrameSparkleCore = Color(0xFFFFFFFF)

    /** "우리나라 공룡" 리본 (명세 11-1). 흰 글자와 대비 4.5:1 이상. */
    val KoreanRibbon = Color(0xFFD12F3F)
}
