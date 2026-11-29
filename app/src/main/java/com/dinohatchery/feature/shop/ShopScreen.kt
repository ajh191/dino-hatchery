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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
import com.dinohatchery.domain.affection.AffectionCalculator
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.feature.shop.component.BoostItemCard
import com.dinohatchery.feature.shop.component.EggBoxCard
import com.dinohatchery.feature.shop.component.HatchHammerNoteCard
import com.dinohatchery.feature.shop.component.HatchOddsSheet
import com.dinohatchery.core.designsystem.dino.DinoSprites
import com.dinohatchery.feature.shop.component.ShopDialogHost
import kotlinx.serialization.Serializable

/**
 * 4.0 상점 / 탐험 (하단 탭 4).
 * 결정(D-266): 탐험은 하단 탭으로 옮겼다(예전 D-011 의 [상점][탐험] 세그먼트는 없앴다). 이 화면은 상점만 보여 준다.
 */
@Serializable
data object ShopRoute

/**
 * @param onGoMiniGame 재화 부족 팝업의 [미니게임 하러 가기].
 * @param onGoHatchery 산 알을 부화대에 올린 뒤 / 아이템 구매 후 [부화장에 가기] → 부화장 탭으로.
 * @param focusRequest 다른 화면이 요청한 "바로 보여 줄 곳"(예: 가속 아이템). 읽을 때마다 최신 값.
 * @param onFocusHandled 요청한 곳으로 옮긴 뒤 부른다(같은 요청을 두 번 처리하지 않게).
 * @param onGoMissions 다이아 부족 팝업의 [미션 보러 가기] → 6.0 일일 미션.
 */
fun NavGraphBuilder.shopScreen(
    onGoMiniGame: () -> Unit,
    onGoMissions: () -> Unit = {},
    onGoHatchery: () -> Unit,
    focusRequest: () -> ShopFocus? = { null },
    onFocusHandled: () -> Unit = {},
) {
    composable<ShopRoute> {
        ShopScreen(
            onGoMiniGame = onGoMiniGame,
            onGoHatchery = onGoHatchery,
            focus = focusRequest(),
            onFocusHandled = onFocusHandled,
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
    onGoMissions: () -> Unit = {},
    viewModel: ShopViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // FN-MAIN-004: 부화장 "상점에서 구매할까요?" → [상점에 가기] 로 오면 가속 아이템 목록을 바로 보여 준다.
    val currentOnFocusHandled by rememberUpdatedState(onFocusHandled)
    LaunchedEffect(focus) {
        if (focus == null) return@LaunchedEffect
        when (focus) {
            ShopFocus.BOOST_ITEMS -> listState.scrollToItem(ShopListIndex.boostItemsHeader(uiState.eggBoxes.size))
            ShopFocus.SNACKS -> listState.scrollToItem(
                ShopListIndex.snacksHeader(uiState.eggBoxes.size, uiState.boostItems.size),
            )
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
    )
}

@Composable
fun ShopContent(
    uiState: ShopUiState,
    onEvent: (ShopUiEvent) -> Unit,
    onGoMiniGame: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onGoMissions: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize()) {
        // 다른 탭(부화장·도감·미니게임·탐험)처럼 맨 위에 화면 제목.
        Text(
            text = stringResource(R.string.screen_shop),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceM),
        )
        ShopList(
            uiState = uiState,
            onEvent = onEvent,
            listState = listState,
            modifier = Modifier.weight(1f),
        )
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
        )
    }
}

/**
 * 상점 목록의 항목 순서: [알 상자 제목] [알 상자 × N] [가속 아이템 제목] [아이템 × M] [부화 망치 안내]
 * [간식 제목] [간식 × 3].
 */
internal object ShopListIndex {
    fun boostItemsHeader(eggBoxCount: Int): Int = 1 + eggBoxCount

    fun snacksHeader(eggBoxCount: Int, boostItemCount: Int): Int = boostItemsHeader(eggBoxCount) + 1 + boostItemCount + 1
}

/**
 * 4.1.1 알 상자 3종 + 4.1.2 가속 아이템(자동 망치·부화 물약) + 부화 망치 안내 + 간식 3종(16-5).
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
        item(key = SNACKS_HEADER_KEY) {
            SectionHeader(
                title = stringResource(R.string.shop_snack_section_title),
                description = stringResource(R.string.shop_snack_section_desc),
                modifier = Modifier.padding(top = DinoDimens.SpaceM),
            )
        }
        items(uiState.snackItems, key = { "item_${it.type.name}" }) { item ->
            BoostItemCard(
                item = item,
                owned = uiState.items[item.type],
                affordable = uiState.canAfford(item.price),
                onBuy = { onEvent(ShopUiEvent.BuyItemClicked(item.type)) },
                eaters = Snack.of(item.type)?.let(AffectionCalculator::dietsThatEat),
            )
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

/** 간식 제목 키. */
const val SNACKS_HEADER_KEY = "snacks_header"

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
private fun ShopPreview(uiState: ShopUiState) {
    DinoTheme {
        ShopContent(
            uiState = uiState,
            onEvent = {},
            onGoMiniGame = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopPreview() {
    ShopPreview(ShopUiState(wallet = Wallet(gold = 1_000, diamond = 50), odds = PreviewOdds))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopRichPreview() {
    ShopPreview(ShopUiState(wallet = Wallet(gold = 12_000, diamond = 500), odds = PreviewOdds))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ShopPurchasedPreview() {
    ShopPreview(
        ShopUiState(
            wallet = Wallet(gold = 500, diamond = 50),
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
                wallet = Wallet(gold = 1_000, diamond = 50),
                odds = PreviewOdds,
                items = mapOf(ItemType.AUTO_HAMMER to 0, ItemType.POTION to 1, ItemType.HATCH_HAMMER to 2),
            ),
            onEvent = {},
            onGoMiniGame = {},
            listState = listState,
        )
    }
}
