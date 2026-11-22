package com.dinohatchery.domain.model

/** 게임 내 재화. 실제 돈 결제(IAP)는 범위 밖(명세 9절). */
enum class Currency { GOLD, DIAMOND }

/** 특정 재화의 양. 가격·보상 정의에 공통으로 쓴다. */
data class CurrencyAmount(val currency: Currency, val amount: Long) {
    init {
        require(amount >= 0) { "재화 양은 음수일 수 없어요: $amount" }
    }
}
