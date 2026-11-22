package com.dinohatchery.debug

import com.dinohatchery.data.billing.BillingRepository
import com.dinohatchery.data.billing.FakeBillingRepository
import com.dinohatchery.data.billing.LaunchResult
import com.dinohatchery.data.billing.PlayBillingRepository
import com.dinohatchery.data.billing.ProductsResult
import com.dinohatchery.data.billing.PurchaseUpdate
import com.dinohatchery.domain.model.PlayPurchase
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.merge
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 디버그 빌드의 결제 스위치 (결정 D-238). 기본은 진짜 Google Play 결제(라이선스 테스터로 시험).
 * 디버그 메뉴에서 "가짜 결제" 를 켜면 Play Console 설정 없이 [FakeBillingRepository] 로 흐름(성공·보류·취소·실패)을 시험한다.
 * 가짜 구매는 앱을 끄면 사라진다(메모리).
 */
@Singleton
class DebugBillingSwitch @Inject constructor() {
    val useFake = MutableStateFlow(false)
    val fake = FakeBillingRepository()
}

/** 스위치에 따라 진짜/가짜로 보낸다. 결제 알림은 둘 다 듣는다(바꾼 순간 도착한 알림도 놓치지 않게). */
@Singleton
class DebugBillingRepository @Inject constructor(
    private val real: PlayBillingRepository,
    private val switch: DebugBillingSwitch,
) : BillingRepository {
    private val delegate: BillingRepository get() = if (switch.useFake.value) switch.fake else real

    override val purchaseUpdates: Flow<PurchaseUpdate> = merge(real.purchaseUpdates, switch.fake.purchaseUpdates)

    override suspend fun queryProducts(productIds: List<String>): ProductsResult = delegate.queryProducts(productIds)
    override suspend fun launchPurchase(productId: String): LaunchResult = delegate.launchPurchase(productId)
    override suspend fun queryPurchases(): List<PlayPurchase>? = delegate.queryPurchases()
    override suspend fun consume(purchaseToken: String): Boolean = delegate.consume(purchaseToken)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BillingBindingModule {
    @Binds
    abstract fun bindBillingRepository(impl: DebugBillingRepository): BillingRepository
}
