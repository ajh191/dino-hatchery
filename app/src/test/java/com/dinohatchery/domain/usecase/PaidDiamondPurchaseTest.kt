package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.billing.FakeBillingRepository
import com.dinohatchery.data.billing.LaunchResult
import com.dinohatchery.data.billing.PurchaseVerification
import com.dinohatchery.data.billing.PurchaseVerifier
import com.dinohatchery.domain.billing.PaidDiamondEvent
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.PlayPurchaseState
import com.dinohatchery.domain.model.PurchaseOutcome
import com.dinohatchery.domain.model.PurchaseRecordState
import com.dinohatchery.testutil.FakeCloudSaveRequester
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newPaidDiamondCoordinator
import com.dinohatchery.testutil.newProcessPurchases
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SHOP-004: purchaseToken 하나당 한 번 지급 → 소비, 보류는 미지급, 앱이 꺼져도 복구. */
class PaidDiamondPurchaseTest {

    private val data = FakeGameData().seedNewUser() // 무료 다이아 50, 유료 0
    private val billing = FakeBillingRepository()
    private val cloudSave = FakeCloudSaveRequester()
    private val process = newProcessPurchases(data, billing, cloudSave)

    private val free get() = data.walletState.value.freeDiamond
    private val paid get() = data.walletState.value.paidDiamond
    private fun state(token: String) = data.purchasesState.value[token]?.state

    private fun purchased(productId: String = "dia_medium", token: String = "token-1") =
        PlayPurchase(purchaseToken = token, productIds = listOf(productId), state = PlayPurchaseState.PURCHASED)

    @Test
    fun `결제하면 유료 다이아로 주고 소비까지 한다`() = runTest {
        val outcomes = process(listOf(purchased()))

        assertEquals(listOf<PurchaseOutcome>(PurchaseOutcome.Granted("token-1", "dia_medium", 330)), outcomes)
        assertEquals(330L, paid)
        assertEquals(GameConfig.NewUser.DIAMOND, free) // 무료 다이아는 그대로
        assertEquals(PurchaseRecordState.CONSUMED, state("token-1"))
        assertEquals(listOf("token-1"), billing.consumedTokens)
    }

    @Test
    fun `같은 purchaseToken 이 두 번 와도 1번만 지급한다`() = runTest {
        process(listOf(purchased()))
        val again = process(listOf(purchased()))
        // 한 번에 같은 구매가 두 번 실려 와도 마찬가지.
        val twiceInOne = process(listOf(purchased(token = "token-2"), purchased(token = "token-2")))

        assertEquals(listOf<PurchaseOutcome>(PurchaseOutcome.AlreadyGranted("token-1")), again)
        assertEquals(
            listOf(PurchaseOutcome.Granted("token-2", "dia_medium", 330), PurchaseOutcome.AlreadyGranted("token-2")),
            twiceInOne,
        )
        assertEquals(660L, paid)
    }

    @Test
    fun `보류(PENDING) 결제는 지급하지 않고 끝나면 1번만 지급한다`() = runTest {
        val pending = purchased().copy(state = PlayPurchaseState.PENDING)
        assertEquals(listOf<PurchaseOutcome>(PurchaseOutcome.Pending("token-1", "dia_medium", 330)), process(listOf(pending)))
        assertEquals(0L, paid)
        assertEquals(PurchaseRecordState.PENDING, state("token-1"))
        assertTrue("보류는 소비하지 않는다", billing.consumedTokens.isEmpty())

        process(listOf(pending)) // 보류 알림이 또 와도 그대로
        assertEquals(0L, paid)

        process(listOf(purchased())) // 어른이 결제를 마쳤다
        process(listOf(purchased()))
        assertEquals(330L, paid)
        assertEquals(PurchaseRecordState.CONSUMED, state("token-1"))
    }

    @Test
    fun `소비 전에 앱이 꺼졌으면 다시 주지 않고 소비만 한다`() = runTest {
        billing.failConsume = true
        process(listOf(purchased()))
        assertEquals(330L, paid)
        assertEquals(PurchaseRecordState.GRANTED, state("token-1"))

        billing.failConsume = false
        assertEquals(listOf<PurchaseOutcome>(PurchaseOutcome.AlreadyGranted("token-1")), process(listOf(purchased())))
        assertEquals(330L, paid)
        assertEquals(PurchaseRecordState.CONSUMED, state("token-1"))
    }

