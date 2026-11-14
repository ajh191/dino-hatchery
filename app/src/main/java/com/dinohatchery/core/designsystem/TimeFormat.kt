package com.dinohatchery.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dinohatchery.R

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
