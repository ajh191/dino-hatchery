package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner.Size
import kotlin.math.max

/**
 * 러닝 화면 배율 (순수 Kotlin). 화면 폭(px) 하나로 정한다.
 *
 * 결정(D-209): 공룡 도트는 정수 배율로만 그린다(명세 11-2, 흐림·들쭉날쭉한 픽셀 금지). 그래서 화면 배율을
 * 도트 1픽셀 = [spriteScale] 화면 픽셀이 되게 맞추고, 보이는 땅 길이가 그만큼 기기마다 조금 달라진다.
 * 배율은 "보이는 길이가 [Size.VIEW_WIDTH] 이상" 인 가장 큰 정수 → 앞을 보는 거리가 10m 보다 짧아지는 기기는 없다.
 * 공룡과 장애물 크기(m)·물리는 기기와 상관없이 같다.
 *
 * @param spriteScale 도트 1픽셀을 몇 × 몇 화면 픽셀로 그릴지.
 * @param pixelsPerMeter 월드 1m = 화면 몇 픽셀인지.
 * @param viewWidthMeters 화면 가로에 보이는 땅 길이(m).
 */
data class RunnerViewport(val spriteScale: Int, val pixelsPerMeter: Float, val viewWidthMeters: Double) {
    companion object {
        fun forWidth(widthPx: Int): RunnerViewport {
            val spritePixelsAcross = Size.VIEW_WIDTH * Size.SPRITE_PIXELS_PER_METER
            val scale = max(1, (widthPx / spritePixelsAcross).toInt())
            val pixelsPerMeter = scale * Size.SPRITE_PIXELS_PER_METER
            return RunnerViewport(
                spriteScale = scale,
                pixelsPerMeter = pixelsPerMeter.toFloat(),
                viewWidthMeters = widthPx.toDouble() / pixelsPerMeter,
            )
        }
    }
}
