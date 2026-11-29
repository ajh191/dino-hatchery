package com.dinohatchery.feature.shop

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet

/** 4.1.1 알 상자 한 종류. [prices] 는 "이 중 하나로 사기" 선택지(희귀 알 = 골드 또는 다이아). */
data class EggBoxUi(
    val grade: EggGrade,
    val prices: List<CurrencyAmount>,
    val requiredTaps: Int,
) {
    companion object {
        /** 가격·탭 수는 GameConfig 가 정한다. 화면은 데이터를 불러오기 전에도 상자 3개를 그릴 수 있다. */
        val ALL: List<EggBoxUi> = EggGrade.entries.map { grade ->
            EggBoxUi(
                grade = grade,
                prices = GameConfig.EggPrice.forGrade(grade),
                requiredTaps = GameConfig.Egg.requiredTaps(grade),
            )
        }
    }
}

/** 4.1.2 상점에서 파는 가속 아이템 하나. 가격은 GameConfig 가 정한다. */
data class BoostItemShopUi(
    val type: ItemType,
    val price: CurrencyAmount,
) {
    companion object {
        /** 자동 망치·부화 물약. 부화 망치는 팔지 않는다(D-018). */
        val ALL: List<BoostItemShopUi> = GameConfig.ItemPrice.FOR_SALE.map { type ->
            BoostItemShopUi(type = type, price = requireNotNull(GameConfig.ItemPrice.forType(type)))
        }

        /** 16-5 간식 3종(나뭇잎·고기·열매). 가속 아이템과 같은 카드·구매 흐름을 쓴다(D-288). */
        val SNACKS: List<BoostItemShopUi> = GameConfig.ItemPrice.SNACKS_FOR_SALE.map { type ->
            BoostItemShopUi(type = type, price = requireNotNull(GameConfig.ItemPrice.forType(type)))
        }
    }
}

/** 상점 안에서 바로 보여 줄 곳. 다른 화면에서 상점으로 올 때 함께 넘긴다. */
enum class ShopFocus {
    /** 4.1.2 가속 아이템 목록 (부화장의 "상점에서 구매할까요?" → [상점에 가기]). */
    BOOST_ITEMS,

    /** 16-5 간식 목록 (도감 상세 간식 고르기의 [상점에서 사기]). */
    SNACKS,
}

/** 확률 공개 목록의 공룡 한 마리. 결정: 확률 공개가 우선이라 아직 못 만난 공룡도 이름은 보여 주고 그림만 실루엣. */
data class OddsSpeciesUi(
    val speciesId: String,
    val name: String,
    val owned: Boolean,
)

/** 한 등급 알의 확률 공개 (명세 9절). 모든 공룡이 [chancePercentEach] 로 같다(균등 랜덤). */
data class HatchOddsUi(
    val grade: EggGrade,
    val chancePercentEach: Double,
    val species: List<OddsSpeciesUi>,
    /** 이미 있는 공룡이 나오면 돌려받는 보상 (FN-MAIN-003). */
    val duplicateRefund: Reward,
) {
    val speciesCount: Int get() = species.size
    val ownedCount: Int get() = species.count { it.owned }
}

/** 상점 팝업. 한 번에 하나만 뜬다. */
sealed interface ShopDialog {
    /** 구매 확인. */
    data class ConfirmPurchase(val grade: EggGrade, val price: CurrencyAmount) : ShopDialog

    /** 재화 부족 → [미니게임 하러 가기]. */
    data class NotEnough(val price: CurrencyAmount, val shortfall: Long) : ShopDialog

    /** 구매 완료. 부화대가 비어 있으면 [부화대에 올리기] 바로가기가 함께 보인다. */
    data class Purchased(val egg: Egg) : ShopDialog

    /** 4.1.2 가속 아이템 구매 확인. */
    data class ConfirmItemPurchase(val type: ItemType, val price: CurrencyAmount) : ShopDialog

    /** 4.1.2 가속 아이템 구매 완료 → [부화장에 가기] 바로가기. 간식이면 [확인] 만(도감에서 준다). */
    data class ItemPurchased(val type: ItemType) : ShopDialog

    /** 저장에 실패해서 사지 못했다(재화도 그대로). */
    data object PurchaseFailed : ShopDialog
}

/** 4.1 상점 화면 상태. */
data class ShopUiState(
    /** null 이면 아직 재화를 불러오는 중. */
    val wallet: Wallet? = null,
    val eggBoxes: List<EggBoxUi> = EggBoxUi.ALL,
    /** 등급별 확률 공개. 카탈로그를 읽기 전에는 비어 있다. */
    val odds: Map<EggGrade, HatchOddsUi> = emptyMap(),
    /** 확률 공개 바텀시트를 연 등급. null 이면 닫혀 있다. */
    val oddsSheetGrade: EggGrade? = null,
    val dialog: ShopDialog? = null,
    /** 구매·부화대 올리기를 처리하는 중. 이 동안 버튼 입력은 무시한다(두 번 사기 방지). */
    val isBusy: Boolean = false,
    /** 부화대가 비어 있다 → 구매 완료 팝업에 [부화대에 올리기] 바로가기. */
    val isIncubatorEmpty: Boolean = false,
    val boostItems: List<BoostItemShopUi> = BoostItemShopUi.ALL,
    val snackItems: List<BoostItemShopUi> = BoostItemShopUi.SNACKS,
    /** 가속 아이템 보유 수량. 불러오기 전에는 비어 있다(수량 문구를 숨긴다). */
    val items: Map<ItemType, Int> = emptyMap(),
) {
    val isLoading: Boolean get() = wallet == null

    val openOdds: HatchOddsUi? get() = oddsSheetGrade?.let(odds::get)

    fun canAfford(price: CurrencyAmount): Boolean = wallet?.canAfford(price) == true
}

/** 화면 → ViewModel. */
sealed interface ShopUiEvent {
    /** 알 상자의 가격 버튼을 눌렀다. 살 수 있으면 확인 팝업, 모자라면 재화 부족 팝업. */
    data class BuyClicked(val grade: EggGrade, val currency: Currency) : ShopUiEvent

    data object ConfirmPurchase : ShopUiEvent
    data object DismissDialog : ShopUiEvent

    /** 구매 완료 팝업의 [부화대에 올리기]. */
    data object PlaceOnIncubator : ShopUiEvent

    data class OpenOdds(val grade: EggGrade) : ShopUiEvent
    data object DismissOdds : ShopUiEvent

    /** 4.1.2 가속 아이템의 가격 버튼. 살 수 있으면 확인 팝업, 모자라면 재화 부족 팝업. */
    data class BuyItemClicked(val type: ItemType) : ShopUiEvent

    /** 아이템 구매 완료 팝업의 [부화장에 가기]. */
    data object GoHatchery : ShopUiEvent
}

/** ViewModel → 화면 일회성 이동. */
sealed interface ShopEffect {
    /** 산 알을 부화대에 올렸다 → 부화장 탭으로. */
    data object NavigateToHatchery : ShopEffect
}
