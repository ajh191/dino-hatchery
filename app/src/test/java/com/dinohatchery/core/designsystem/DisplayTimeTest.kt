package com.dinohatchery.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** 기록 요약·마지막 저장 시각 표시(D-176): 기기 시간대 기준 12시간제, 올해가 아니면 연도. */
class DisplayTimeTest {

    private val seoul = ZoneId.of("Asia/Seoul")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, seoul).toInstant().toEpochMilli()

    private val now = millis(2026, 11, 15, 12, 0)

    @Test
    fun `오후 3시 20분은 12시간제로 나눈다`() {
        assertEquals(
            DisplayTime(year = 2026, month = 11, day = 14, isPm = true, hour = 3, minute = 20, showYear = false),
            DisplayTime.of(millis(2026, 11, 14, 15, 20), now, seoul),
        )
    }

    @Test
    fun `자정은 오전 12시, 정오는 오후 12시다`() {
        val midnight = DisplayTime.of(millis(2026, 11, 14, 0, 5), now, seoul)
        val noon = DisplayTime.of(millis(2026, 11, 14, 12, 5), now, seoul)

        assertEquals(false to 12, midnight.isPm to midnight.hour)
        assertEquals(true to 12, noon.isPm to noon.hour)
    }

    @Test
    fun `올해가 아니면 연도를 보여 준다`() {
        val lastYear = DisplayTime.of(millis(2025, 12, 31, 23, 59), now, seoul)

        assertEquals(true, lastYear.showYear)
        assertEquals(2025, lastYear.year)
    }

    @Test
    fun `기기 시간대로 날짜를 나눈다`() {
        // 서울 11월 15일 오전 1시 = UTC 11월 14일 오후 4시.
        val time = millis(2026, 11, 15, 1, 0)

        assertEquals(15, DisplayTime.of(time, now, seoul).day)
        assertEquals(14, DisplayTime.of(time, now, ZoneId.of("UTC")).day)
    }
}
