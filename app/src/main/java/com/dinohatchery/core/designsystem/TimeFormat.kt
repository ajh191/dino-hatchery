package com.dinohatchery.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dinohatchery.R
import java.time.Instant
import java.time.ZoneId

/**
 * 남은 시간 표시용으로 나눈 값. 화면은 [hours] 가 있으면 "3시간 12분", 없으면 "12분 30초" / "30초" 로 보여 준다.
 *
 * 결정(D-159): 올림한다 → 끝나기 전에는 "0초" 가 보이지 않고, 끝나는 순간 [보상 받기] 로 바뀐다.
 * 1시간 이상이면 분 단위까지(분을 올림: 3시간 59분 30초 → "4시간"), 1시간 밑이면 초 단위까지 보여 준다.
 */
data class RemainingTime(val hours: Long, val minutes: Long, val seconds: Long) {
    companion object {
        private const val MILLIS_PER_SECOND = 1_000L
        private const val SECONDS_PER_MINUTE = 60L
        private const val MINUTES_PER_HOUR = 60L
        private const val SECONDS_PER_HOUR = SECONDS_PER_MINUTE * MINUTES_PER_HOUR

        fun of(millis: Long): RemainingTime {
            val totalSeconds = ceilDiv(millis.coerceAtLeast(0), MILLIS_PER_SECOND)
            return if (totalSeconds >= SECONDS_PER_HOUR) {
                val totalMinutes = ceilDiv(totalSeconds, SECONDS_PER_MINUTE)
                RemainingTime(hours = totalMinutes / MINUTES_PER_HOUR, minutes = totalMinutes % MINUTES_PER_HOUR, seconds = 0)
            } else {
                RemainingTime(hours = 0, minutes = totalSeconds / SECONDS_PER_MINUTE, seconds = totalSeconds % SECONDS_PER_MINUTE)
            }
        }

        private fun ceilDiv(a: Long, b: Long): Long = (a + b - 1) / b
    }
}

/** "3시간 12분", "4시간", "12분 30초", "12분", "30초". */
@Composable
fun remainingTimeText(millis: Long): String {
    val t = RemainingTime.of(millis)
    return when {
        t.hours > 0 && t.minutes > 0 ->
            stringResource(R.string.time_hours_minutes, formatAmount(t.hours), formatAmount(t.minutes))
        t.hours > 0 -> stringResource(R.string.time_hours, formatAmount(t.hours))
        t.minutes > 0 && t.seconds > 0 ->
            stringResource(R.string.time_minutes_seconds, formatAmount(t.minutes), formatAmount(t.seconds))
        t.minutes > 0 -> stringResource(R.string.time_minutes, formatAmount(t.minutes))
        else -> stringResource(R.string.time_seconds, formatAmount(t.seconds))
    }
}

/**
 * 날짜·시각 표시용으로 나눈 값 (기록 요약의 "마지막으로 논 때", 5.2 "마지막 저장").
 * 결정(D-176): 아이가 읽기 쉬운 "11월 14일 오후 3시 20분" 꼴. 올해가 아니면 앞에 연도를 붙인다. 시간대는 기기 시간대(Clock.zoneId).
 */
data class DisplayTime(
    val year: Int,
    val month: Int,
    val day: Int,
    val isPm: Boolean,
    /** 12시간제: 1~12. */
    val hour: Int,
    val minute: Int,
    val showYear: Boolean,
) {
    companion object {
        private const val HOURS_PER_HALF_DAY = 12

        fun of(epochMillis: Long, nowMillis: Long, zone: ZoneId): DisplayTime {
            val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
            val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val hour12 = (time.hour % HOURS_PER_HALF_DAY).let { if (it == 0) HOURS_PER_HALF_DAY else it }
            return DisplayTime(
                year = time.year,
                month = time.monthValue,
                day = time.dayOfMonth,
                isPm = time.hour >= HOURS_PER_HALF_DAY,
                hour = hour12,
                minute = time.minute,
                showYear = time.year != now.year,
            )
        }
    }
}

/** "11월 14일 오후 3시 20분", 올해가 아니면 "2025년 11월 14일 오후 3시 20분". */
@Composable
fun displayTimeText(time: DisplayTime): String =
    stringResource(R.string.time_date_time, displayDateText(time), displayClockText(time))

/** "11월 14일" / "2025년 11월 14일". */
@Composable
fun displayDateText(time: DisplayTime): String =
    if (time.showYear) {
        stringResource(R.string.time_date_with_year, time.year.toString(), time.month.toString(), time.day.toString())
    } else {
        stringResource(R.string.time_date, time.month.toString(), time.day.toString())
    }

/** "오후 3시 20분". */
@Composable
fun displayClockText(time: DisplayTime): String = stringResource(
    R.string.time_clock,
    stringResource(if (time.isPm) R.string.time_pm else R.string.time_am),
    time.hour.toString(),
    time.minute.toString(),
)
