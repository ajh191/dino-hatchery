package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.billing.BillingRepository
import com.dinohatchery.data.billing.ProductsResult
import com.dinohatchery.data.billing.PurchaseVerification
import com.dinohatchery.data.billing.PurchaseVerifier
import com.dinohatchery.data.repository.PurchaseRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.data.sync.CloudSaveRequester
import com.dinohatchery.domain.model.DiamondOffer
import com.dinohatchery.domain.model.DiamondProduct
import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.PlayPurchaseState
import com.dinohatchery.domain.model.PurchaseOutcome
import com.dinohatchery.domain.model.PurchaseRecord
import com.dinohatchery.domain.model.PurchaseRecordState
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [FN-SHOP-004] 상점 다이아 칸의 상품 목록 = 앱의 상품 구성(GameConfig) + Google Play 가 알려 준 가격.
 * Play 에 없는 상품은 빼고(가격을 지어내지 않는다), 순서는 GameConfig 순서. 결제를 쓸 수 없으면 null.
 */
class LoadDiamondOffersUseCase @Inject constructor(
    private val billing: BillingRepository,
) {
    suspend operator fun invoke(): List<DiamondOffer>? {
        val products = GameConfig.PaidDiamond.PRODUCTS
        return when (val result = billing.queryProducts(products.map { it.productId })) {
            ProductsResult.Unavailable -> null
            is ProductsResult.Loaded -> {
                val prices = result.products.associate { it.productId to it.formattedPrice }
                products.mapNotNull { product -> prices[product.productId]?.let { DiamondOffer(product, it) } }
            }
        }
    }
}

/**
 * [FN-SHOP-004] Google Play 구매를 처리한다: 검증 → (한 트랜잭션) 기록 + 유료 다이아 지급 → 소비(consume).
 *
 * - purchaseToken 하나당 한 번만 준다: PurchaseEntity 가 키이고, "처음 보는 구매·보류였던 구매" 일 때만 GRANTED 로 바뀐다.
 *   같은 구매가 두 번 와도(결제 알림 + 복구 조회, 다른 기기에서 받은 기록) 두 번째는 [PurchaseOutcome.AlreadyGranted].
 * - 지급과 기록은 한 트랜잭션 → 지급만 되고 기록이 없거나 그 반대가 없다.
 * - 소비는 지급 뒤에 한다. 결제 직후 앱이 꺼져서 소비를 못 했으면 다음 실행의 복구(queryPurchases)가 다시 가져오고,
 *   이미 GRANTED 라 다시 주지 않고 소비만 한다. 소비 전에 꺼지지 않게 지급을 먼저 끝내는 것이 핵심이다.
 * - 보류(PENDING)는 기록만 하고 주지 않는다. 결제가 끝나면 Play 가 PURCHASED 로 다시 알려 준다.
 * - 검증 실패는 기록하지 않고 주지도, 소비하지도 않는다(Play 가 3일 뒤 자동 환불한다).
 * - 처음 다이아를 줬으면 로그인 사용자는 바로 클라우드에 올린다.
 *
 * 결정(D-238): 결제 알림과 복구가 동시에 와도 한 건씩 처리하도록 앱 하나에 하나(@Singleton) + [mutex].
 */
@Singleton
class ProcessPurchasesUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val purchaseRepository: PurchaseRepository,
    private val walletRepository: WalletRepository,
    private val verifier: PurchaseVerifier,
    private val billing: BillingRepository,
    private val cloudSave: CloudSaveRequester,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(purchases: List<PlayPurchase>): List<PurchaseOutcome> = mutex.withLock {
        val outcomes = purchases.map { process(it) }
        if (outcomes.any { it is PurchaseOutcome.Granted }) cloudSave.requestSave()
        outcomes
    }

    /**
     * 복구 조회 결과에 없는 보류 기록을 지운다. 어른이 보류 결제를 거절했거나 취소되면 Play 가 더 이상 알려 주지 않으므로
     * "결제를 확인하고 있어요" 안내가 계속 남지 않게 한다. 다이아는 원래 주지 않았으므로 바뀌지 않는다.
     */
    suspend fun forgetMissingPending(current: List<PlayPurchase>) = mutex.withLock {
        val stillPending = current.filter { it.state == PlayPurchaseState.PENDING }.mapTo(mutableSetOf()) { it.purchaseToken }
        transactionRunner { purchaseRepository.forgetPendingExcept(stillPending) }
    }

    private suspend fun process(purchase: PlayPurchase): PurchaseOutcome {
        val token = purchase.purchaseToken
        return when (purchase.state) {
            PlayPurchaseState.PENDING -> recordPending(purchase)
            PlayPurchaseState.UNSPECIFIED -> PurchaseOutcome.Rejected(token, "상태를 알 수 없어요")
            PlayPurchaseState.PURCHASED -> {
                val existing = purchaseRepository.get(token)
                when (existing?.state) {
                    PurchaseRecordState.CONSUMED -> PurchaseOutcome.AlreadyGranted(token)
                    // 줬지만 소비를 못 했다(소비 전에 앱이 꺼짐) → 다시 주지 않고 소비만.
                    PurchaseRecordState.GRANTED -> {
                        consume(token)
                        PurchaseOutcome.AlreadyGranted(token)
                    }
                    PurchaseRecordState.PENDING, null -> grant(purchase)
                }
            }
        }
    }

    private suspend fun grant(purchase: PlayPurchase): PurchaseOutcome {
        val token = purchase.purchaseToken
        val product = when (val verification = verifier.verify(purchase)) {
            is PurchaseVerification.Valid -> verification.product
            is PurchaseVerification.Invalid -> return PurchaseOutcome.Rejected(token, verification.reason)
            PurchaseVerification.RetryLater -> return PurchaseOutcome.Rejected(token, "지금은 확인할 수 없어요")
        }
        val granted = transactionRunner {
            val first = purchaseRepository.markGranted(record(purchase, product, PurchaseRecordState.GRANTED))
            if (first) walletRepository.earnPaidDiamond(product.diamonds)
            first
        }
        consume(token)
        return if (granted) {
            PurchaseOutcome.Granted(token, product.productId, product.diamonds)
        } else {
            PurchaseOutcome.AlreadyGranted(token)
        }
    }

    private suspend fun recordPending(purchase: PlayPurchase): PurchaseOutcome {
        val token = purchase.purchaseToken
        val product = purchase.productIds.singleOrNull()?.let(GameConfig.PaidDiamond::product)
            ?: return PurchaseOutcome.Rejected(token, "모르는 상품이에요")
        transactionRunner { purchaseRepository.recordPending(record(purchase, product, PurchaseRecordState.PENDING)) }
        return PurchaseOutcome.Pending(token, product.productId, product.diamonds)
    }

    /** 소비에 실패해도(인터넷 끊김) 다음 복구 때 다시 한다. 다이아는 이미 줬으므로 아이에게는 성공이다. */
    private suspend fun consume(token: String) {
        if (billing.consume(token)) transactionRunner { purchaseRepository.markConsumed(token) }
    }

    private fun record(purchase: PlayPurchase, product: DiamondProduct, state: PurchaseRecordState) = PurchaseRecord(
        purchaseToken = purchase.purchaseToken,
        productId = product.productId,
        diamonds = product.diamonds,
        purchasedAt = purchase.purchaseTime.takeIf { it > 0 } ?: clock.nowMillis(),
        state = state,
    )
}
