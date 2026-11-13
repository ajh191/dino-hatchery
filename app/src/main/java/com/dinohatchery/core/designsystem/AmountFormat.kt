package com.dinohatchery.core.designsystem

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** 명세 8절: 숫자는 천 단위 콤마(1,000). */
fun formatAmount(amount: Long): String = String.format(Locale.KOREA, "%,d", amount)

/**
 * 공룡 몸길이(m) 숫자: 소수점 아래는 한 자리까지, 0 이면 뺀다. 8.0 → "8", 0.5 → "0.5", 1.75 → "1.8".
 * 단위·"약" 같은 글자는 strings.xml 에서 붙인다.
 */
fun formatMeters(meters: Double): String =
    // DecimalFormat 은 스레드 안전하지 않아 매번 만든다(도감 상세에서만 드물게 쓴다).
    DecimalFormat("#,##0.#", DecimalFormatSymbols(Locale.KOREA))
        .apply { roundingMode = RoundingMode.HALF_UP }
        .format(meters)

/**
 * 시간(ms) → 초 숫자, 소수 첫째 자리까지 버림: 12,345 → "12.3", 12,000 → "12.0". "초" 는 strings.xml 에서 붙인다.
 * 결정: 버림이라 제한 시간 직전에 부순 기록(14,999ms)이 "15.0" 처럼 시간 초과로 보이지 않는다.
 */
fun formatSeconds(millis: Long): String {
    val tenths = millis.coerceAtLeast(0) / MILLIS_PER_TENTH
    return String.format(Locale.KOREA, "%,d.%d", tenths / TENTHS_PER_SECOND, tenths % TENTHS_PER_SECOND)
}

private const val MILLIS_PER_TENTH = 100L
private const val TENTHS_PER_SECOND = 10L

/**
 * 확률(%) 숫자: 소수점 아래 두 자리까지, 뒤의 0 은 뺀다(반올림 HALF_UP). 100/14 → "7.14", 100/11 → "9.09", 20.0 → "20".
 * "%" 기호는 strings.xml 에서 붙인다.
 */
fun formatPercent(percent: Double): String =
    DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.KOREA))
        .apply { roundingMode = RoundingMode.HALF_UP }
        .format(percent)
