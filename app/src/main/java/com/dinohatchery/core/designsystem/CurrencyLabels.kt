package com.dinohatchery.core.designsystem

import androidx.annotation.DrawableRes
import com.dinohatchery.R
import com.dinohatchery.domain.model.Currency

/** 재화 아이콘(원본 색 유지 → tint = Color.Unspecified 로 그린다). */
@DrawableRes
fun Currency.iconRes(): Int = when (this) {
    Currency.GOLD -> R.drawable.ic_gold
    Currency.DIAMOND -> R.drawable.ic_diamond
}
