package com.dinohatchery.feature.dex.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.1 도감 상세: 공룡을 누르면 JUMP 프레임으로 0.3초 동안 한 번 폴짝 뛴다 (결정 D-216). */
class DinosaurStageMotionTest {

    private val samples = (0..300).map { it / 300f }

    @Test
    fun `처음과 끝은 바닥이다`() {
        assertEquals(0f, hopHeightFraction(0f), 0f)
        assertEquals(0f, hopHeightFraction(1f), 0f)
    }

    @Test
    fun `가운데에서 가장 높고 0 과 1 사이다`() {
        assertTrue(samples.all { hopHeightFraction(it) in 0f..1f })
        assertEquals(1f, hopHeightFraction(0.5f), 1e-6f)
        assertEquals(samples.maxOf(::hopHeightFraction), hopHeightFraction(0.5f), 1e-6f)
    }

    @Test
    fun `올라갈 때와 내려올 때가 대칭이다`() {
        samples.forEach { t -> assertEquals(hopHeightFraction(t), hopHeightFraction(1f - t), 1e-5f) }
    }
}
