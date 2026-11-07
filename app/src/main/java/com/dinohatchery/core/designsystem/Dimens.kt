package com.dinohatchery.core.designsystem

import androidx.compose.ui.unit.dp

/** 레이아웃 치수 (밸런스 수치가 아닌 UI 규격). */
object DinoDimens {
    /** 명세 8절: 터치 영역 최소 56dp. */
    val MinTouchTarget = 56.dp

    /** 명세 8절: 주요 버튼은 화면 폭의 70% 이상. */
    const val PRIMARY_BUTTON_WIDTH_FRACTION = 0.7f

    val IconSmall = 20.dp
    val Icon = 24.dp
    val IconLarge = 32.dp

    val SpaceXS = 4.dp
    val SpaceS = 8.dp
    val SpaceM = 12.dp
    val SpaceL = 16.dp
    val SpaceXL = 24.dp
    val SpaceXXL = 32.dp
}

/** 애니메이션 시간. */
object DinoMotion {
    /** 재화 숫자 카운트업 애니메이션 시간. */
    const val COUNT_UP_MILLIS = 600
}
