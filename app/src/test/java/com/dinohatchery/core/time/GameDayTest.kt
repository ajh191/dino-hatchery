package com.dinohatchery.core.time

import app.cash.turbine.test
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.testutil.FakeClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class GameDayTest {

    private val seoul = ZoneId.of("Asia/Seoul")

    private fun millisOf(dateTime: LocalDateTime, zone: ZoneId = seoul): Long = dateTime.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `자정 직전과 자정은 서로 다른 날이다`() {
        val midnight = millisOf(LocalDateTime.of(2026, 11, 23, 0, 0))
        assertEquals(LocalDate.of(2026, 11, 22), GameDay.dateOf(midnight - 1, seoul))
        assertEquals(LocalDate.of(2026, 11, 23), GameDay.dateOf(midnight, seoul))
    }

    @Test
    fun `날짜는 기기 시간대 기준이다`() {
        // 같은 순간이라도 서울은 다음 날, UTC 는 전날일 수 있다.
        val instant = millisOf(LocalDateTime.of(2026, 11, 23, 8, 0))
        assertEquals(LocalDate.of(2026, 11, 23), GameDay.dateOf(instant, seoul))
        assertEquals(LocalDate.of(2026, 11, 22), GameDay.dateOf(instant, ZoneId.of("America/Los_Angeles")))
    }

    @Test
    fun `날짜 키는 ISO 날짜 글자다`() {
        assertEquals("2026-11-22", GameDay.keyOf(LocalDate.of(2026, 11, 22)))
    }

    @Test
    fun `다음 자정까지 남은 시간`() {
        val clock = FakeClock(now = millisOf(LocalDateTime.of(2026, 11, 22, 23, 59, 30)))
        assertEquals(30_000L, GameDay.millisUntilNextDay(clock))
    }

    @Test
    fun `앱을 켜 둔 채 자정이 지나면 새 날짜를 내보낸다`() = runTest {
        val clock = FakeClock(now = millisOf(LocalDateTime.of(2026, 11, 22, 23, 59, 50)))
        GameDay.observeToday(clock).test {
            assertEquals(LocalDate.of(2026, 11, 22), awaitItem())
            // 자정까지 10초 → 10초 기다렸다가 다시 본다.
            clock.advance(10_000)
            testScheduler.advanceTimeBy(10_001)
            assertEquals(LocalDate.of(2026, 11, 23), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `기기 시계를 하루 넘기면 확인 간격 안에 새 날짜를 내보낸다`() = runTest {
        val clock = FakeClock(now = millisOf(LocalDateTime.of(2026, 11, 22, 10, 0)))
        GameDay.observeToday(clock).test {
            assertEquals(LocalDate.of(2026, 11, 22), awaitItem())
            clock.now += 24 * 3_600_000L // 기기 날짜를 손으로 하루 넘김(기다리는 시간은 그대로)
            testScheduler.advanceTimeBy(GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS + 1)
            assertEquals(LocalDate.of(2026, 11, 23), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `같은 날에는 다시 내보내지 않는다`() = runTest {
        val clock = FakeClock(now = millisOf(LocalDateTime.of(2026, 11, 22, 10, 0)))
        GameDay.observeToday(clock).test {
            assertEquals(LocalDate.of(2026, 11, 22), awaitItem())
            clock.advance(GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS * 3)
            testScheduler.advanceTimeBy(GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS * 3)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `같은 날짜 시드는 늘 같은 수열이다`() {
        val date = LocalDate.of(2026, 11, 22)
        val a = DailyRandom(date, salt = 1)
        val b = DailyRandom(date, salt = 1)
        assertEquals(List(20) { a.nextInt(1_000) }, List(20) { b.nextInt(1_000) })
    }

    @Test
    fun `날짜나 소금이 다르면 다른 수열이다`() {
        val date = LocalDate.of(2026, 11, 22)
        fun seq(r: DailyRandom) = List(20) { r.nextInt(1_000_000) }
        assertNotEquals(seq(DailyRandom(date, 1)), seq(DailyRandom(date.plusDays(1), 1)))
        assertNotEquals(seq(DailyRandom(date, 1)), seq(DailyRandom(date, 2)))
    }

    @Test
    fun `섞기는 같은 원소를 순서만 바꾼다`() {
        val items = (1..30).toList()
        val shuffled = DailyRandom(42).shuffled(items)
        assertEquals(items, shuffled.sorted())
    }

    @Test
    fun `nextInt 는 범위 안의 값만 낸다`() {
        val r = DailyRandom(7)
        repeat(1_000) { assert(r.nextInt(3) in 0..2) }
    }
}
