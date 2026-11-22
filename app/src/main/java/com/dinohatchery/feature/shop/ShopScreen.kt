package com.dinohatchery.feature.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.feature.shop.component.BoostItemCard
import com.dinohatchery.feature.shop.component.DIAMOND_SECTION_HEADER_KEY
import com.dinohatchery.feature.shop.component.DiamondOfferCard
import com.dinohatchery.feature.shop.component.DiamondSectionHeader
import com.dinohatchery.feature.shop.component.DiamondShelfNote
import com.dinohatchery.feature.shop.component.PendingDiamondNote
import com.dinohatchery.feature.shop.component.EggBoxCard
import com.dinohatchery.feature.shop.component.HatchHammerNoteCard
import com.dinohatchery.feature.shop.component.HatchOddsSheet
import com.dinohatchery.feature.expedition.ExpeditionContent
import com.dinohatchery.feature.expedition.ExpeditionScreen
import com.dinohatchery.core.designsystem.dino.DinoSprites
import com.dinohatchery.feature.expedition.ExpeditionUiState
import com.dinohatchery.feature.expedition.DestinationCardUi
import com.dinohatchery.feature.shop.component.ShopDialogHost
import kotlinx.serialization.Serializable

/**
 * 4.0 상점 / 탐험 (하단 탭 4).
 * 결정(D-011): [상점][탐험] 세그먼트는 이 화면 내부 상태로 전환한다(탐험 UI 는 feature/expedition 에 둔다).
 * [탐험] 세그먼트는 탐험 화면(ExpeditionScreen, 자체 ViewModel)을 그대로 넣는다.
 */
@Serializable
data object ShopRoute

/**
 * @param onGoMiniGame 재화 부족 팝업의 [미니게임 하러 가기].
 * @param onGoHatchery 산 알을 부화대에 올린 뒤 / 아이템 구매 후 [부화장에 가기] → 부화장 탭으로.
 * @param focusRequest 다른 화면이 요청한 "바로 보여 줄 곳"(예: 가속 아이템). 읽을 때마다 최신 값.
 * @param onFocusHandled 요청한 곳으로 옮긴 뒤 부른다(같은 요청을 두 번 처리하지 않게).
 * @param onOpenExpeditionSetup 탐험지 카드의 [탐험 보내기] → 탐험 준비 화면.
 * @param onGoMissions 다이아 부족 팝업의 [미션 보러 가기] → 6.0 일일 미션.
 */
fun NavGraphBuilder.shopScreen(
    onGoMiniGame: () -> Unit,
    onGoMissions: () -> Unit = {},
    onGoHatchery: () -> Unit,
    focusRequest: () -> ShopFocus? = { null },
    onFocusHandled: () -> Unit = {},
    onOpenExpeditionSetup: (destinationId: String) -> Unit = {},
) {
    composable<ShopRoute> {
        ShopScreen(
            onGoMiniGame = onGoMiniGame,
            onGoHatchery = onGoHatchery,
            focus = focusRequest(),
            onFocusHandled = onFocusHandled,
            onOpenExpeditionSetup = onOpenExpeditionSetup,
            onGoMissions = onGoMissions,
        )
    }
}

@Composable
fun ShopScreen(
    onGoMiniGame: () -> Unit,
    onGoHatchery: () -> Unit,
    modifier: Modifier = Modifier,
    focus: ShopFocus? = null,
    onFocusHandled: () -> Unit = {},
    onOpenExpeditionSetup: (destinationId: String) -> Unit = {},
    onGoMissions: () -> Unit = {},
    viewModel: ShopViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // 세그먼트는 화면에만 의미 있는 상태라 ViewModel 에 두지 않는다. 탐험 준비에 다녀와도 rememberSaveable 로 [탐험] 이 유지된다.
    var segment by rememberSaveable { mutableStateOf(ShopSegment.SHOP) }
    val listState = rememberLazyListState()

    // FN-MAIN-004: 부화장 "상점에서 구매할까요?" → [상점에 가기] 로 오면 가속 아이템 목록을 바로 보여 준다.
    val currentOnFocusHandled by rememberUpdatedState(onFocusHandled)
    LaunchedEffect(focus) {
        if (focus == null) return@LaunchedEffect
        segment = ShopSegment.SHOP
        when (focus) {
            ShopFocus.BOOST_ITEMS -> listState.scrollToItem(ShopListIndex.boostItemsHeader(uiState.eggBoxes.size))
        }
        currentOnFocusHandled()
    }

    val currentOnGoHatchery by rememberUpdatedState(onGoHatchery)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    ShopEffect.NavigateToHatchery -> currentOnGoHatchery()
                }
            }
        }
    }

    ShopContent(
        uiState = uiState,
        segment = segment,
        onSegmentSelected = { segment = it },
        onEvent = viewModel::onEvent,
        onGoMiniGame = {
            viewModel.onEvent(ShopUiEvent.DismissDialog)
            onGoMiniGame()
        },
        onGoMissions = {
            viewModel.onEvent(ShopUiEvent.DismissDialog)
            onGoMissions()
        },
        listState = listState,
        modifier = modifier,
        expeditionContent = { contentModifier ->
            ExpeditionScreen(onOpenSetup = onOpenExpeditionSetup, modifier = contentModifier)
        },
    )
}

