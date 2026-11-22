package com.dinohatchery.domain.model

/**
 * [FN-SHOP-004] 유료 다이아 상품 하나(소모성). 상품 구성은 GameConfig.PaidDiamond.PRODUCTS.
 * @param productId Play Console 에 등록한 상품 ID(예: "dia_small").
 */
data class DiamondProduct(val productId: String, val diamonds: Long)

/**
 * Google Play 가 알려 준 상품 정보. 가격은 반드시 Play 가 준 글자([formattedPrice], 예: "₩1,200")를 그대로 쓴다
 * (명세: 가격 하드코딩 금지).
 */
data class StoreProduct(val productId: String, val formattedPrice: String)

/** 상점 다이아 칸의 상품 한 줄 = 앱의 상품 구성 + Play 가격. */
data class DiamondOffer(val product: DiamondProduct, val formattedPrice: String) {
    val productId: String get() = product.productId
    val diamonds: Long get() = product.diamonds
}

/** Google Play 구매의 상태(Purchase.PurchaseState). */
enum class PlayPurchaseState { PURCHASED, PENDING, UNSPECIFIED }

/**
 * Google Play 구매 한 건(Billing 라이브러리의 Purchase 를 앱 모델로 옮긴 것).
 * @param originalJson·signature 서명 검증·서버 검증용 원본.
 */
data class PlayPurchase(
    val purchaseToken: String,
    val productIds: List<String>,
    val state: PlayPurchaseState,
    val quantity: Int = 1,
    val purchaseTime: Long = 0,
    val orderId: String? = null,
    val originalJson: String = "",
    val signature: String = "",
)

/**
 * 앱에 기록한 구매 (명세 6절 PurchaseEntity). purchaseToken 하나당 한 행 → 다이아는 한 번만 준다.
 * - PENDING: 결제를 확인하는 중(보류). 다이아를 주지 않았다.
 * - GRANTED: 다이아를 줬다. Google Play 에 "소비" 를 알리기 전.
 * - CONSUMED: 소비까지 끝났다(Play 가 이 구매를 다시 알려 주지 않는다).
 * 결정(D-029 규칙): 이름으로 저장하므로 상수 이름은 바꾸지 않는다.
 */
enum class PurchaseRecordState { PENDING, GRANTED, CONSUMED }

data class PurchaseRecord(
    val purchaseToken: String,
    val productId: String,
    val diamonds: Long,
    val purchasedAt: Long,
    val state: PurchaseRecordState,
)

/** 구매 한 건을 처리한 결과. */
sealed interface PurchaseOutcome {
    val purchaseToken: String

    /** 이번에 처음으로 다이아를 줬다. */
    data class Granted(override val purchaseToken: String, val productId: String, val diamonds: Long) : PurchaseOutcome

    /** 결제를 확인하는 중이라 아직 주지 않았다(PENDING). */
    data class Pending(override val purchaseToken: String, val productId: String, val diamonds: Long) : PurchaseOutcome

    /** 이미 준 구매(같은 purchaseToken 이 다시 왔다). 다이아는 그대로. */
    data class AlreadyGranted(override val purchaseToken: String) : PurchaseOutcome

    /** 검증에 실패했다(모르는 상품, 서명 불일치 등). 다이아는 주지 않는다. */
    data class Rejected(override val purchaseToken: String, val reason: String) : PurchaseOutcome
}
