package com.dinohatchery.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-MAIN-001: 슬라이딩 윈도우 "최근 1초 내 20회"(D-284) 초과 입력은 무시. */
class TapRateLimiterTest {

    private val limiter = TapRateLimiter() // GameConfig 기본값: 1초 20회

    @Test
    fun `1초 안에 20번까지 받아들이고 21번째부터 무시한다`() {
        repeat(20) { i -> assertTrue("${i + 1}번째", limiter.tryAcquire(nowMillis = i * 25L)) }

        assertFalse(limiter.tryAcquire(500))
        assertFalse(limiter.tryAcquire(999))
    }

    @Test
    fun `창이 탭마다 따라 움직여서 가장 오래된 탭이 1초 지나면 한 번 더 받는다`() {
        repeat(20) { i -> assertTrue(limiter.tryAcquire(i * 50L)) } // 0, 50, …, 950

        assertFalse(limiter.tryAcquire(999)) // 0 이 아직 창 안
        assertTrue(limiter.tryAcquire(1_000)) // 0 이 빠짐
        assertFalse(limiter.tryAcquire(1_001)) // 50~1000 으로 다시 20개
        assertTrue(limiter.tryAcquire(1_050)) // 50 이 빠짐
    }

    @Test
    fun `고정 구간이 아니라서 초 경계에 몰아 친 탭도 40번이 되지 않는다`() {
        repeat(20) { i -> assertTrue(limiter.tryAcquire(980L + i)) } // 0.980 ~ 0.999초

        // 고정 1초 구간이었다면 1.000초부터 새로 20번을 받았을 것이다.
        repeat(20) { i -> assertFalse(limiter.tryAcquire(1_000L + i)) }
        assertTrue(limiter.tryAcquire(1_980))
    }

    @Test
    fun `무시한 탭은 창을 차지하지 않는다`() {
        repeat(20) { assertTrue(limiter.tryAcquire(0)) }
        // 계속 연타해도
        (1L..999L).forEach { assertFalse(limiter.tryAcquire(it)) }
        // 받아들인 탭이 1초 지나면 다시 20번 받는다.
        repeat(20) { assertTrue(limiter.tryAcquire(1_000)) }
        assertFalse(limiter.tryAcquire(1_000))
    }

    @Test
    fun `멀티터치 동시 입력도 각각 1회로 세고 같은 제한을 받는다`() {
        val results = List(25) { limiter.tryAcquire(nowMillis = 0) }

        assertEquals(20, results.count { it })
        assertEquals(List(20) { true } + List(5) { false }, results)
    }

    @Test
    fun `5초 동안 초당 50번 연타하면 정확히 100번만 받아들인다`() {
        val accepted = (0L until 5_000L step 20L).count { limiter.tryAcquire(it) }

        assertEquals(100, accepted)
    }

    @Test
    fun `reset 하면 창이 비워진다`() {
        repeat(20) { limiter.tryAcquire(0) }
        assertFalse(limiter.tryAcquire(1))

        limiter.reset()

        assertTrue(limiter.tryAcquire(1))
    }

    @Test
    fun `횟수와 창 길이는 양수여야 한다`() {
        assertThrows(IllegalArgumentException::class.java) { TapRateLimiter(maxTaps = 0) }
        assertThrows(IllegalArgumentException::class.java) { TapRateLimiter(windowMillis = 0) }
    }
}
