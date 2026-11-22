package com.dinohatchery.feature.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.PurchaseRepository
import com.dinohatchery.domain.billing.PaidDiamondCoordinator
import com.dinohatchery.domain.billing.PaidDiamondEvent
import com.dinohatchery.domain.usecase.LoadDiamondOffersUseCase
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.BuyEggResult
import com.dinohatchery.domain.model.BuyItemResult
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchOdds
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.usecase.BuyEggUseCase
import com.dinohatchery.domain.usecase.BuyItemUseCase
import com.dinohatchery.domain.usecase.GetHatchOddsUseCase
import com.dinohatchery.domain.usecase.PlaceEggUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 4.1 상점 — 알 상자 구매 (FN-SHOP-001).
 *
 * 가격 버튼 → (잔액 확인) → 구매 확인 팝업 → [BuyEggUseCase](한 트랜잭션: 재화 차감 + 알 지급)
 * → 구매 완료 팝업 → (부화대가 비어 있으면) [부화대에 올리기] → [PlaceEggUseCase] → 부화장 탭.
 * 모자라면 재화 부족 팝업 → [미니게임 하러 가기].
 *
 * 가속 아이템 (4.1.2): 가격 버튼 → 구매 확인 팝업 → [BuyItemUseCase] → 구매 완료 팝업 → [부화장에 가기].
 *
 * 화면에서 본 잔액은 안내용일 뿐이고, 실제로 살 수 있는지는 트랜잭션 안의 조건부 차감이 정한다.
 *
 * 유료 다이아 (4.1.3, FN-SHOP-004): 가격 버튼 → 구매 확인 팝업 → [PaidDiamondCoordinator.purchase](Google Play 결제 화면)
 * → 결제 결과는 앱 스코프의 코디네이터가 처리(지급·소비)하고 [PaidDiamondEvent] 로 알려 준다 → 완료·보류·취소·실패 팝업.
 * 상점을 열 때마다 못 받은 구매를 한 번 복구한다.
 */
