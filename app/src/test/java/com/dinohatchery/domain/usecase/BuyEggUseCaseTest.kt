package com.dinohatchery.domain.usecase

import app.cash.turbine.test
import com.dinohatchery.domain.model.BuyEggResult
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FN-SHOP-001 완료 기준: 재화가 음수가 되는 경우가 없고, 구매한 알이 보유 알 목록에 나타난다.
 * 가격: 일반 500골드 / 희귀 3,000골드 또는 30다이아 / 전설 200다이아.
 */
class BuyEggUseCaseTest {

    private val data = FakeGameData().seedNewUser() // 골드 1,000 / 다이아 50, 인벤토리 = 일반 알(eggId 2)

    private fun buyEgg(colorIndex: Int = 0) = BuyEggUseCase(
        transactionRunner = data.transactionRunner,
        walletRepository = data.walletRepository,
        eggRepository = data.eggRepository,
        clock = data.clock,
        random = FixedRandom(colorIndex),
    )

    @Test
    fun `골드 500으로 일반 알을 사면 골드가 빠지고 상점 알이 보유 알 목록에 들어온다`() = runTest {
        val result = buyEgg(colorIndex = 2)(EggGrade.COMMON, Currency.GOLD) as BuyEggResult.Purchased

        assertEquals(CurrencyAmount(Currency.GOLD, 500), result.price)
        assertEquals(Wallet(gold = 500, freeDiamond = 50), data.walletState.value)
        assertEquals(EggGrade.COMMON, result.egg.grade)
        assertEquals(EggSource.SHOP, result.egg.source)
        assertEquals(2, result.egg.colorVariant)
        assertEquals(data.clock.now, result.egg.acquiredAt)
        // 완료 기준: 부화장 보유 알 목록(부화대 알 제외)에 나타난다.
        data.eggRepository.inventoryEggs.test {
            assertEquals(result.egg, awaitItem().last())
        }
    }

    @Test
    fun `희귀 알은 골드나 다이아 중 고른 재화로만 낸다`() = runTest {
        data.walletState.value = Wallet(gold = 3_000, freeDiamond = 30)

        buyEgg()(EggGrade.RARE, Currency.DIAMOND) as BuyEggResult.Purchased
        assertEquals(Wallet(gold = 3_000, freeDiamond = 0), data.walletState.value)

        buyEgg()(EggGrade.RARE, Currency.GOLD) as BuyEggResult.Purchased
        assertEquals(Wallet(gold = 0, freeDiamond = 0), data.walletState.value)
    }

    @Test
    fun `전설 알은 다이아 200개`() = runTest {
        data.walletState.value = Wallet(gold = 0, freeDiamond = 250)

        val result = buyEgg()(EggGrade.LEGENDARY, Currency.DIAMOND) as BuyEggResult.Purchased

        assertEquals(EggGrade.LEGENDARY, result.egg.grade)
        assertEquals(Wallet(gold = 0, freeDiamond = 50), data.walletState.value)
    }

    @Test
    fun `잔액이 가격과 딱 같으면 살 수 있고 0이 된다`() = runTest {
        data.walletState.value = Wallet(gold = 500, freeDiamond = 0)

        assertTrue(buyEgg()(EggGrade.COMMON, Currency.GOLD) is BuyEggResult.Purchased)
        assertEquals(Wallet(gold = 0, freeDiamond = 0), data.walletState.value)
    }

    @Test
    fun `모자라면 아무것도 바뀌지 않고 더 필요한 양을 알려 준다`() = runTest {
        val eggsBefore = data.eggsState.value

        val gold = buyEgg()(EggGrade.RARE, Currency.GOLD) // 1,000 / 3,000
        val diamond = buyEgg()(EggGrade.LEGENDARY, Currency.DIAMOND) // 50 / 200

        assertEquals(BuyEggResult.NotEnough(CurrencyAmount(Currency.GOLD, 3_000), shortfall = 2_000), gold)
        assertEquals(BuyEggResult.NotEnough(CurrencyAmount(Currency.DIAMOND, 200), shortfall = 150), diamond)
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), data.walletState.value)
        assertEquals(eggsBefore, data.eggsState.value)
    }

    @Test
    fun `동시에 여러 번 사도 재화는 음수가 되지 않고 낸 만큼만 알을 받는다`() = runTest {
        val eggsBefore = data.eggsState.value.size // 골드 1,000 → 일반 알 2개까지

        val results = List(10) { async { buyEgg()(EggGrade.COMMON, Currency.GOLD) } }.awaitAll()

        assertEquals(2, results.count { it is BuyEggResult.Purchased })
        assertEquals(8, results.count { it is BuyEggResult.NotEnough })
        assertEquals(0, data.walletState.value.gold)
        assertEquals(eggsBefore + 2, data.eggsState.value.size)
    }

    @Test
    fun `알을 넣다가 실패하면 낸 재화도 되돌린다`() = runTest {
        data.failEggAdd = true
        val eggsBefore = data.eggsState.value

        val error = runCatching { buyEgg()(EggGrade.COMMON, Currency.GOLD) }.exceptionOrNull()

        assertTrue(error is IllegalStateException)
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), data.walletState.value)
        assertEquals(eggsBefore, data.eggsState.value)
    }

    @Test
    fun `팔지 않는 재화로는 살 수 없다`() = runTest {
        data.walletState.value = Wallet(gold = 1_000_000, freeDiamond = 0)

        val error = runCatching { buyEgg()(EggGrade.LEGENDARY, Currency.GOLD) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(Wallet(gold = 1_000_000, freeDiamond = 0), data.walletState.value)
    }

    @Test
    fun `산 알은 부화대에 올라가지 않는다(올리기는 따로)`() = runTest {
        val incubatorBefore = data.incubatorState.value

        val result = buyEgg()(EggGrade.COMMON, Currency.GOLD) as BuyEggResult.Purchased

        assertEquals(incubatorBefore, data.incubatorState.value)
        assertFalse(data.incubatorState.value?.eggId == result.egg.eggId)
    }
}
