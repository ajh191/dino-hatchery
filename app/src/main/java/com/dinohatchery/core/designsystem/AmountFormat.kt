package com.dinohatchery.core.designsystem

import java.util.Locale

/** 명세 8절: 숫자는 천 단위 콤마(1,000). */
fun formatAmount(amount: Long): String = String.format(Locale.KOREA, "%,d", amount)
