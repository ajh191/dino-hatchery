package com.dinohatchery.feature.shop

import app.cash.turbine.test
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.usecase.BuyEggUseCase
import com.dinohatchery.domain.usecase.BuyItemUseCase
import com.dinohatchery.domain.usecase.GetHatchOddsUseCase
import com.dinohatchery.domain.usecase.PlaceEggUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newHatcheryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** FN-SHOP-001: 가격 버튼 → 확인 팝업 → 구매(재화 차감 + 알 지급) → 부화대에 올리기 / 재화 부족 → 미니게임. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShopViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 골드 1,000 / 다이아 50, 부화대 = 일반 알(eggId 1), 인벤토리 = eggId 2
    private val sound = FakeSoundManager()
    private val random = FixedRandom(1)
    private val billing = com.dinohatchery.data.billing.FakeBillingRepository()
    private val auth = com.dinohatchery.testutil.FakeAuthRepository.guest()

    /** 앱에서는 DinoHatcheryApp 이 start 한다. 결제 결과를 보는 테스트는 직접 start 한다. */
    private val coordinator = com.dinohatchery.testutil.newPaidDiamondCoordinator(data, billing)

    private fun newViewModel() = ShopViewModel(
        walletRepository = data.walletRepository,
        incubatorRepository = data.incubatorRepository,
        ownedDinosaurRepository = data.ownedDinosaurRepository,
        itemRepository = data.itemRepository,
        getHatchOdds = GetHatchOddsUseCase(FakeCatalogRepository()),
        buyEgg = BuyEggUseCase(data.transactionRunner, data.walletRepository, data.eggRepository, data.clock, random),
        buyItem = BuyItemUseCase(data.transactionRunner, data.walletRepository, data.itemRepository),
        placeEgg = PlaceEggUseCase(data.transactionRunner, data.incubatorRepository, data.eggRepository, data.clock),
        soundManager = sound,
        purchaseRepository = data.purchaseRepository,
        authRepository = auth,
        loadDiamondOffers = com.dinohatchery.domain.usecase.LoadDiamondOffersUseCase(billing),
        paidDiamonds = coordinator,
    )

    /** uiState 는 구독자가 있어야 흐른다. */
    private fun TestScope.subscribe(vm: ShopViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private fun emptyIncubator() {
        data.incubatorState.value = Incubator.empty(data.clock.nowMillis())
    }

    @Test
    fun `불러오면 재화와 등급별 확률 공개 목록이 채워진다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), state.wallet)
        assertEquals(EggGrade.entries, state.eggBoxes.map { it.grade })
        assertEquals(listOf(14, 11, 5), EggGrade.entries.map { state.odds.getValue(it).speciesCount })
        // 신규 유저는 벨로키랍토르를 가지고 있다 → 일반 알 목록에서 "모았어요".
        val common = state.odds.getValue(EggGrade.COMMON)
        assertEquals(listOf("velociraptor"), common.species.filter { it.owned }.map { it.speciesId })
        assertEquals(Reward.Gold(50), common.duplicateRefund)
        assertEquals(Reward.Diamond(20), state.odds.getValue(EggGrade.LEGENDARY).duplicateRefund)
    }

    @Test
    fun `살 수 있으면 확인 팝업을 띄우고 확인하면 재화를 내고 알을 받는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        assertEquals(
            ShopDialog.ConfirmPurchase(EggGrade.COMMON, CurrencyAmount(Currency.GOLD, 500)),
            vm.uiState.value.dialog,
        )
        // 확인 전에는 아무것도 바뀌지 않는다.
        assertEquals(1_000, data.walletState.value.gold)

        vm.onEvent(ShopUiEvent.ConfirmPurchase)

        val dialog = vm.uiState.value.dialog as ShopDialog.Purchased
        assertEquals(EggGrade.COMMON, dialog.egg.grade)
        assertEquals(EggSource.SHOP, dialog.egg.source)
        assertEquals(Wallet(gold = 500, freeDiamond = 50), vm.uiState.value.wallet)
        assertTrue(data.eggsState.value.contains(dialog.egg))
        assertEquals(listOf(SoundEffect.Coin), sound.played)
    }

    @Test
    fun `모자라면 확인 팝업 없이 재화 부족 팝업을 띄운다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.RARE, Currency.GOLD))

        assertEquals(ShopDialog.NotEnough(CurrencyAmount(Currency.GOLD, 3_000), shortfall = 2_000), vm.uiState.value.dialog)
        vm.onEvent(ShopUiEvent.DismissDialog)
        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.LEGENDARY, Currency.DIAMOND))
        assertEquals(ShopDialog.NotEnough(CurrencyAmount(Currency.DIAMOND, 200), shortfall = 150), vm.uiState.value.dialog)
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), data.walletState.value)
    }

    @Test
    fun `살래요를 연타해도 한 번만 산다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        val eggsBefore = data.eggsState.value.size

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        repeat(5) { vm.onEvent(ShopUiEvent.ConfirmPurchase) }

        assertEquals(500, data.walletState.value.gold)
        assertEquals(eggsBefore + 1, data.eggsState.value.size)
    }

    @Test
    fun `팝업이 떠 있는 동안 다른 가격 버튼은 무시한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.RARE, Currency.DIAMOND))

        assertEquals(EggGrade.COMMON, (vm.uiState.value.dialog as ShopDialog.ConfirmPurchase).grade)
    }

    @Test
    fun `확인 팝업 뒤에 잔액이 줄었으면 사지 않고 재화 부족 팝업으로 바꾼다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        data.walletState.value = Wallet(gold = 300, freeDiamond = 50) // 그 사이 다른 곳에서 썼다
        vm.onEvent(ShopUiEvent.ConfirmPurchase)

        assertEquals(ShopDialog.NotEnough(CurrencyAmount(Currency.GOLD, 500), shortfall = 200), vm.uiState.value.dialog)
        assertEquals(300, data.walletState.value.gold)
    }

    @Test
    fun `저장에 실패하면 사지 못했다고 알리고 재화는 그대로다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        data.failEggAdd = true

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        vm.onEvent(ShopUiEvent.ConfirmPurchase)

        assertEquals(ShopDialog.PurchaseFailed, vm.uiState.value.dialog)
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), data.walletState.value)
        assertFalse(vm.uiState.value.isBusy)
    }

    @Test
    fun `부화대가 비어 있으면 부화대에 올리기로 산 알을 올리고 부화장으로 간다`() = runTest {
        emptyIncubator()
        val vm = newViewModel()
        subscribe(vm)
        assertTrue(vm.uiState.value.isIncubatorEmpty)

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        vm.onEvent(ShopUiEvent.ConfirmPurchase)
        val bought = (vm.uiState.value.dialog as ShopDialog.Purchased).egg

        vm.effects.test {
            vm.onEvent(ShopUiEvent.PlaceOnIncubator)
            assertEquals(ShopEffect.NavigateToHatchery, awaitItem())
        }
        assertEquals(bought.eggId, data.incubatorState.value?.eggId)
        assertEquals(100, data.incubatorState.value?.remainingTaps)
        assertNull(vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.isIncubatorEmpty)
    }

    @Test
    fun `부화대에 알이 있으면 바로가기를 보이지 않는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        vm.onEvent(ShopUiEvent.ConfirmPurchase)

        assertTrue(vm.uiState.value.dialog is ShopDialog.Purchased)
        assertFalse(vm.uiState.value.isIncubatorEmpty)
    }

    @Test
    fun `완료 기준 - 산 알이 부화장 화면의 보유 알 목록에 나타난다`() = runTest {
        val hatchery = newHatcheryViewModel(
            data = data,
            applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
            random = random,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { hatchery.uiState.collect {} }
        assertEquals(listOf(2L), hatchery.uiState.value.inventoryEggs.map { it.eggId })

        val shop = newViewModel()
        subscribe(shop)
        shop.onEvent(ShopUiEvent.BuyClicked(EggGrade.COMMON, Currency.GOLD))
        shop.onEvent(ShopUiEvent.ConfirmPurchase)
        val bought = (shop.uiState.value.dialog as ShopDialog.Purchased).egg

        assertEquals(listOf(2L, bought.eggId), hatchery.uiState.value.inventoryEggs.map { it.eggId })
    }

    @Test
    fun `확률 공개 시트를 열고 닫는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.OpenOdds(EggGrade.LEGENDARY))
        assertEquals(EggGrade.LEGENDARY, vm.uiState.value.openOdds?.grade)
        assertEquals(5, vm.uiState.value.openOdds?.speciesCount)

        vm.onEvent(ShopUiEvent.DismissOdds)
        assertNull(vm.uiState.value.openOdds)
    }

    // ─── 4.1.2 가속 아이템 ───

    @Test
    fun `상점은 자동 망치와 부화 물약을 팔고 보유 수량을 보여 준다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(listOf(ItemType.AUTO_HAMMER, ItemType.POTION), state.boostItems.map { it.type })
        assertEquals(CurrencyAmount(Currency.GOLD, 800), state.boostItems[0].price)
        assertEquals(1, state.items[ItemType.POTION])
    }

    @Test
    fun `가속 아이템 구매 - 확인 팝업 후 골드가 빠지고 수량이 늘고 부화장으로 갈 수 있다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyItemClicked(ItemType.AUTO_HAMMER))
        assertEquals(
            ShopDialog.ConfirmItemPurchase(ItemType.AUTO_HAMMER, CurrencyAmount(Currency.GOLD, 800)),
            vm.uiState.value.dialog,
        )

        vm.effects.test {
            vm.onEvent(ShopUiEvent.ConfirmPurchase)
            assertEquals(ShopDialog.ItemPurchased(ItemType.AUTO_HAMMER), vm.uiState.value.dialog)
            assertEquals(200L, data.walletState.value.gold)
            assertEquals(1, vm.uiState.value.items[ItemType.AUTO_HAMMER])
            assertTrue(SoundEffect.Coin in sound.played)

            vm.onEvent(ShopUiEvent.GoHatchery)
            assertEquals(ShopEffect.NavigateToHatchery, awaitItem())
            assertNull(vm.uiState.value.dialog)
        }
    }

    @Test
    fun `가속 아이템 골드가 모자라면 확인 없이 재화 부족 팝업`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyItemClicked(ItemType.POTION)) // 1,200 > 1,000

        assertEquals(ShopDialog.NotEnough(CurrencyAmount(Currency.GOLD, 1_200), shortfall = 200), vm.uiState.value.dialog)
        assertEquals(1, data.itemsState.value[ItemType.POTION])
    }

    @Test
    fun `부화 망치는 상점에서 살 수 없다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ShopUiEvent.BuyItemClicked(ItemType.HATCH_HAMMER))

        assertNull(vm.uiState.value.dialog)
        assertEquals(1_000L, data.walletState.value.gold)
    }

    // ─── 4.1.3 유료 다이아 (FN-SHOP-004) ───

    @Test
    fun `다이아 칸에 Play 가격으로 3개 상품을 보여 주고 게스트인지 알려 준다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        runCurrent()

        val shelf = vm.uiState.value.diamondShelf as DiamondShelf.Ready
        assertEquals(listOf("dia_small", "dia_medium", "dia_large"), shelf.offers.map { it.productId })
        assertEquals(com.dinohatchery.data.billing.FakeBillingRepository.DEFAULT_PRICES["dia_small"], shelf.offers.first().formattedPrice)
        assertTrue(vm.uiState.value.isGuest)
    }

    @Test
    fun `결제를 쓸 수 없으면 안내하고 다시 불러올 수 있다`() = runTest {
        billing.mode = com.dinohatchery.data.billing.FakeBillingRepository.Mode.UNAVAILABLE
        val vm = newViewModel()
        subscribe(vm)
        runCurrent()
        assertEquals(DiamondShelf.Unavailable, vm.uiState.value.diamondShelf)

        billing.mode = com.dinohatchery.data.billing.FakeBillingRepository.Mode.SUCCESS
        vm.onEvent(ShopUiEvent.RetryDiamondOffers)
        runCurrent()
        assertTrue(vm.uiState.value.diamondShelf is DiamondShelf.Ready)
    }

    @Test
    fun `확인 팝업을 거쳐서만 결제하고 받으면 완료 팝업`() = runTest {
        coordinator.start(backgroundScope)
        val vm = newViewModel()
        subscribe(vm)
        runCurrent()

        vm.onEvent(ShopUiEvent.BuyDiamondClicked("dia_medium"))
        val confirm = vm.uiState.value.dialog as ShopDialog.ConfirmDiamondPurchase
        assertEquals(330L, confirm.offer.diamonds)
        assertEquals(0L, data.walletState.value.paidDiamond) // 확인 전에는 결제하지 않는다

        vm.onEvent(ShopUiEvent.ConfirmPurchase)
        runCurrent()

        assertEquals(ShopDialog.DiamondPurchased(diamonds = 330, recovered = false), vm.uiState.value.dialog)
        assertEquals(330L, data.walletState.value.paidDiamond)
        assertEquals(50L + 330, vm.uiState.value.wallet!!.diamond) // 화면에는 합계
        assertTrue(SoundEffect.PurchaseOk in sound.played)
    }

    @Test
    fun `보류 결제는 확인 중 팝업과 안내 줄을 보여 주고 다이아는 그대로`() = runTest {
        billing.mode = com.dinohatchery.data.billing.FakeBillingRepository.Mode.PENDING
        coordinator.start(backgroundScope)
        val vm = newViewModel()
        subscribe(vm)
        runCurrent()

        vm.onEvent(ShopUiEvent.BuyDiamondClicked("dia_small"))
        vm.onEvent(ShopUiEvent.ConfirmPurchase)
        runCurrent()

        assertEquals(ShopDialog.DiamondPending(diamonds = 60), vm.uiState.value.dialog)
        assertEquals(listOf(60L), vm.uiState.value.pendingDiamonds)
        assertEquals(0L, data.walletState.value.paidDiamond)
    }

    @Test
    fun `다이아가 모자라면 결제가 아니라 미션으로 안내한다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.LEGENDARY, Currency.DIAMOND))
        // 재화 부족 팝업에는 결제 버튼이 없다(ShopDialogs: 다이아 → [미션 보러 가기]).
        assertEquals(ShopDialog.NotEnough(CurrencyAmount(Currency.DIAMOND, 200), shortfall = 150), vm.uiState.value.dialog)
    }

    @Test
    fun `다이아로 알을 사면 무료 다이아부터 쓴다`() = runTest {
        data.walletState.value = data.walletState.value.copy(freeDiamond = 10, paidDiamond = 100)
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(ShopUiEvent.BuyClicked(EggGrade.RARE, Currency.DIAMOND))
        vm.onEvent(ShopUiEvent.ConfirmPurchase)
        assertEquals(0L, data.walletState.value.freeDiamond)
        assertEquals(80L, data.walletState.value.paidDiamond)
    }
}
