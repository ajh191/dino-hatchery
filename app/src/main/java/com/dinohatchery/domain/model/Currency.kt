package com.dinohatchery.domain.model

/**
 * 게임 내 재화. 다이아는 무료·유료로 나눠 기록하지만(Wallet) 가격·보상은 다이아 하나로 다룬다.
 * 보상으로 받는 다이아는 늘 무료 다이아다. 유료 다이아는 Google Play 결제로만 늘어난다(FN-SHOP-004).
 */
enum class Currency { GOLD, DIAMOND }

/** 특정 재화의 양. 가격·보상 정의에 공통으로 쓴다. */
data class CurrencyAmount(val currency: Currency, val amount: Long) {
    init {
        require(amount >= 0) { "재화 양은 음수일 수 없어요: $amount" }
    }
}
