package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.model.AutoHammerWindow
import com.dinohatchery.domain.model.BuyItemResult
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.IncubatorProgress
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.testutil.FakeGameData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-MAIN-004 아이템 사용 + 4.1.2 아이템 구매 + 자동 망치와 함께 쓰는 진행 저장. */
class BoostItemUseCasesTest {

    private val data = FakeGameData().seedNewUser() // 부화대 = 일반 알 eggId 1, 물약 1개
    private val clock = data.clock
    private val useItem = UseBoostItemUseCase(data.transactionRunner, data.incubatorRepository, data.itemRepository, clock)
    private val saveProgress = SaveHatchProgressUseCase(data.transactionRunner, data.incubatorRepository)
    private val buyItem = BuyItemUseCase(data.transactionRunner, data.walletRepository, data.itemRepository)

    private val incubator get() = data.incubatorState.value!!
    private fun count(type: ItemType) = data.itemsState.value.getValue(type)

    /** 부화대를 희귀 알(500탭)로 바꾼다. */
    private fun putRareEgg(remaining: Int = 500): Long {
        val egg = data.addEggNow(EggGrade.RARE)
        data.putOnIncubator(egg, remaining)
        return egg.eggId
    }

    private fun give(type: ItemType, n: Int) {
        data.itemsState.value = data.itemsState.value + (type to n)
    }

    // ─── 부화 물약 · 부화 망치 ───

    @Test
    fun `부화 물약은 남은 탭의 30퍼센트를 깎고 1개 줄어든다`() = runTest {
        val result = useItem(ItemType.POTION, eggId = 1L)

        assertTrue(result is UseItemResult.Used)
        assertEquals(70, incubator.remainingTaps)
        assertEquals(0, count(ItemType.POTION))
    }

    @Test
    fun `부화 물약은 화면 메모리의 남은 탭 기준으로 계산하고 메모리 탭도 함께 저장한다`() = runTest {
        // 메모리: 42번 두드렸지만 아직 디바운스 저장 전(DB = 100)
        val memory = incubator.progressSnapshot()!!.let { it.copy(progress = it.progress.copy(remainingTaps = 58)) }

        val result = useItem(ItemType.POTION, eggId = 1L, memory = memory) as UseItemResult.Used

        assertEquals(41, result.progress.progress.remainingTaps) // 58 − 17
        assertEquals(41, incubator.remainingTaps)
    }

    @Test
    fun `부화 망치는 200탭을 깎는다 - 남은 탭이 적으면 0 에서 멈춰 부화로 이어진다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.HATCH_HAMMER, 2)

        useItem(ItemType.HATCH_HAMMER, rareId)
        assertEquals(300, incubator.remainingTaps)

        data.putOnIncubator(data.eggsState.value.first { it.eggId == 1L }, remainingTaps = 50)
        useItem(ItemType.HATCH_HAMMER, 1L)
        assertEquals(0, incubator.remainingTaps)
        assertEquals(0, count(ItemType.HATCH_HAMMER))
    }

    @Test
    fun `수량이 0 이면 쓰지 않고 진행도 그대로다`() = runTest {
        val before = incubator

        assertEquals(UseItemResult.NotEnough, useItem(ItemType.HATCH_HAMMER, 1L))
        assertEquals(before, incubator)
    }

    @Test
    fun `다 깬 알이나 다른 알에는 쓰지 않는다`() = runTest {
        assertEquals(UseItemResult.NoEgg, useItem(ItemType.POTION, eggId = 2L))

        data.putOnIncubator(data.eggsState.value.first { it.eggId == 1L }, remainingTaps = 0)
        assertEquals(UseItemResult.AlreadyComplete, useItem(ItemType.POTION, eggId = 1L))
        assertEquals(1, count(ItemType.POTION))
    }

    // ─── 자동 망치 ───

    @Test
    fun `자동 망치를 쓰면 지금부터 60초의 시작·종료 시각을 저장한다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val now = clock.nowMillis()

        val result = useItem(ItemType.AUTO_HAMMER, rareId) as UseItemResult.Used

