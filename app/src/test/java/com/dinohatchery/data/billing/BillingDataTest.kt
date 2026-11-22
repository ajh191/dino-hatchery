package com.dinohatchery.data.billing

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.DiamondSpending
import com.dinohatchery.domain.model.DiamondSplit
import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.PlayPurchaseState
import com.dinohatchery.domain.model.StoreProduct
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.usecase.LoadDiamondOffersUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64

class DiamondSpendingTest {

    @Test
    fun `무료 다이아부터 쓰고 모자란 만큼만 유료 다이아에서 뺀다`() {
        assertEquals(DiamondSplit(fromFree = 30, fromPaid = 0), DiamondSpending.split(50, 100, 30))
        assertEquals(DiamondSplit(fromFree = 50, fromPaid = 20), DiamondSpending.split(50, 100, 70))
        assertEquals(DiamondSplit(fromFree = 0, fromPaid = 70), DiamondSpending.split(0, 100, 70))
        assertEquals(DiamondSplit(fromFree = 50, fromPaid = 100), DiamondSpending.split(50, 100, 150))
    }

    @Test
    fun `합계가 모자라면 아무것도 빼지 않는다`() {
        assertNull(DiamondSpending.split(50, 100, 151))
        assertNull(DiamondSpending.spend(Wallet(freeDiamond = 10, paidDiamond = 5), 16))
    }

    @Test
    fun `화면에는 합계만 보인다`() {
        val wallet = Wallet(gold = 1, freeDiamond = 12, paidDiamond = 30)
        assertEquals(42L, wallet.diamond)
        assertEquals(Wallet(gold = 1, freeDiamond = 0, paidDiamond = 22), DiamondSpending.spend(wallet, 20))
    }
}

class PlaySignatureTest {

    private val keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val publicKey = Base64.getEncoder().encodeToString(keys.public.encoded)
    private val json = """{"orderId":"GPA.1","productId":"dia_small","purchaseToken":"abc"}"""

    private fun sign(data: String): String = Signature.getInstance("SHA1withRSA").run {
        initSign(keys.private)
        update(data.toByteArray(Charsets.UTF_8))
        Base64.getEncoder().encodeToString(sign())
    }

    @Test
    fun `Google Play 서명이 맞으면 true`() {
        assertTrue(PlaySignature.verify(publicKey, json, sign(json)))
    }

    @Test
    fun `내용이 바뀌었거나 서명·키가 틀리면 false`() {
        assertFalse(PlaySignature.verify(publicKey, json.replace("dia_small", "dia_large"), sign(json)))
        assertFalse(PlaySignature.verify(publicKey, json, ""))
        assertFalse(PlaySignature.verify("not-a-key", json, sign(json)))
        assertFalse(PlaySignature.verify(publicKey, json, "!!!"))
    }

    @Test
    fun `라이선스 키가 있으면 서명이 틀린 구매를 거절한다`() = runTest {
        val verifier = LocalPurchaseVerifier(PlayLicenseKey(publicKey))
        val good = PlayPurchase("t", listOf("dia_small"), PlayPurchaseState.PURCHASED, originalJson = json, signature = sign(json))
        assertEquals(PurchaseVerification.Valid(GameConfig.PaidDiamond.product("dia_small")!!), verifier.verify(good))
        assertTrue(verifier.verify(good.copy(signature = sign("other"))) is PurchaseVerification.Invalid)
    }

    @Test
    fun `라이선스 키가 없으면 서명 검사를 건너뛴다(로컬 개발)`() = runTest {
        val verifier = LocalPurchaseVerifier(PlayLicenseKey(""))
        val purchase = PlayPurchase("t", listOf("dia_large"), PlayPurchaseState.PURCHASED)
        assertTrue(verifier.verify(purchase) is PurchaseVerification.Valid)
        assertTrue(verifier.verify(purchase.copy(state = PlayPurchaseState.PENDING)) is PurchaseVerification.Invalid)
        assertTrue(verifier.verify(purchase.copy(purchaseToken = "")) is PurchaseVerification.Invalid)
        assertTrue(verifier.verify(purchase.copy(productIds = listOf("dia_small", "dia_large"))) is PurchaseVerification.Invalid)
    }
}

class LoadDiamondOffersTest {

    @Test
    fun `GameConfig 순서로 Play 가격을 붙이고 Play 에 없는 상품은 뺀다`() = runTest {
        val billing = object : BillingRepository by FakeBillingRepository() {
            override suspend fun queryProducts(productIds: List<String>): ProductsResult =
                ProductsResult.Loaded(listOf(StoreProduct("dia_large", "₩12,000"), StoreProduct("dia_small", "₩1,200")))
        }
        val offers = LoadDiamondOffersUseCase(billing)()!!
        assertEquals(listOf("dia_small", "dia_large"), offers.map { it.productId })
        assertEquals(listOf("₩1,200", "₩12,000"), offers.map { it.formattedPrice })
        assertEquals(listOf(60L, 700L), offers.map { it.diamonds })
    }

    @Test
    fun `결제를 쓸 수 없으면 null`() = runTest {
        val billing = FakeBillingRepository().apply { mode = FakeBillingRepository.Mode.UNAVAILABLE }
        assertNull(LoadDiamondOffersUseCase(billing)())
    }

    @Test
    fun `상품은 명세의 3종이다`() {
        assertEquals(
            listOf("dia_small" to 60L, "dia_medium" to 330L, "dia_large" to 700L),
            GameConfig.PaidDiamond.PRODUCTS.map { it.productId to it.diamonds },
        )
    }
}
