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
    fun `카탈로그의 모든 몸길이가 짧은 숫자로 보인다`() {
        TestCatalog.all.flatMap { listOfNotNull(it.lengthM, it.lengthMaxM) }.forEach { meters ->
            val text = formatMeters(meters)
            assertTrue("$meters → $text", text.matches(Regex("""\d+(\.\d)?""")))
        }
    }
}