    @Test
    fun `결제 직후 앱이 강제 종료돼도 다음 실행의 복구가 정확히 1번 지급한다`() = runTest {
        // 결제는 끝났지만 앱이 알림을 받기 전에 꺼졌다 → 소비되지 않은 구매로 남아 있다.
        val bought = billing.addUnnotified("dia_large")
        val coordinator = newPaidDiamondCoordinator(data, billing, cloudSave)

        val first = coordinator.recover()
        val second = coordinator.recover() // 앱을 또 켜도

        assertEquals(listOf<PurchaseOutcome>(PurchaseOutcome.Granted(bought.purchaseToken, "dia_large", 700)), first)
        assertTrue(second.isEmpty()) // 소비돼서 Play 가 다시 알려 주지 않는다
        assertEquals(700L, paid)
        assertTrue(billing.owned.isEmpty())
    }

    @Test
    fun `지급과 기록은 함께 되돌린다`() = runTest {
        data.failEarn = true
        runCatching { process(listOf(purchased())) }
        data.failEarn = false
        assertEquals(null, state("token-1"))
        assertEquals(0L, paid)
        assertTrue("못 줬으면 소비하지 않는다(다음 복구 때 다시)", billing.consumedTokens.isEmpty())

        process(listOf(purchased()))
        assertEquals(330L, paid)
    }

    @Test
    fun `모르는 상품·수량 2개는 주지 않고 소비하지도 않는다`() = runTest {
        val unknown = purchased(productId = "dia_huge", token = "t-unknown")
        val many = purchased(token = "t-many").copy(quantity = 2)
        val outcomes = process(listOf(unknown, many))

        assertTrue(outcomes.all { it is PurchaseOutcome.Rejected })
        assertEquals(0L, paid)
        assertTrue(data.purchasesState.value.isEmpty())
        assertTrue(billing.consumedTokens.isEmpty())
    }

    @Test
    fun `검증을 지금 할 수 없으면 기록하지 않고 다음에 다시 확인한다`() = runTest {
        var serverUp = false
        val verifier = object : PurchaseVerifier {
            override suspend fun verify(purchase: PlayPurchase) =
                if (serverUp) PurchaseVerification.Valid(GameConfig.PaidDiamond.product("dia_small")!!) else PurchaseVerification.RetryLater
        }
        val withServer = newProcessPurchases(data, billing, cloudSave, verifier)
        assertTrue(withServer(listOf(purchased("dia_small"))).single() is PurchaseOutcome.Rejected)
        assertEquals(0L, paid)
        serverUp = true
        assertTrue(withServer(listOf(purchased("dia_small"))).single() is PurchaseOutcome.Granted)
        assertEquals(60L, paid)
    }

    @Test
    fun `처음 지급했을 때만 클라우드 저장을 바로 요청한다`() = runTest {
        process(listOf(purchased()))
        process(listOf(purchased()))
        process(listOf(purchased(token = "p").copy(state = PlayPurchaseState.PENDING)))
        assertEquals(1, cloudSave.requests)
    }

    @Test
    fun `다이아를 쓸 때는 무료 다이아부터 쓴다`() = runTest {
        process(listOf(purchased("dia_small"))) // 무료 50 + 유료 60
        assertTrue(data.walletRepository.spend(CurrencyAmount(Currency.DIAMOND, 30)))
        assertEquals(20L, free)
        assertEquals(60L, paid)
        assertTrue(data.walletRepository.spend(CurrencyAmount(Currency.DIAMOND, 50))) // 무료 20 + 유료 30
        assertEquals(0L, free)
        assertEquals(30L, paid)
        assertEquals(false, data.walletRepository.spend(CurrencyAmount(Currency.DIAMOND, 31)))
        assertEquals(30L, paid)
    }

    // ─── 코디네이터(결제 알림 → 화면 소식) ───