/** @param expeditionContent [탐험] 세그먼트에 그릴 화면. 미리보기에서는 가짜 상태로 바꿔 끼운다. */
@Composable
fun ShopContent(
    uiState: ShopUiState,
    segment: ShopSegment,
    onSegmentSelected: (ShopSegment) -> Unit,
    onEvent: (ShopUiEvent) -> Unit,
    onGoMiniGame: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    expeditionContent: @Composable (Modifier) -> Unit = {},
    onGoMissions: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize()) {
        ShopSegmentRow(
            selected = segment,
            onSelected = onSegmentSelected,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceM),
        )
        when (segment) {
            ShopSegment.SHOP -> ShopList(
                uiState = uiState,
                onEvent = onEvent,
                listState = listState,
                modifier = Modifier.weight(1f),
            )
            // FN-SHOP-003 탐험대 파견.
            ShopSegment.EXPEDITION -> expeditionContent(Modifier.weight(1f))
        }
    }

    uiState.openOdds?.let { odds ->
        HatchOddsSheet(odds = odds, onDismiss = { onEvent(ShopUiEvent.DismissOdds) })
    }
    uiState.dialog?.let { dialog ->
        ShopDialogHost(
            dialog = dialog,
            wallet = uiState.wallet,
            isIncubatorEmpty = uiState.isIncubatorEmpty,
            onConfirmPurchase = { onEvent(ShopUiEvent.ConfirmPurchase) },
            onPlaceOnIncubator = { onEvent(ShopUiEvent.PlaceOnIncubator) },
            onGoHatchery = { onEvent(ShopUiEvent.GoHatchery) },
            itemCount = { uiState.items[it] },
            onGoMiniGame = onGoMiniGame,
            onDismiss = { onEvent(ShopUiEvent.DismissDialog) },
            onGoMissions = onGoMissions,
            isGuest = uiState.isGuest,
        )
    }
}

