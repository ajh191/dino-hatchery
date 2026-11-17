package com.dinohatchery.core.designsystem.dino

import kotlin.math.roundToInt

/**
 * 격자 문자 → 색 규칙 (명세 11-2).
 * '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 */
object DinoPixel {
    const val TRANSPARENT = '.'
    const val OUTLINE = 'O'
    const val MAIN = 'M'
    const val SHADOW = 'S'
    const val BELLY = 'B'
    const val ACCENT1 = 'A'
    const val ACCENT2 = 'C'
    const val EYE_WHITE = 'W'
    const val PUPIL = 'P'
    const val BLUSH = 'K'
}

/**
 * 공룡 1마리의 팔레트 (명세 11-1·11-3). 색은 0xAARRGGBB.
 * - 외곽선 = 메인 색을 45% 어둡게, 그림자 = 메인 색을 20% 어둡게 (직접 적지 않고 계산한다).
 * - 눈 흰자·눈동자·볼터치는 모든 공룡 공통.
 * - [accent1]/[accent2] 가 없는 공룡은 null. 그 공룡 격자에 'A'/'C' 가 있으면 검증에서 걸린다.
 */
data class DinoPalette(
    val main: Long,
    val belly: Long,
    val accent1: Long? = null,
    val accent2: Long? = null,
) {
    val outline: Long get() = darken(main, OUTLINE_DARKEN)
    val shadow: Long get() = darken(main, SHADOW_DARKEN)

    /** 격자 문자의 색. 투명('.')이거나 이 팔레트에 없는 문자면 null. */
    fun colorOf(pixel: Char): Long? = when (pixel) {
        DinoPixel.OUTLINE -> outline
        DinoPixel.MAIN -> main
        DinoPixel.SHADOW -> shadow
        DinoPixel.BELLY -> belly
        DinoPixel.ACCENT1 -> accent1
        DinoPixel.ACCENT2 -> accent2
        DinoPixel.EYE_WHITE -> EYE_WHITE
        DinoPixel.PUPIL -> PUPIL
        DinoPixel.BLUSH -> BLUSH
        else -> null
    }

    companion object {
        const val EYE_WHITE = 0xFFFFFFFF
        const val PUPIL = 0xFF2B2B2B
        const val BLUSH = 0xFFF7A1B5
        const val OUTLINE_DARKEN = 0.45
        const val SHADOW_DARKEN = 0.20

        /** RGB 각 채널에 (1 - [amount]) 를 곱한다. 알파는 그대로. */
        fun darken(argb: Long, amount: Double): Long {
            fun channel(shift: Int): Long = (((argb shr shift) and 0xFF) * (1 - amount)).roundToInt().toLong() shl shift
            return (argb and 0xFF000000) or channel(16) or channel(8) or channel(0)
        }
    }
}
