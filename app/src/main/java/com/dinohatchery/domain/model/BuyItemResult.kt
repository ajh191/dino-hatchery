package com.dinohatchery.domain.model

/** 가속 아이템 구매 결과 (4.1.2). */
sealed interface BuyItemResult {
    /** 재화를 내고 [type] 을 1개 받았다. */
    data class Purchased(val type: ItemType, val price: CurrencyAmount) : BuyItemResult

    /** 재화가 모자라서 아무것도 바뀌지 않았다. [shortfall] = 더 있어야 하는 양. */
    data class NotEnough(val price: CurrencyAmount, val shortfall: Long) : BuyItemResult
}
