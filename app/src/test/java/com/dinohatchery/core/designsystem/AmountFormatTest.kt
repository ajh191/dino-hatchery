package com.dinohatchery.core.designsystem

import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountFormatTest {

    @Test
    fun `재화는 천 단위 콤마를 찍는다`() {
        assertEquals("0", formatAmount(0))
        assertEquals("1,000", formatAmount(1_000))
        assertEquals("10,000", formatAmount(10_000))
    }

    @Test
    fun `몸길이는 소수 한 자리까지 쓰고 0 이면 뺀다`() {
        assertEquals("8", formatMeters(8.0))
        assertEquals("0.5", formatMeters(0.5))
        assertEquals("1.7", formatMeters(1.7))
        assertEquals("30", formatMeters(30.0))
        assertEquals("1.8", formatMeters(1.75))
        assertEquals("1,234", formatMeters(1_234.0))
    }

    @Test
    fun `확률은 소수 두 자리까지 반올림하고 뒤의 0은 뺀다`() {
        assertEquals("7.14", formatPercent(100.0 / 14))
        assertEquals("9.09", formatPercent(100.0 / 11))
        assertEquals("20", formatPercent(100.0 / 5))
        assertEquals("33.33", formatPercent(100.0 / 3))
        assertEquals("0.13", formatPercent(0.125))
    }

    @Test
    fun `시간은 초로 바꿔 소수 첫째 자리까지 버린다`() {
        assertEquals("12.3", formatSeconds(12_345))
        assertEquals("12.0", formatSeconds(12_000))
        assertEquals("14.9", formatSeconds(14_999)) // 15.0 으로 올리지 않는다
        assertEquals("0.0", formatSeconds(0))
        assertEquals("0.0", formatSeconds(-5))
        assertEquals("1,234.5", formatSeconds(1_234_567))
    }

    @Test
    fun `카탈로그의 모든 몸길이가 짧은 숫자로 보인다`() {
        TestCatalog.all.flatMap { listOfNotNull(it.lengthM, it.lengthMaxM) }.forEach { meters ->
            val text = formatMeters(meters)
            assertTrue("$meters → $text", text.matches(Regex("""\d+(\.\d)?""")))
        }
    }
}
