package com.dinohatchery.domain.model

/**
 * 사용자의 재화 보유량 (명세 6절 WalletEntity 의 도메인 모델).
 *
 * FN-SHOP-004: 다이아는 무료([freeDiamond]: 신규 지급·퀴즈·미션·보상)와 유료([paidDiamond]: Google Play 결제)로 나눠 기록한다
 * (환불·청약철회 대응). 화면에는 합계 [diamond] 만 보여 주고, 쓸 때는 무료 다이아부터 차감한다([DiamondSpending]).
 */
data class Wallet(
    val gold: Long = 0,
    val freeDiamond: Long = 0,
    val paidDiamond: Long = 0,
) {
    /** 화면에 보이는 다이아 = 무료 + 유료. */
    val diamond: Long get() = freeDiamond + paidDiamond

    fun balanceOf(currency: Currency): Long = when (currency) {
        Currency.GOLD -> gold
        Currency.DIAMOND -> diamond
    }

    fun canAfford(price: CurrencyAmount): Boolean = balanceOf(price.currency) >= price.amount

    /** 사려면 더 있어야 하는 양. 살 수 있으면 0. */
    fun shortfallFor(price: CurrencyAmount): Long = (price.amount - balanceOf(price.currency)).coerceAtLeast(0)
}

/** 다이아를 쓸 때 무료·유료에서 각각 빠지는 양. */
data class DiamondSplit(val fromFree: Long, val fromPaid: Long)

/**
 * FN-SHOP-004 다이아 차감 순서 (순수 Kotlin). 무료 다이아부터 쓰고, 모자란 만큼만 유료 다이아에서 뺀다.
 * Room 의 조건부 UPDATE(WalletDao.spendDiamond)도 같은 규칙이다.
 */
object DiamondSpending {
    /** @return 잔액이 모자라면 null(아무것도 빼지 않는다). */
    fun split(freeDiamond: Long, paidDiamond: Long, amount: Long): DiamondSplit? {
        require(amount >= 0) { "다이아 양은 음수일 수 없어요: $amount" }
        if (freeDiamond + paidDiamond < amount) return null
        val fromFree = minOf(freeDiamond, amount)
        return DiamondSplit(fromFree = fromFree, fromPaid = amount - fromFree)
    }

    fun spend(wallet: Wallet, amount: Long): Wallet? = split(wallet.freeDiamond, wallet.paidDiamond, amount)?.let {
        wallet.copy(freeDiamond = wallet.freeDiamond - it.fromFree, paidDiamond = wallet.paidDiamond - it.fromPaid)
    }
}
