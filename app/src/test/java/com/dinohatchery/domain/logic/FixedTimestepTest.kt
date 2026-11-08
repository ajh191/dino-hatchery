package com.dinohatchery.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FixedTimestepTest {

    private val step = 1.0 / 120
    private fun timestep() = FixedTimestep(stepSeconds = step, maxFrameSeconds = 0.1)

    /** [hz] 화면에서 [frames] 프레임 동안 돌린 스텝 수(첫 프레임은 기준만 잡는다). */
    private fun FixedTimestep.runFrames(hz: Int, frames: Int, startNanos: Long = 0L): Int {
        val frameNanos = 1_000_000_000L / hz
        return (0..frames).sumOf { advance(startNanos + it * frameNanos) }
    }

    @Test
    fun `첫 프레임은 기준 시각만 잡고 스텝을 돌리지 않는다`() {
        assertEquals(0, timestep().advance(123_456_789L))
    }

    @Test
    fun `화면 주사율과 상관없이 1초에 120 스텝이다`() {
        listOf(60, 90, 120).forEach { hz ->
            val steps = timestep().runFrames(hz, frames = hz)
            assertEquals("${hz}Hz", 120.0, steps.toDouble(), 1.0)
        }
    }

    @Test
    fun `60Hz 에서는 프레임마다 정확히 2 스텝이다`() {
        val t = timestep()
        t.advance(0L)
        repeat(60) { i -> assertEquals(2, t.advance((i + 1) * 16_666_667L)) }
    }

    @Test
    fun `오래 멈춘 프레임은 잘라서 계산한다`() {
        val t = timestep()
        t.advance(0L)

        val steps = t.advance(5_000_000_000L) // 5초 멈춤

        assertEquals(12, steps) // 0.1초 = 12 스텝
    }

    @Test
    fun `다시 시작하면 쉬는 동안의 시간을 몰아서 계산하지 않는다`() {
        val t = timestep()
        t.runFrames(hz = 60, frames = 10)
        t.reset()

        assertEquals(0, t.advance(9_000_000_000L))
        assertEquals(2, t.advance(9_000_000_000L + 16_666_667L))
    }

    @Test
    fun `보간 비율은 0 이상 1 이하다`() {
        val t = timestep()
        t.advance(0L)
        repeat(200) { i ->
            t.advance((i + 1) * 11_111_111L) // 90Hz
            assertTrue(t.alpha in 0.0..1.0)
        }
    }
}
