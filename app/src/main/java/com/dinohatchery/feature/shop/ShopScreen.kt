package com.dinohatchery.feature.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.dinohatchery.core.designsystem.component.ScreenPlaceholder
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.feature.shop.component.EggBoxCard
import com.dinohatchery.feature.shop.component.HatchOddsSheet
import com.dinohatchery.feature.shop.component.ShopDialogHost
import kotlinx.serialization.Serializable

/**
 * 4.0 상점 / 탐험 (하단 탭 4).
 * 결정(D-011): [상점][탐험] 세그먼트는 이 화면 내부 상태로 전환한다(탐험 UI 는 feature/expedition 에 둔다).
 */
@Serializable
data object ShopRoute

/**
 * @param onGoMiniGame 재화 부족 팝업의 [미니게임 하러 가기].
 * @param onGoHatchery 산 알을 부화대에 올린 뒤 부화장 탭으로.
 */
fun NavGraphBuilder.shopScreen(
    onGoMiniGame: () -> Unit,
    onGoHatchery: () -> Unit,
) {
    composable<ShopRoute> { ShopScreen(onGoMiniGame = onGoMiniGame, onGoHatchery = onGoHatchery) }
}

@Composable
fun ShopScreen(
    onGoMiniGame: () -> Unit,
    onGoHatchery: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShopViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // 탐험(FN-SHOP-003)이 생기기 전까지 세그먼트는 화면에만 의미 있는 상태라 ViewModel 에 두지 않는다.
    var segment by rememberSaveable { mutableStateOf(ShopSegment.SHOP) }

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
        modifier = modifier,
    )
}

@Composable
fun ShopContent(
    uiState: ShopUiState,
    segment: ShopSegment,
    onSegmentSelected: (ShopSegment) -> Unit,
    onEvent: (ShopUiEvent) -> Unit,
    onGoMiniGame: () -> Unit,
    modifier: Modifier = Modifier,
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
            ShopSegment.SHOP -> EggShop(uiState = uiState, onEvent = onEvent, modifier = Modifier.weight(1f))
            // FN-SHOP-003 탐험대 파견은 P2 단계에서 만든다.
            ShopSegment.EXPEDITION -> ScreenPlaceholder(
                title = stringResource(R.string.screen_expedition),
                modifier = Modifier.weight(1f),
            )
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
            onGoMiniGame = onGoMiniGame,
            onDismiss = { onEvent(ShopUiEvent.DismissDialog) },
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

/** 4.1.1 알 상자 3종. 가속 아이템(4.1.2)·광고 보상(4.1.3)은 P1 단계에서 이 목록 아래에 붙인다. */
@Composable
private fun EggShop(
    uiState: ShopUiState,
    onEvent: (ShopUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = DinoDimens.SpaceL, end = DinoDimens.SpaceL, bottom = DinoDimens.SpaceXL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
    ) {
        item(key = "egg_header") {
            Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Text(
                    text = stringResource(R.string.shop_egg_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.shop_egg_section_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(uiState.eggBoxes, key = { it.grade.name }) { box ->
            EggBoxCard(
                box = box,
                speciesCount = uiState.odds[box.grade]?.speciesCount,
                canAfford = uiState::canAfford,
                onBuy = { currency -> onEvent(ShopUiEvent.BuyClicked(box.grade, currency)) },
                onViewOdds = { onEvent(ShopUiEvent.OpenOdds(box.grade)) },
            )
        }
    }
}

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
        species = List(count) { OddsSpeciesUi("dino_$it", "공룡 $it", "dino_velociraptor", owned = it == 0) },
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
private fun ShopExpeditionPreview() {
    ShopPreview(ShopUiState(wallet = Wallet(gold = 1_000, diamond = 50)), segment = ShopSegment.EXPEDITION)
}