        assertEquals(AutoHammerWindow(now, now + 60_000), result.progress.autoHammer)
        assertEquals(now, incubator.autoHammerStartAt)
        assertEquals(now + 60_000, incubator.autoHammerEndAt)
        assertEquals(now, incubator.lastSettledAt)
        assertEquals(500, incubator.remainingTaps) // 아직 한 번도 안 쳤다
        assertEquals(0, count(ItemType.AUTO_HAMMER))
    }

    @Test
    fun `작동 중인 자동 망치는 다시 쓰지 않는다 - 끝나면 다시 쓸 수 있다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.AUTO_HAMMER, 2)
        useItem(ItemType.AUTO_HAMMER, rareId)

        clock.advance(30_000)
        assertEquals(UseItemResult.AutoHammerAlreadyActive, useItem(ItemType.AUTO_HAMMER, rareId))
        assertEquals(1, count(ItemType.AUTO_HAMMER))
        assertEquals(350, incubator.remainingTaps) // 그래도 지금까지의 정산은 저장한다

        clock.advance(30_000) // 60초가 지나 끝남
        assertTrue(useItem(ItemType.AUTO_HAMMER, rareId) is UseItemResult.Used)
        assertEquals(200, incubator.remainingTaps)
        assertEquals(clock.nowMillis(), incubator.autoHammerStartAt)
        assertEquals(0, count(ItemType.AUTO_HAMMER))
    }

    @Test
    fun `자동 망치 작동 중에 물약을 쓰면 지금까지 정산한 뒤 30퍼센트를 깎는다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        useItem(ItemType.AUTO_HAMMER, rareId)
        clock.advance(20_000) // 100탭

        useItem(ItemType.POTION, rareId)

        assertEquals(280, incubator.remainingTaps) // 400 − 120
        assertEquals(clock.nowMillis(), incubator.lastSettledAt)
    }

    // ─── 진행 저장 (자동 망치와 함께) ───

    @Test
    fun `화면 메모리 진행을 정산 시각과 함께 저장한다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val started = (useItem(ItemType.AUTO_HAMMER, rareId) as UseItemResult.Used).progress
        // 화면: 2초 동안 자동 망치 10탭 + 사용자 탭 5번
        val memory = AutoHammerEngine.settle(started, started.settledAt + 2_000)
            .let { it.copy(progress = it.progress.copy(remainingTaps = it.progress.remainingTaps - 5)) }

        assertTrue(saveProgress(rareId, memory))
        assertEquals(485, incubator.remainingTaps)
        assertEquals(started.settledAt + 2_000, incubator.lastSettledAt)
        assertFalse(saveProgress(rareId, memory)) // 같은 값은 다시 쓰지 않는다
    }

    @Test
    fun `재진입 정산이 먼저 저장돼 있어도 늦게 온 메모리의 사용자 탭을 잃지 않는다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        val started = (useItem(ItemType.AUTO_HAMMER, rareId) as UseItemResult.Used).progress
        val memory = AutoHammerEngine.settle(started, started.settledAt + 2_000)
            .let { it.copy(progress = it.progress.copy(remainingTaps = it.progress.remainingTaps - 5)) } // 485 @2초
        // DB 에는 30초까지 자동 망치만 정산돼 있다(350 @30초).
        data.incubatorState.value = incubator.withProgress(AutoHammerEngine.settle(started, started.settledAt + 30_000))

        saveProgress(rareId, memory)

        assertEquals(345, incubator.remainingTaps) // 350 − 사용자 탭 5
        assertEquals(started.settledAt + 30_000, incubator.lastSettledAt)
    }

    @Test
    fun `남은 탭만 저장하는 방식은 자동 망치 정보를 지우지 않는다`() = runTest {
        val rareId = putRareEgg()
        give(ItemType.AUTO_HAMMER, 1)
        useItem(ItemType.AUTO_HAMMER, rareId)
        val window = incubator.autoHammerStartAt to incubator.autoHammerEndAt

        saveProgress(rareId, remainingTaps = 450)

        assertEquals(450, incubator.remainingTaps)
        assertEquals(window, incubator.autoHammerStartAt to incubator.autoHammerEndAt)
    }

    // ─── 아이템 구매 (4.1.2) ───

    @Test
    fun `자동 망치를 사면 골드 800 이 빠지고 1개 생긴다`() = runTest {
        val result = buyItem(ItemType.AUTO_HAMMER)

        assertEquals(BuyItemResult.Purchased(ItemType.AUTO_HAMMER, CurrencyAmount(Currency.GOLD, 800)), result)
        assertEquals(200L, data.walletState.value.gold)
        assertEquals(1, count(ItemType.AUTO_HAMMER))
    }

    @Test
    fun `골드가 모자라면 아무것도 바뀌지 않고 모자란 양을 알려 준다`() = runTest {
        val result = buyItem(ItemType.POTION) // 1,200 > 1,000

        assertEquals(BuyItemResult.NotEnough(CurrencyAmount(Currency.GOLD, 1_200), shortfall = 200), result)
        assertEquals(1_000L, data.walletState.value.gold)
        assertEquals(1, count(ItemType.POTION))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `부화 망치는 팔지 않는다`() = runTest {
        buyItem(ItemType.HATCH_HAMMER)
    }

    @Test
    fun `진행 스냅샷은 부화대가 비어 있으면 없다`() {
        assertNull(Incubator.empty(0).progressSnapshot())
        val snapshot = incubator.progressSnapshot()!!
        assertEquals(IncubatorProgress(HatchProgress(100, 100), null, incubator.lastSettledAt), snapshot)
    }
}