@Composable
private fun ShopSegmentRow(
    selected: ShopSegment,
    onSelected: (ShopSegment) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        ShopSegment.entries.forEachIndexed { index, item ->
            SegmentedButton(
                selected = item == selected,
                onClick = { onSelected(item) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ShopSegment.entries.size),
                modifier = Modifier.heightIn(min = DinoDimens.MinTouchTarget),
                label = {
                    Text(
                        text = stringResource(
                            when (item) {
                                ShopSegment.SHOP -> R.string.shop_segment_shop
                                ShopSegment.EXPEDITION -> R.string.shop_segment_expedition
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
            )
        }
    }
}

/** 상점 목록의 항목 순서: [알 상자 제목] [알 상자 × N] [가속 아이템 제목] [아이템 × M] [부화 망치 안내] [다이아 칸]. */
internal object ShopListIndex {
    fun boostItemsHeader(eggBoxCount: Int): Int = 1 + eggBoxCount
}

/**
 * 4.1.1 알 상자 3종 + 4.1.2 가속 아이템(자동 망치·부화 물약) + 부화 망치 안내 + 4.1.3 다이아(유료, FN-SHOP-004).
 * 결정(D-240): 결제 버튼은 상점 맨 아래 다이아 칸에만 둔다(명세 9절). 맨 위에 두지 않아 알·아이템을 먼저 보게 한다.
 */
@Composable
private fun ShopList(
    uiState: ShopUiState,
    onEvent: (ShopUiEvent) -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(start = DinoDimens.SpaceL, end = DinoDimens.SpaceL, bottom = DinoDimens.SpaceXL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
    ) {
        item(key = "egg_header") {
            SectionHeader(
                title = stringResource(R.string.shop_egg_section_title),
                description = stringResource(R.string.shop_egg_section_desc),
            )
        }
        items(uiState.eggBoxes, key = { it.grade.name }) { box ->
            EggBoxCard(
                box = box,
                speciesCount = uiState.odds[box.grade]?.speciesCount,
                chancePercentEach = uiState.odds[box.grade]?.chancePercentEach,
                canAfford = uiState::canAfford,
                onBuy = { currency -> onEvent(ShopUiEvent.BuyClicked(box.grade, currency)) },
                onViewOdds = { onEvent(ShopUiEvent.OpenOdds(box.grade)) },
            )
        }
        item(key = BOOST_ITEMS_HEADER_KEY) {
            SectionHeader(
                title = stringResource(R.string.shop_item_section_title),
                description = stringResource(R.string.shop_item_section_desc),
                modifier = Modifier.padding(top = DinoDimens.SpaceM),
            )
        }
        items(uiState.boostItems, key = { "item_${it.type.name}" }) { item ->
            BoostItemCard(
                item = item,
                owned = uiState.items[item.type],
                affordable = uiState.canAfford(item.price),
                onBuy = { onEvent(ShopUiEvent.BuyItemClicked(item.type)) },
            )
        }
        item(key = "hatch_hammer_note") {
            HatchHammerNoteCard(owned = uiState.items[ItemType.HATCH_HAMMER])
        }
        // 4.1.3 다이아 (FN-SHOP-004): 맨 위 "어른과 함께 사요" 안내 → 상품(Play 가격) → 보류 중인 결제 안내.
        item(key = DIAMOND_SECTION_HEADER_KEY) {
            DiamondSectionHeader(modifier = Modifier.padding(top = DinoDimens.SpaceM))
        }
        when (val shelf = uiState.diamondShelf) {
            DiamondShelf.Loading, DiamondShelf.Unavailable -> item(key = "diamond_note") {
                DiamondShelfNote(
                    loading = shelf == DiamondShelf.Loading,
                    onRetry = { onEvent(ShopUiEvent.RetryDiamondOffers) },
                )
            }
            is DiamondShelf.Ready -> items(shelf.offers, key = { "diamond_${it.productId}" }) { offer ->
                DiamondOfferCard(
                    offer = offer,
                    enabled = !uiState.isBusy,
                    onBuy = { onEvent(ShopUiEvent.BuyDiamondClicked(offer.productId)) },
                )
            }
        }
        items(uiState.pendingDiamonds.size, key = { "diamond_pending_$it" }) { i ->
            PendingDiamondNote(diamonds = uiState.pendingDiamonds[i])
        }
    }
}

@Composable
private fun SectionHeader(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 테스트에서 가속 아이템 제목을 찾을 때 쓰는 키. */
const val BOOST_ITEMS_HEADER_KEY = "boost_items_header"

// ─── 미리보기 (가짜 UiState) ───

private val PreviewOdds: Map<EggGrade, HatchOddsUi> = EggGrade.entries.associateWith { grade ->
    val count = when (grade) {
        EggGrade.COMMON -> 14
        EggGrade.RARE -> 11
        EggGrade.LEGENDARY -> 5
    }
    HatchOddsUi(
        grade = grade,
        chancePercentEach = 100.0 / count,
        species = List(count) { OddsSpeciesUi(DinoSprites.all[it].speciesId, "공룡 $it", owned = it == 0) },
        duplicateRefund = Reward.Gold(50),
    )
}

@Composable
private fun ShopPreview(uiState: ShopUiState, segment: ShopSegment = ShopSegment.SHOP) {
    DinoTheme {
        ShopContent(
            uiState = uiState,
            segment = segment,
            onSegmentSelected = {},
            onEvent = {},
            onGoMiniGame = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopPreview() {
    ShopPreview(ShopUiState(wallet = Wallet(gold = 1_000, freeDiamond = 50), odds = PreviewOdds))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopRichPreview() {
    ShopPreview(ShopUiState(wallet = Wallet(gold = 12_000, freeDiamond = 500), odds = PreviewOdds))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopPurchasedPreview() {
    ShopPreview(
        ShopUiState(
            wallet = Wallet(gold = 500, freeDiamond = 50),
            odds = PreviewOdds,
            isIncubatorEmpty = true,
            dialog = ShopDialog.Purchased(
                Egg(eggId = 3, grade = EggGrade.COMMON, colorVariant = 2, source = EggSource.SHOP, acquiredAt = 0),
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopBoostItemsPreview() {
    DinoTheme {
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = ShopListIndex.boostItemsHeader(3))
        ShopContent(
            uiState = ShopUiState(
                wallet = Wallet(gold = 1_000, freeDiamond = 50),
                odds = PreviewOdds,
                items = mapOf(ItemType.AUTO_HAMMER to 0, ItemType.POTION to 1, ItemType.HATCH_HAMMER to 2),
            ),
            segment = ShopSegment.SHOP,
            onSegmentSelected = {},
            onEvent = {},
            onGoMiniGame = {},
            listState = listState,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopExpeditionPreview() {
    DinoTheme {
        ShopContent(
            uiState = ShopUiState(wallet = Wallet(gold = 1_000, freeDiamond = 50)),
            segment = ShopSegment.EXPEDITION,
            onSegmentSelected = {},
            onEvent = {},
            onGoMiniGame = {},
            expeditionContent = { contentModifier ->
                ExpeditionContent(
                    uiState = ExpeditionUiState(
                        isLoading = false,
                        cards = listOf(
                            DestinationCardUi.Idle("volcano"),
                            DestinationCardUi.Idle("ancient_forest"),
                            DestinationCardUi.Idle("coastal_cliff"),
                        ),
                    ),
                    onEvent = {},
                    onOpenSetup = {},
                    modifier = contentModifier,
                )
            },
        )
    }
}
