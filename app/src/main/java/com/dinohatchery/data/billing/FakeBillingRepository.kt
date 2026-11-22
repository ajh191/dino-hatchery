package com.dinohatchery.data.billing

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.PlayPurchaseState
import com.dinohatchery.domain.model.StoreProduct
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.atomic.AtomicInteger

/**
 * [FN-SHOP-004] 진짜 돈 없이 결제 흐름을 시험하는 가짜 Google Play (디버그 빌드의 디버그 메뉴 · 단위 테스트 전용).
 * 릴리스 빌드에서는 쓰지 않는다(BillingBindings, release 소스 세트).
 *
 * [mode] 로 다음 결제의 결과를 정한다. 소비하지 않은 구매는 [owned] 에 남아 [queryPurchases] 로 다시 나온다(복구 시험).
 * 결정(D-238): 가짜 가격은 실제처럼 보이지만 "(시험)" 을 붙인다 → 디버그 화면에서 진짜 결제와 헷갈리지 않는다.
 */
class FakeBillingRepository(
    private val prices: Map<String, String> = DEFAULT_PRICES,
) : BillingRepository {

    enum class Mode { SUCCESS, PENDING, CANCEL, FAIL, UNAVAILABLE }

    @Volatile
    var mode: Mode = Mode.SUCCESS

    private val nextToken = AtomicInteger(1)
    private val _owned = mutableListOf<PlayPurchase>()

    /** 아직 소비하지 않은 구매. */
    val owned: List<PlayPurchase> get() = synchronized(_owned) { _owned.toList() }

    /** 소비한 purchaseToken 순서대로(테스트 확인용). */
    val consumedTokens = mutableListOf<String>()

    /** true 면 소비가 실패한다(지급 뒤 소비 전에 앱이 꺼진 것과 같다). */
    @Volatile
    var failConsume: Boolean = false

    private val updates = MutableSharedFlow<PurchaseUpdate>(
        extraBufferCapacity = BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val purchaseUpdates: Flow<PurchaseUpdate> = updates.asSharedFlow()

    override suspend fun queryProducts(productIds: List<String>): ProductsResult =
        if (mode == Mode.UNAVAILABLE) {
            ProductsResult.Unavailable
        } else {
            ProductsResult.Loaded(productIds.mapNotNull { id -> prices[id]?.let { StoreProduct(id, it) } })
        }

    override suspend fun launchPurchase(productId: String): LaunchResult {
        if (mode == Mode.UNAVAILABLE || productId !in prices) return LaunchResult.Unavailable
        if (owned.any { productId in it.productIds && it.state == PlayPurchaseState.PURCHASED }) return LaunchResult.AlreadyOwned
        when (mode) {
            Mode.SUCCESS -> deliver(newPurchase(productId, PlayPurchaseState.PURCHASED))
            Mode.PENDING -> deliver(newPurchase(productId, PlayPurchaseState.PENDING))
            Mode.CANCEL -> updates.tryEmit(PurchaseUpdate.Canceled)
            Mode.FAIL -> updates.tryEmit(PurchaseUpdate.Failed)
            Mode.UNAVAILABLE -> Unit
        }
        return LaunchResult.Started
    }

    override suspend fun queryPurchases(): List<PlayPurchase>? = if (mode == Mode.UNAVAILABLE) null else owned

    override suspend fun consume(purchaseToken: String): Boolean {
        if (failConsume) return false
        synchronized(_owned) { _owned.removeAll { it.purchaseToken == purchaseToken } }
        consumedTokens += purchaseToken
        return true
    }

    /** 보류 중인 결제를 모두 "결제 완료" 로 바꾸고 알린다(어른이 승인한 것과 같다). */
    fun completePending() {
        val completed = synchronized(_owned) {
            val pending = _owned.filter { it.state == PlayPurchaseState.PENDING }
            _owned.removeAll(pending)
            pending.map { it.copy(state = PlayPurchaseState.PURCHASED) }.also { _owned.addAll(it) }
        }
        if (completed.isNotEmpty()) updates.tryEmit(PurchaseUpdate.Purchases(completed))
    }

    /** 같은 구매를 한 번 더 알린다(중복 알림 시험). */
    fun redeliver(purchase: PlayPurchase) {
        updates.tryEmit(PurchaseUpdate.Purchases(listOf(purchase)))
    }

    /** 구매를 만들어 소비하지 않은 목록에만 넣는다(알리지 않음 = 결제 직후 앱이 꺼진 것과 같다). */
    fun addUnnotified(productId: String, state: PlayPurchaseState = PlayPurchaseState.PURCHASED): PlayPurchase =
        newPurchase(productId, state)

    private fun newPurchase(productId: String, state: PlayPurchaseState): PlayPurchase {
        val purchase = PlayPurchase(
            purchaseToken = "fake-token-${nextToken.getAndIncrement()}",
            productIds = listOf(productId),
            state = state,
        )
        synchronized(_owned) { _owned += purchase }
        return purchase
    }

    private fun deliver(purchase: PlayPurchase) {
        updates.tryEmit(PurchaseUpdate.Purchases(listOf(purchase)))
    }

    companion object {
        private const val BUFFER = 16

        /** 명세의 초기 제안 가격. 진짜 가격은 Play Console 이 정한다. */
        val DEFAULT_PRICES: Map<String, String> = GameConfig.PaidDiamond.PRODUCTS.associate { product ->
            product.productId to when (product.productId) {
                "dia_small" -> "₩1,200 (시험)"
                "dia_medium" -> "₩5,900 (시험)"
                else -> "₩12,000 (시험)"
            }
        }
    }
}
