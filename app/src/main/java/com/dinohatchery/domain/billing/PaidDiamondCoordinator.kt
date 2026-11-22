package com.dinohatchery.domain.billing

import com.dinohatchery.data.billing.BillingRepository
import com.dinohatchery.data.billing.LaunchResult
import com.dinohatchery.data.billing.PurchaseUpdate
import com.dinohatchery.domain.model.PurchaseOutcome
import com.dinohatchery.domain.usecase.ProcessPurchasesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** 상점 화면에 알려 줄 결제 소식. */
sealed interface PaidDiamondEvent {
    /** 다이아를 받았다. [recovered] 면 지난번에 못 받은 구매를 지금 받은 것. */
    data class Granted(val productId: String, val diamonds: Long, val recovered: Boolean) : PaidDiamondEvent

    /** 결제를 확인하는 중(보류). 끝나면 [Granted] 가 온다. */
    data class Pending(val productId: String, val diamonds: Long) : PaidDiamondEvent

    /** 결제 화면을 닫았다. */
    data object Canceled : PaidDiamondEvent

    /** 결제를 할 수 없었다(서비스·네트워크 오류, 상품 없음). */
    data object Failed : PaidDiamondEvent
}

/**
 * [FN-SHOP-004] 앱 하나에 하나: Google Play 결제 알림을 듣고([ProcessPurchasesUseCase] 로 지급·소비), 앱을 켤 때
 * 못 받은 구매를 복구한다. 화면은 [events] 로 결과만 받는다.
 *
 * 결정(D-238): 결제 알림은 화면이 아니라 앱 스코프에서 처리한다 → 결제 도중 상점을 떠나거나 화면이 꺼져도 다이아를 준다.
 * 결제 직후 앱이 강제 종료되면 다음 실행의 [recover] 가 queryPurchases 로 찾아 준다(한 번만, purchaseToken 기준).
 */
@Singleton
class PaidDiamondCoordinator @Inject constructor(
    private val billing: BillingRepository,
    private val processPurchases: ProcessPurchasesUseCase,
) {
    private val _events = MutableSharedFlow<PaidDiamondEvent>(
        extraBufferCapacity = BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<PaidDiamondEvent> = _events.asSharedFlow()

    private var started = false

    /** 앱 시작 때 한 번(DinoHatcheryApp). 결제 알림을 듣기 시작하고 복구를 한 번 돈다. */
    @Synchronized
    fun start(scope: CoroutineScope) {
        if (started) return
        started = true
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            billing.purchaseUpdates.collect { update -> safely { handle(update) } }
        }
        scope.launch { safely { recover() } }
    }

    /** 결제 화면을 띄운다. 이미 산(소비 전) 같은 상품이 있으면 복구한다. */
    suspend fun purchase(productId: String): LaunchResult {
        val result = billing.launchPurchase(productId)
        when (result) {
            LaunchResult.Started -> Unit
            LaunchResult.AlreadyOwned -> recover()
            LaunchResult.Unavailable -> _events.tryEmit(PaidDiamondEvent.Failed)
        }
        return result
    }

    /** 소비하지 않은 구매를 찾아 처리한다(앱 시작, 상점 열기, 이미 산 상품 알림). */
    suspend fun recover(): List<PurchaseOutcome> {
        // 조회에 실패하면(인터넷 없음) 보류 기록도 그대로 둔다.
        val purchases = billing.queryPurchases() ?: return emptyList()
        processPurchases.forgetMissingPending(purchases)
        if (purchases.isEmpty()) return emptyList()
        return processPurchases(purchases).also { outcomes -> outcomes.forEach { emit(it, recovered = true) } }
    }

    private suspend fun handle(update: PurchaseUpdate) {
        when (update) {
            is PurchaseUpdate.Purchases -> processPurchases(update.purchases).forEach { emit(it, recovered = false) }
            PurchaseUpdate.Canceled -> _events.tryEmit(PaidDiamondEvent.Canceled)
            PurchaseUpdate.Failed -> _events.tryEmit(PaidDiamondEvent.Failed)
            PurchaseUpdate.AlreadyOwned -> recover()
        }
    }

    private fun emit(outcome: PurchaseOutcome, recovered: Boolean) {
        val event = when (outcome) {
            is PurchaseOutcome.Granted -> PaidDiamondEvent.Granted(outcome.productId, outcome.diamonds, recovered)
            // 복구 조회 때마다 보류를 다시 알리면 팝업이 반복된다 → 새 결제의 보류만 알린다(보류 목록은 상점이 따로 보여 준다).
            is PurchaseOutcome.Pending -> if (recovered) null else PaidDiamondEvent.Pending(outcome.productId, outcome.diamonds)
            is PurchaseOutcome.AlreadyGranted, is PurchaseOutcome.Rejected -> null
        }
        event?.let(_events::tryEmit)
    }

    /** 결제 서비스 오류로 앱 스코프의 듣기가 끊기지 않게 한다. */
    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _events.tryEmit(PaidDiamondEvent.Failed)
        }
    }

    private companion object {
        const val BUFFER = 16
    }
}
