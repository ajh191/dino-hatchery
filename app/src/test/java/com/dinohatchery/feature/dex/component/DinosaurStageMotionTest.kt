package com.dinohatchery.feature.dex.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.1 바운스 곡선: 바닥에서 시작해 점점 낮게 세 번 튀고 바닥에서 멈춘다. */
class DinosaurStageMotionTest {

    private val samples = (0..900).map { it / 900f }

    @Test
    fun `처음과 끝은 바닥이고 찌그러짐도 없이 멈춘다`() {
        assertEquals(0f, bounceHeightFraction(0f), 0f)
        assertEquals(0f, bounceHeightFraction(1f), 0f)
        assertEquals(0f, squashFraction(1f), 0f)
    }

    @Test
    fun `높이는 0 과 1 사이이고 뛸 때마다 낮아진다`() {
        assertTrue(samples.all { bounceHeightFraction(it) in 0f..1f })
        val peaks = listOf(0f..1 / 3f, 1 / 3f..2 / 3f, 2 / 3f..1f).map { range ->
            samples.filter { it in range }.maxOf(::bounceHeightFraction)
        }
        assertTrue("세 번 모두 떠야 해요: $peaks", peaks.all { it > 0f })
        assertTrue("점점 낮아져야 해요: $peaks", peaks[0] > peaks[1] && peaks[1] > peaks[2])
    }

    @Test
    fun `찌그러짐은 작고 공중에서는 거의 없다`() {
        assertTrue(samples.all { squashFraction(it) in 0f..0.1f })
        // 첫 번째 뜀 꼭대기(t = 1/6)에서는 찌그러지지 않는다.
        assertEquals(0f, squashFraction(1 / 6f), 0.001f)
    }
}
