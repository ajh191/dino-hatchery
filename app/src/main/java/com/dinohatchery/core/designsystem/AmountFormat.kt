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
 * 확률(%) 숫자: 소수점 아래 두 자리까지, 뒤의 0 은 뺀다(반올림 HALF_UP). 100/14 → "7.14", 100/11 → "9.09", 20.0 → "20".
 * "%" 기호는 strings.xml 에서 붙인다.
 */
fun formatPercent(percent: Double): String =
    DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.KOREA))
        .apply { roundingMode = RoundingMode.HALF_UP }
        .format(percent)
