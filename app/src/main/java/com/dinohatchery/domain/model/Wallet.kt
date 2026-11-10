package com.dinohatchery.domain.model

/** 사용자의 재화 보유량 (명세 6절 WalletEntity 의 도메인 모델). */
data class Wallet(
    val gold: Long = 0,
    val diamond: Long = 0,
) {
    fun balanceOf(currency: Currency): Long = when (currency) {
        Currency.GOLD -> gold
        Currency.DIAMOND -> diamond
    }

    fun canAfford(price: CurrencyAmount): Boolean = balanceOf(price.currency) >= price.amount

    /** 사려면 더 있어야 하는 양. 살 수 있으면 0. */
    fun shortfallFor(price: CurrencyAmount): Long = (price.amount - balanceOf(price.currency)).coerceAtLeast(0)
}
