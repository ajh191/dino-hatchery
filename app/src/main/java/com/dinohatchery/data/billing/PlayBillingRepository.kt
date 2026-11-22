package com.dinohatchery.data.billing

import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.PlayPurchaseState
import com.dinohatchery.domain.model.StoreProduct
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * [FN-SHOP-004] Google Play Billing Library 로 소모성 상품(다이아)을 판다.
 *
 * - 연결은 처음 필요할 때 맺고, 끊기면 라이브러리가 다시 붙는다(enableAutoServiceReconnection).
 * - 보류(PENDING) 결제를 받도록 켠다(enablePendingPurchases) → 보류는 지급하지 않고, 끝나면 onPurchasesUpdated 로 다시 온다.
 * - 결정(D-238): 모든 호출은 [GameConfig.PaidDiamond.BILLING_TIMEOUT_MILLIS] 안에 끝나지 않으면 "쓸 수 없음" 으로 본다
 *   → 상점이 오래 멈춰 있지 않는다.
 */
@Singleton
class PlayBillingRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val activityHolder: CurrentActivityHolder,
) : BillingRepository, PurchasesUpdatedListener {

    private val updates = MutableSharedFlow<PurchaseUpdate>(
        extraBufferCapacity = BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val purchaseUpdates: Flow<PurchaseUpdate> = updates.asSharedFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private val connectMutex = Mutex()
    private val details = ConcurrentHashMap<String, ProductDetails>()

    override suspend fun queryProducts(productIds: List<String>): ProductsResult {
        if (!ensureConnected()) return ProductsResult.Unavailable
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                productIds.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                },
            )
            .build()
        val result = guarded { client.queryProductDetails(params) } ?: return ProductsResult.Unavailable
        if (!result.billingResult.isOk) return ProductsResult.Unavailable
        val list = result.productDetailsList.orEmpty()
        list.forEach { details[it.productId] = it }
        return ProductsResult.Loaded(
            list.mapNotNull { d -> d.oneTimePurchaseOfferDetails?.formattedPrice?.let { StoreProduct(d.productId, it) } },
        )
    }

    override suspend fun launchPurchase(productId: String): LaunchResult {
        if (!ensureConnected()) return LaunchResult.Unavailable
        val product = details[productId]
            ?: run { queryProducts(listOf(productId)); details[productId] }
            ?: return LaunchResult.Unavailable
        val activity = activityHolder.activity ?: return LaunchResult.Unavailable
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(product)
            .apply { product.oneTimePurchaseOfferDetails?.offerToken?.let(::setOfferToken) }
            .build()
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(productParams)).build()
        val result = guarded { withContext(Dispatchers.Main) { client.launchBillingFlow(activity, params) } }
            ?: return LaunchResult.Unavailable
        return when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> LaunchResult.Started
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> LaunchResult.AlreadyOwned
            else -> LaunchResult.Unavailable
        }
    }

    override suspend fun queryPurchases(): List<PlayPurchase>? {
        if (!ensureConnected()) return null
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        val result = guarded { client.queryPurchasesAsync(params) } ?: return null
        if (!result.billingResult.isOk) return null
        return result.purchasesList.map { it.toPlayPurchase() }
    }

    override suspend fun consume(purchaseToken: String): Boolean {
        if (!ensureConnected()) return false
        val params = ConsumeParams.newBuilder().setPurchaseToken(purchaseToken).build()
        val result = guarded { client.consumePurchase(params) } ?: return false
        // ITEM_NOT_OWNED = 이미 소비됐다(이전 실행에서 소비 응답만 못 받은 경우) → 더 할 일이 없다.
        return result.billingResult.isOk ||
            result.billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_NOT_OWNED
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        val update = when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> PurchaseUpdate.Purchases(purchases.orEmpty().map { it.toPlayPurchase() })
            BillingClient.BillingResponseCode.USER_CANCELED -> PurchaseUpdate.Canceled
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> PurchaseUpdate.AlreadyOwned
            else -> PurchaseUpdate.Failed
        }
        updates.tryEmit(update)
    }

    private suspend fun ensureConnected(): Boolean = connectMutex.withLock {
        if (client.isReady) return@withLock true
        withTimeoutOrNull(GameConfig.PaidDiamond.BILLING_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { cont ->
                client.startConnection(
                    object : BillingClientStateListener {
                        override fun onBillingSetupFinished(result: BillingResult) {
                            if (cont.isActive) cont.resume(result.isOk)
                        }

                        override fun onBillingServiceDisconnected() {
                            if (cont.isActive) cont.resume(false)
                        }
                    },
                )
            }
        } ?: false
    }

    /** 결제 서비스 오류(예외)·시간 초과로 앱이 멈추지 않게 한다. */
    private suspend fun <T> guarded(block: suspend () -> T): T? = try {
        withTimeoutOrNull(GameConfig.PaidDiamond.BILLING_TIMEOUT_MILLIS) { block() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private val BillingResult.isOk: Boolean get() = responseCode == BillingClient.BillingResponseCode.OK

    private fun Purchase.toPlayPurchase() = PlayPurchase(
        purchaseToken = purchaseToken,
        productIds = products,
        state = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> PlayPurchaseState.PURCHASED
            Purchase.PurchaseState.PENDING -> PlayPurchaseState.PENDING
            else -> PlayPurchaseState.UNSPECIFIED
        },
        quantity = quantity,
        purchaseTime = purchaseTime,
        orderId = orderId,
        originalJson = originalJson,
        signature = signature,
    )

    private companion object {
        const val BUFFER = 16
    }
}
