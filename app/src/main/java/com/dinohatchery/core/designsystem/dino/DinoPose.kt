package com.dinohatchery.core.designsystem.dino

/**
 * 공룡 스프라이트 포즈 6프레임 (명세 11-2).
 * [sheetIndex] 는 PNG 스프라이트 시트(가로 384 × 세로 64)에서 몇 번째 64×64 칸인지다(왼쪽부터 0).
 */
enum class DinoPose(val sheetIndex: Int) {
    /** 기본 자세 1 (숨 내쉼). */
    IDLE_A(0),

    /** 기본 자세 2 (숨 들이쉼: 몸 1픽셀 위). */
    IDLE_B(1),

    /** 달리기 1. */
    RUN_A(2),

    /** 달리기 2 (다리 앞뒤 교차, 몸 1픽셀 위). */
    RUN_B(3),

    /** 점프: 다리를 모으고 꼬리를 살짝 위로. */
    JUMP(4),

    /** 슬라이딩: 몸을 낮추고 머리를 앞으로 숙인 자세 (높이 IDLE 의 약 60%). */
    SLIDE(5),
}

/** 반복 재생하는 포즈 묶음. IDLE = 0.5초 간격, RUN = 0.12초 간격 (명세 11-2). */
enum class DinoAnimation(val frames: List<DinoPose>, val frameMillis: Long) {
    IDLE(listOf(DinoPose.IDLE_A, DinoPose.IDLE_B), DinoSpriteSpec.IDLE_FRAME_MILLIS),
    RUN(listOf(DinoPose.RUN_A, DinoPose.RUN_B), DinoSpriteSpec.RUN_FRAME_MILLIS),
}

/** 도트 스프라이트 공통 규격 (명세 11-1·11-2). 밸런스 수치가 아니라 그림 규격이라 GameConfig 가 아닌 여기에 둔다. */
object DinoSpriteSpec {
    /** 공룡 1프레임 = 64×64 픽셀. */
    const val SIZE = 64

    /** 발이 닿는 바닥줄 (y). */
    const val BASELINE_Y = 59

    /** 공룡 1마리당 최대 색 수 (볼터치 1색은 따로 허용). */
    const val MAX_COLORS = 8

    /** 실루엣 색 (미획득 공룡). */
    const val SILHOUETTE_ARGB = 0xFF2B2B2B

    const val IDLE_FRAME_MILLIS = 500L
    const val RUN_FRAME_MILLIS = 120L

    /** PNG 스프라이트 시트 크기: 64×64 칸 6개를 가로로. */
    val SHEET_WIDTH = SIZE * DinoPose.entries.size
    const val SHEET_HEIGHT = SIZE
}
