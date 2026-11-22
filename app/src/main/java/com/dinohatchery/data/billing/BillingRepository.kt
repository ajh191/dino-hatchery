package com.dinohatchery.data.billing

import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.StoreProduct
import kotlinx.coroutines.flow.Flow

/** 상품 정보 조회 결과. */
sealed interface ProductsResult {
    /** Play 가 알려 준 상품. Play Console 에 없는 ID 는 빠진다. */
    data class Loaded(val products: List<StoreProduct>) : ProductsResult

    /** 결제 서비스를 쓸 수 없다(Play 스토어 없음, 인터넷 없음, 로그인 안 됨 등). */
    data object Unavailable : ProductsResult
}

/** 결제 화면 띄우기 결과. 결제 결과 자체는 [BillingRepository.purchaseUpdates] 로 온다. */
sealed interface LaunchResult {
    /** Google Play 결제 화면이 떴다. */
    data object Started : LaunchResult

    /** 아직 소비하지 않은 같은 상품 구매가 있다 → 복구하면 된다. */
    data object AlreadyOwned : LaunchResult

    /** 결제 서비스를 쓸 수 없거나 상품을 찾지 못했다. */
    data object Unavailable : LaunchResult
}

/** 결제 화면이 닫힌 뒤(또는 보류 결제가 끝난 뒤) Play 가 알려 주는 일. */
sealed interface PurchaseUpdate {
    data class Purchases(val purchases: List<PlayPurchase>) : PurchaseUpdate

    /** 아이(또는 어른)가 결제 화면을 닫았다. 다이아는 그대로. */
    data object Canceled : PurchaseUpdate

    /** 아직 소비하지 않은 같은 상품 구매가 있다. */
    data object AlreadyOwned : PurchaseUpdate

    /** 결제 오류(네트워크·서비스 등). 다이아는 그대로. */
    data object Failed : PurchaseUpdate
}

/**
 * [FN-SHOP-004] Google Play 결제(Play Billing Library)를 앱에서 숨기는 경계.
 * 실제 구현은 [PlayBillingRepository], 디버그·테스트는 [FakeBillingRepository].
 * 다이아 지급·소비 순서 같은 규칙은 여기 없고 ProcessPurchasesUseCase 에 있다.
 */
interface BillingRepository {
    /** 구매 결과. 앱이 켜져 있는 동안 계속 흐른다(보류 결제가 끝난 것도 여기로 온다). */
    val purchaseUpdates: Flow<PurchaseUpdate>

    suspend fun queryProducts(productIds: List<String>): ProductsResult

    /** Google Play 결제 화면을 띄운다(지금 보이는 Activity 위에). */
    suspend fun launchPurchase(productId: String): LaunchResult

    /** 아직 소비하지 않은 구매(지급 전에 앱이 꺼진 구매, 보류 중인 구매). 조회에 실패하면 null. */
    suspend fun queryPurchases(): List<PlayPurchase>?

    /** 소비(consume) 처리. 성공했거나 이미 소비된 구매면 true. */
    suspend fun consume(purchaseToken: String): Boolean
}