@HiltViewModel
class ShopViewModel @Inject constructor(
    walletRepository: WalletRepository,
    incubatorRepository: IncubatorRepository,
    ownedDinosaurRepository: OwnedDinosaurRepository,
    itemRepository: ItemRepository,
    getHatchOdds: GetHatchOddsUseCase,
    private val buyEgg: BuyEggUseCase,
    private val buyItem: BuyItemUseCase,
    private val placeEgg: PlaceEggUseCase,
    private val soundManager: SoundManager,
    purchaseRepository: PurchaseRepository,
    authRepository: AuthRepository,
    private val loadDiamondOffers: LoadDiamondOffersUseCase,
    private val paidDiamonds: PaidDiamondCoordinator,
) : ViewModel() {

    private data class ScreenState(
        val oddsSheetGrade: EggGrade? = null,
        val dialog: ShopDialog? = null,
        val isBusy: Boolean = false,
        val diamondShelf: DiamondShelf = DiamondShelf.Loading,
    )

    private val screen = MutableStateFlow(ScreenState())

    /** 버튼을 눌렀을 때 읽는 최신 잔액. uiState 는 화면이 구독할 때만 흐르므로 따로 둔다. */
    private val wallet: StateFlow<Wallet?> = walletRepository.wallet
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    private val hatchOdds = MutableStateFlow<List<HatchOdds>>(emptyList())

    private val _effects = Channel<ShopEffect>(Channel.BUFFERED)

    /** 화면이 잠깐 멈춰 있어도(STARTED 아님) 이동 요청을 잃지 않도록 Channel 로 보낸다. */
    val effects: Flow<ShopEffect> = _effects.receiveAsFlow()

    private val oddsUi: Flow<Map<EggGrade, HatchOddsUi>> = combine(
        hatchOdds,
        ownedDinosaurRepository.ownedDinosaurs,
    ) { odds, owned ->
        val ownedIds = owned.filter { it.count > 0 }.map { it.speciesId }.toSet()
        odds.associate { it.grade to it.toUi(ownedIds) }
    }

    /** 보류 중인 구매의 다이아 수 + 게스트인지(4.1.3). */
    private val paidState: Flow<Pair<List<Long>, Boolean>> = combine(
        purchaseRepository.pending.map { list -> list.map { it.diamonds } }.onStart { emit(emptyList()) },
        authRepository.account.map { !it.isGoogle }.onStart { emit(true) },
    ) { pending, isGuest -> pending to isGuest }

    val uiState: StateFlow<ShopUiState> = combine(
        wallet,
        incubatorRepository.incubator.map { it.isEmpty }.onStart { emit(false) },
        oddsUi,
        itemRepository.items.onStart { emit(emptyMap()) },
        combine(screen, paidState) { s, paid -> s to paid },
    ) { wallet, incubatorEmpty, odds, items, (s, paid) ->
        val (pending, isGuest) = paid
        ShopUiState(
            wallet = wallet,
            odds = odds,
            oddsSheetGrade = s.oddsSheetGrade,
            dialog = s.dialog,
            isBusy = s.isBusy,
            isIncubatorEmpty = incubatorEmpty,
            items = items,
            diamondShelf = s.diamondShelf,
            pendingDiamonds = pending,
            isGuest = isGuest,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ShopUiState(),
    )

    init {
        viewModelScope.launch {
            // 카탈로그(앱 내장 파일) 오류면 확률 목록만 비워 두고 구매는 그대로 할 수 있다.
            hatchOdds.value = runCatching { getHatchOdds() }.getOrDefault(emptyList())
        }
        loadOffers()
        // 결제 직후 앱이 꺼졌거나 보류였던 구매가 끝났으면 여기서 받는다(앱 시작 때도 한 번 돈다).
        viewModelScope.launch { runCatching { paidDiamonds.recover() } }
        viewModelScope.launch { paidDiamonds.events.collect(::onPaidDiamondEvent) }
    }

    private fun loadOffers() {
        screen.update { it.copy(diamondShelf = DiamondShelf.Loading) }
        viewModelScope.launch {
            val offers = runCatching { loadDiamondOffers() }.getOrNull()
            val shelf = if (offers.isNullOrEmpty()) DiamondShelf.Unavailable else DiamondShelf.Ready(offers)
            screen.update { it.copy(diamondShelf = shelf) }
        }
    }

    private fun onBuyDiamondClicked(productId: String) {
        val s = screen.value
        if (s.isBusy || s.dialog != null) return
        val offer = (s.diamondShelf as? DiamondShelf.Ready)?.offers?.firstOrNull { it.productId == productId } ?: return
        screen.update { it.copy(dialog = ShopDialog.ConfirmDiamondPurchase(offer)) }
    }

    /** 확인 팝업을 닫고 Google Play 결제 화면을 띄운다. 결과는 [onPaidDiamondEvent] 로 온다. */
    private fun onConfirmDiamondPurchase(confirm: ShopDialog.ConfirmDiamondPurchase) {
        screen.update { it.copy(isBusy = true, dialog = null) }
        viewModelScope.launch {
            runCatching { paidDiamonds.purchase(confirm.offer.productId) }
            screen.update { it.copy(isBusy = false) }
        }
    }

    private fun onPaidDiamondEvent(event: PaidDiamondEvent) {
        val dialog = when (event) {
            is PaidDiamondEvent.Granted -> {
                soundManager.play(SoundEffect.PurchaseOk)
                ShopDialog.DiamondPurchased(event.diamonds, event.recovered)
            }
            is PaidDiamondEvent.Pending -> ShopDialog.DiamondPending(event.diamonds)
            PaidDiamondEvent.Canceled -> ShopDialog.DiamondCanceled
            PaidDiamondEvent.Failed -> ShopDialog.DiamondFailed
        }
        screen.update { it.copy(dialog = dialog) }
    }

    fun onEvent(event: ShopUiEvent) {
        when (event) {
            is ShopUiEvent.BuyClicked -> onBuyClicked(event.grade, event.currency)
            ShopUiEvent.ConfirmPurchase -> onConfirmPurchase()
            ShopUiEvent.DismissDialog -> if (!screen.value.isBusy) screen.update { it.copy(dialog = null) }
            ShopUiEvent.PlaceOnIncubator -> onPlaceOnIncubator()
            is ShopUiEvent.OpenOdds -> screen.update { it.copy(oddsSheetGrade = event.grade) }
            ShopUiEvent.DismissOdds -> screen.update { it.copy(oddsSheetGrade = null) }
            is ShopUiEvent.BuyItemClicked -> onBuyItemClicked(event.type)
            ShopUiEvent.GoHatchery -> onGoHatchery()
            is ShopUiEvent.BuyDiamondClicked -> onBuyDiamondClicked(event.productId)
            ShopUiEvent.RetryDiamondOffers -> loadOffers()
        }
    }

    private fun onBuyItemClicked(type: ItemType) {
        val s = screen.value
        if (s.isBusy || s.dialog != null) return
        val price = GameConfig.ItemPrice.forType(type) ?: return // 부화 망치는 팔지 않는다.
        val current = wallet.value ?: return
        val dialog = if (current.canAfford(price)) {
            ShopDialog.ConfirmItemPurchase(type, price)
        } else {
            ShopDialog.NotEnough(price, current.shortfallFor(price))
        }
        screen.update { it.copy(dialog = dialog) }
    }

    private fun onConfirmItemPurchase(confirm: ShopDialog.ConfirmItemPurchase) {
        screen.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val dialog = when (val result = runCatching { buyItem(confirm.type) }.getOrNull()) {
                is BuyItemResult.Purchased -> {
                    soundManager.play(SoundEffect.Coin)
                    ShopDialog.ItemPurchased(result.type)
                }
                is BuyItemResult.NotEnough -> ShopDialog.NotEnough(result.price, result.shortfall)
                null -> ShopDialog.PurchaseFailed
            }
            screen.update { it.copy(isBusy = false, dialog = dialog) }
        }
    }

    private fun onGoHatchery() {
        if (screen.value.dialog !is ShopDialog.ItemPurchased) return
        screen.update { it.copy(dialog = null) }
        viewModelScope.launch { _effects.send(ShopEffect.NavigateToHatchery) }
    }

    private fun onBuyClicked(grade: EggGrade, currency: Currency) {
        val s = screen.value
        if (s.isBusy || s.dialog != null) return
        val price = GameConfig.EggPrice.forGrade(grade).firstOrNull { it.currency == currency } ?: return
        val current = wallet.value ?: return // 불러오기 전에는 누른 것을 무시한다.
        val dialog = if (current.canAfford(price)) {
            ShopDialog.ConfirmPurchase(grade, price)
        } else {
            // 결정: 확인 팝업까지 가지 않고 바로 알려 준다(아이가 "살게요" 를 누른 뒤 실망하지 않게).
            ShopDialog.NotEnough(price, current.shortfallFor(price))
        }
        screen.update { it.copy(dialog = dialog) }
    }

    private fun onConfirmPurchase() {
        val s = screen.value
        if (s.isBusy) return // "살게요" 연타 → 한 번만 산다.
        val diamondConfirm = s.dialog as? ShopDialog.ConfirmDiamondPurchase
        if (diamondConfirm != null) {
            onConfirmDiamondPurchase(diamondConfirm)
            return
        }
        val itemConfirm = s.dialog as? ShopDialog.ConfirmItemPurchase
        if (itemConfirm != null) {
            onConfirmItemPurchase(itemConfirm)
            return
        }
        val confirm = s.dialog as? ShopDialog.ConfirmPurchase ?: return
        screen.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val dialog = when (val result = runCatching { buyEgg(confirm.grade, confirm.price.currency) }.getOrNull()) {
                is BuyEggResult.Purchased -> {
                    soundManager.play(SoundEffect.Coin)
                    ShopDialog.Purchased(result.egg)
                }
                // 확인 팝업을 띄운 뒤 잔액이 줄었으면(다른 곳에서 썼다면) 트랜잭션이 막는다.
                is BuyEggResult.NotEnough -> ShopDialog.NotEnough(result.price, result.shortfall)
                null -> ShopDialog.PurchaseFailed
            }
            screen.update { it.copy(isBusy = false, dialog = dialog) }
        }
    }

    private fun onPlaceOnIncubator() {
        val s = screen.value
        val purchased = s.dialog as? ShopDialog.Purchased ?: return
        if (s.isBusy) return
        // 팝업은 바로 닫는다. 올리는 순간 부화대가 차서 팝업 문구가 "부화 중인 알이 있어요" 로 깜빡이지 않게.
        screen.update { it.copy(isBusy = true, dialog = null) }
        viewModelScope.launch {
            // 결정: 그 사이 부화대에 다른 알이 올라갔어도(INCUBATOR_BUSY) 부화장으로 간다. 산 알은 보유 알 목록에 있다.
            runCatching { placeEgg(purchased.egg.eggId) }
            screen.update { it.copy(isBusy = false) }
            _effects.send(ShopEffect.NavigateToHatchery)
        }
    }

    private fun HatchOdds.toUi(ownedIds: Set<String>) = HatchOddsUi(
        grade = grade,
        chancePercentEach = chancePercentEach,
        species = species.map {
            OddsSpeciesUi(speciesId = it.id, name = it.nameKo, owned = it.id in ownedIds)
        },
        duplicateRefund = GameConfig.DuplicateRefund.forGrade(grade),
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
