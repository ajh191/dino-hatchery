package com.dinohatchery.domain.model

/** 알 상자 구매 결과 (FN-SHOP-001). */
sealed interface BuyEggResult {
    /** 재화를 내고 [egg] 를 인벤토리에 받았다. */
    data class Purchased(val egg: Egg, val price: CurrencyAmount) : BuyEggResult

    /** 재화가 모자라서 아무것도 바뀌지 않았다. [shortfall] = 더 있어야 하는 양. */
    data class NotEnough(val price: CurrencyAmount, val shortfall: Long) : BuyEggResult
}
