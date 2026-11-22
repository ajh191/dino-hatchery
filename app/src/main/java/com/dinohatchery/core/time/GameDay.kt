package com.dinohatchery.core.time

import com.dinohatchery.core.config.GameConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min

/**
 * 명세 13절 "기기 로컬 자정에 초기화" 의 날짜 계산 (순수 Kotlin, Clock 기준).
 *
 * 결정(D-232):
 * - 날짜 키는 ISO 날짜 글자("2026-11-22")다 → DB·클라우드에서 읽기 쉽고, 글자 순서 = 날짜 순서.
 * - 하루 = [Clock.zoneId] 시간대의 00:00:00.000 ~ 다음 날 00:00 직전.
 */
object GameDay {

    fun dateOf(millis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun today(clock: Clock): LocalDate = dateOf(clock.nowMillis(), clock.zoneId())

    fun keyOf(date: LocalDate): String = date.toString()

    fun todayKey(clock: Clock): String = keyOf(today(clock))

    /** 그날 자정(00:00)의 epoch millis. */
    fun startOfDayMillis(date: LocalDate, zone: ZoneId): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

    /** 지금부터 다음 자정까지 남은 시간(ms, 1 이상). */
    fun millisUntilNextDay(clock: Clock): Long {
        val zone = clock.zoneId()
        val now = clock.nowMillis()
        return (startOfDayMillis(dateOf(now, zone).plusDays(1), zone) - now).coerceAtLeast(1)
    }

    /**
     * 오늘 날짜. 구독하는 동안 자정이 지나거나 기기 시계가 바뀌면 새 날짜를 내보낸다(같은 날짜는 다시 내보내지 않는다).
     * 자정까지 남은 시간과 [GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS] 중 짧은 쪽을 기다렸다가 다시 본다
     * → 앱을 켜 둔 채 자정이 지나도, 기기 날짜를 손으로 넘겨도 퀴즈·미션이 새로 바뀐다.
     */
    fun observeToday(clock: Clock): Flow<LocalDate> = flow {
        while (true) {
            emit(today(clock))
            delay(min(millisUntilNextDay(clock), GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS))
        }
    }.distinctUntilChanged()
}

/**
 * 날짜를 시드로 쓰는 난수 (FN-ECON-001·002: 같은 날에는 앱을 다시 켜도 같은 문제·미션).
 *
 * 결정(D-232): kotlin.random.Random(seed) 는 "같은 Kotlin 버전 안에서만" 같은 수열을 약속한다 → 앱을 업데이트한 날
 * 문제가 바뀔 수 있다. 그래서 알고리즘(SplitMix64)과 nextInt·shuffled 를 여기 직접 둔다(어느 버전에서나 같은 수열).
 */
class DailyRandom(seed: Long) {
    private var state = seed

    /** 날짜 + 용도별 소금(퀴즈·미션이 같은 날 같은 수열을 쓰지 않게). */
    constructor(date: LocalDate, salt: Long) : this(date.toEpochDay() * SEED_MULTIPLIER + salt)

    private fun nextLong(): Long {
        state += GOLDEN_GAMMA
        var z = state
        z = (z xor (z ushr 30)) * MIX_1
        z = (z xor (z ushr 27)) * MIX_2
        return z xor (z ushr 31)
    }

    /** 0 until [bound]. */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound 는 1 이상이어야 해요: $bound" }
        return ((nextLong() ushr 1) % bound).toInt()
    }

    /** Fisher–Yates 로 섞은 새 리스트. */
    fun <T> shuffled(items: List<T>): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }

    private companion object {
        val GOLDEN_GAMMA = 0x9E3779B97F4A7C15uL.toLong()
        val MIX_1 = 0xBF58476D1CE4E5B9uL.toLong()
        val MIX_2 = 0x94D049BB133111EBuL.toLong()

        /** 날짜(epochDay)마다 시드가 크게 떨어지게. */
        const val SEED_MULTIPLIER = 1_000_003L
    }
}
