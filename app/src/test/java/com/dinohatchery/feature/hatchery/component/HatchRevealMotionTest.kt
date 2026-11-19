package com.dinohatchery.feature.hatchery.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 부화 공개 연출의 마지막 "통통 튀기" (결정 D-215): 바닥에서 시작해 점점 낮게 두 번 튀고 바닥에서 멈춘다. */
class HatchRevealMotionTest {

    private val samples = (0..700).map { it / 700f }

    @Test
    fun `처음과 끝은 바닥이다`() {
        assertEquals(0f, hopsHeightFraction(0f), 0f)
        assertEquals(0f, hopsHeightFraction(1f), 0f)
    }

    @Test
    fun `두 번 튀고 두 번째가 더 낮다`() {
        assertTrue(samples.all { hopsHeightFraction(it) in 0f..1f })
        val first = samples.filter { it < 0.5f }.maxOf(::hopsHeightFraction)
        val second = samples.filter { it >= 0.5f }.maxOf(::hopsHeightFraction)
        assertTrue("첫 번째 $first, 두 번째 $second", first > second && second > 0f)
        // 가운데(t = 0.5)에서 한 번 땅에 닿는다.
        assertEquals(0f, hopsHeightFraction(0.5f), 1e-5f)
    }
}