    @Test
    fun `결제 화면을 거쳐 3개 상품을 모두 살 수 있다`() = runTest {
        val coordinator = newPaidDiamondCoordinator(data, billing, cloudSave)
        val events = mutableListOf<PaidDiamondEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { coordinator.events.collect { events += it } }
        coordinator.start(backgroundScope)
        runCurrent()

        GameConfig.PaidDiamond.PRODUCTS.forEach { product ->
            assertEquals(LaunchResult.Started, coordinator.purchase(product.productId))
            runCurrent()
        }

        assertEquals(
            GameConfig.PaidDiamond.PRODUCTS.map { PaidDiamondEvent.Granted(it.productId, it.diamonds, recovered = false) },
            events,
        )
        assertEquals(60L + 330 + 700, paid)
    }

    @Test
    fun `같은 결제 알림이 두 번 와도 소식과 지급은 1번`() = runTest {
        val coordinator = newPaidDiamondCoordinator(data, billing, cloudSave)
        val events = mutableListOf<PaidDiamondEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { coordinator.events.collect { events += it } }
        coordinator.start(backgroundScope)
        runCurrent()
        billing.failConsume = true // 소비 전이라 Play 가 같은 구매를 또 알려 줄 수 있다
        coordinator.purchase("dia_small")
        runCurrent()
        billing.redeliver(billing.owned.single())
        runCurrent()

        assertEquals(1, events.count { it is PaidDiamondEvent.Granted })
        assertEquals(60L, paid)
    }

    @Test
    fun `보류·취소·실패를 화면에 알려 주고 다이아는 그대로`() = runTest {
        val coordinator = newPaidDiamondCoordinator(data, billing, cloudSave)
        val events = mutableListOf<PaidDiamondEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { coordinator.events.collect { events += it } }
        coordinator.start(backgroundScope)
        runCurrent()

        billing.mode = FakeBillingRepository.Mode.PENDING
        coordinator.purchase("dia_medium")
        runCurrent()
        billing.mode = FakeBillingRepository.Mode.CANCEL
        coordinator.purchase("dia_small")
        runCurrent()
        billing.mode = FakeBillingRepository.Mode.FAIL
        coordinator.purchase("dia_small")
        runCurrent()
        billing.mode = FakeBillingRepository.Mode.UNAVAILABLE
        assertEquals(LaunchResult.Unavailable, coordinator.purchase("dia_small"))
        runCurrent()

        assertEquals(
            listOf(
                PaidDiamondEvent.Pending("dia_medium", 330),
                PaidDiamondEvent.Canceled,
                PaidDiamondEvent.Failed,
                PaidDiamondEvent.Failed,
            ),
            events,
        )
        assertEquals(0L, paid)

        billing.mode = FakeBillingRepository.Mode.SUCCESS
        billing.completePending() // 어른이 보류 결제를 마쳤다
        runCurrent()
        assertEquals(PaidDiamondEvent.Granted("dia_medium", 330, recovered = false), events.last())
        assertEquals(330L, paid)
    }

    @Test
    fun `거절된 보류 결제는 복구 때 안내에서 사라지고 다이아는 그대로`() = runTest {
        val coordinator = newPaidDiamondCoordinator(data, billing, cloudSave)
        val pendingA = billing.addUnnotified("dia_small", PlayPurchaseState.PENDING)
        val pendingB = billing.addUnnotified("dia_medium", PlayPurchaseState.PENDING)
        coordinator.recover()
        assertEquals(setOf(pendingA.purchaseToken, pendingB.purchaseToken), data.purchasesState.value.keys)

        billing.consume(pendingA.purchaseToken) // Play 에서 사라짐(어른이 거절) — 가짜에서는 목록에서 빼는 것으로 흉내
        coordinator.recover()

        assertEquals(setOf(pendingB.purchaseToken), data.purchasesState.value.keys)
        assertEquals(0L, paid)
    }

    @Test
    fun `조회에 실패하면 보류 기록을 지우지 않는다`() = runTest {
        val coordinator = newPaidDiamondCoordinator(data, billing, cloudSave)
        billing.addUnnotified("dia_small", PlayPurchaseState.PENDING)
        coordinator.recover()
        billing.mode = FakeBillingRepository.Mode.UNAVAILABLE
        coordinator.recover()
        assertEquals(1, data.purchasesState.value.size)
    }
}
