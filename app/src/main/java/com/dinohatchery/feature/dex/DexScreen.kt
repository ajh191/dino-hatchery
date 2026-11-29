package com.dinohatchery.feature.dex

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.DexFilter
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.feature.dex.component.CollectionProgressHeader
import com.dinohatchery.feature.dex.component.DexCard
import com.dinohatchery.feature.dex.component.DexFilterBar
import com.dinohatchery.feature.dex.component.DexFilterEmpty
import com.dinohatchery.feature.dex.component.DexFilterResultLine
import com.dinohatchery.feature.dex.component.DexQuizButton
import com.dinohatchery.feature.dex.component.DexRewardsButton
import kotlinx.serialization.Serializable

/** 2.0 공룡 도감 (하단 탭 2). */
@Serializable
data object DexRoute

/** 2.2 공룡 상세. 탭 밖 화면이라 하단 탭 없이 자체 상단 바(뒤로 가기)를 가진다 (D-008). */
@Serializable
data class DexDetailRoute(val speciesId: String)

/**
 * 상세 열기. 결정: 도감 목록 위에는 상세를 하나만 둔다(popUpTo 도감 목록).
 * 카드를 빠르게 두 번 눌러도 상세가 두 겹 쌓이지 않아 뒤로 가기 한 번이면 목록으로 돌아온다.
 * launchSingleTop 은 쓰지 않는다: 다른 공룡을 열 때 이전 ViewModel(이전 공룡 id)이 재사용되기 때문.
 */
fun NavController.navigateToDexDetail(speciesId: String) {
    navigate(DexDetailRoute(speciesId)) { popUpTo<DexRoute>() }
}

/**
 * @param onOpenRewards [도감 보상] 버튼 → 2.3 도감 보상 화면.
 * @param onOpenQuiz [오늘의 퀴즈] 버튼 → 2.1.4 오늘의 퀴즈(FN-ECON-001).
 */
fun NavGraphBuilder.dexScreen(onOpenDetail: (speciesId: String) -> Unit, onOpenRewards: () -> Unit, onOpenQuiz: () -> Unit) {
    composable<DexRoute> { DexScreen(onOpenDetail = onOpenDetail, onOpenRewards = onOpenRewards, onOpenQuiz = onOpenQuiz) }
}

/** @param onGoShopSnacks 간식이 없을 때 [상점에서 사기] → 상점 간식 목록(16-5). */
fun NavGraphBuilder.dexDetailScreen(onBackClick: () -> Unit, onGoShopSnacks: () -> Unit = {}) {
    composable<DexDetailRoute> { entry ->
        val speciesId = entry.toRoute<DexDetailRoute>().speciesId
        DexDetailScreen(
            onBackClick = onBackClick,
            onGoShopSnacks = onGoShopSnacks,
            viewModel = hiltViewModel<DexDetailViewModel, DexDetailViewModel.Factory>(
                creationCallback = { factory -> factory.create(speciesId) },
            ),
        )
    }
}

@Composable
fun DexScreen(
    onOpenDetail: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenRewards: () -> Unit = {},
    onOpenQuiz: () -> Unit = {},
    viewModel: DexViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DexContent(
        uiState = uiState,
        onCardClick = onOpenDetail,
        onEvent = viewModel::onEvent,
        onOpenRewards = onOpenRewards,
        onOpenQuiz = onOpenQuiz,
        modifier = modifier,
    )
}

/**
 * 2.1 도감 메인: 제목 + [도감 보상] → 수집 현황(고정) → [칩 필터 → 3열 그리드](함께 스크롤).
 * 결정(D-155): [도감 보상] 버튼은 제목 줄 오른쪽에 둔다(세로 공간을 더 쓰지 않게). 받을 수 있는 보상이 있으면 주황 + 숫자 뱃지.
 * 결정: 칩 세 줄(약 180dp)을 고정하면 작은 폰에서 카드가 한 줄밖에 안 보여서, 칩은 그리드 맨 위 칸으로 넣어 함께 스크롤한다.
 * 수집 현황은 그대로 고정이다(D-069). 결과가 0건이면 카드 자리에 빈 결과 안내 + [모두 보기].
 * 결정(D-237): 제목 줄 아래에 [오늘의 퀴즈] 버튼(남은 문제 수 뱃지, 2.1.4). 매일 들르는 곳이라 넓게 둔다.
 */
@Composable
fun DexContent(
    uiState: DexUiState,
    onCardClick: (speciesId: String) -> Unit,
    onEvent: (DexUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenRewards: () -> Unit = {},
    onOpenQuiz: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = DinoDimens.SpaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DinoDimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.screen_dex),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            DexRewardsButton(
                claimableCount = if (uiState.isLoading) 0 else uiState.claimableRewardCount,
                onClick = onOpenRewards,
            )
        }
        DexQuizButton(remainingCount = uiState.quizRemainingCount, onClick = onOpenQuiz)
        if (uiState.isLoading) {
            // 결정: 불러오기 전에는 "0 / 0마리" 가 깜빡이지 않게 비워 둔다 (D-014 와 같은 이유).
            Box(Modifier.weight(1f))
            return@Column
        }
        CollectionProgressHeader(progress = uiState.progress)
        LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag(DEX_GRID_TAG),
            contentPadding = PaddingValues(bottom = DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            item(key = FILTER_ITEM_KEY, span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                    DexFilterBar(
                        filter = uiState.filter,
                        onPeriodClick = { onEvent(DexUiEvent.PeriodChipClicked(it)) },
                        onDietClick = { onEvent(DexUiEvent.DietChipClicked(it)) },
                        onGradeClick = { onEvent(DexUiEvent.GradeChipClicked(it)) },
                    )
                    if (!uiState.filter.isAll && !uiState.isFilterResultEmpty) {
                        DexFilterResultLine(
                            progress = uiState.filteredProgress,
                            modifier = Modifier.padding(top = DinoDimens.SpaceXS),
                        )
                    }
                }
            }
            if (uiState.isFilterResultEmpty) {
                item(key = EMPTY_ITEM_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    DexFilterEmpty(onShowAll = { onEvent(DexUiEvent.ClearFilters) })
                }
            }
            items(uiState.cards, key = { it.speciesId }) { card ->
                DexCard(card = card, onClick = { onCardClick(card.speciesId) })
            }
        }
    }
}

/** 그리드 맨 위 칩 필터 칸·빈 결과 칸의 key. 카드 key(공룡 id)와 겹치지 않는다. */
private const val FILTER_ITEM_KEY = "#dex_filter"
private const val EMPTY_ITEM_KEY = "#dex_filter_empty"

/** 명세 2.1.3: 3열 카드. */
private const val GRID_COLUMNS = 3

/** 테스트에서 도감 그리드를 찾을 때 쓰는 태그(카드 key = 공룡 id 로 스크롤). */
const val DEX_GRID_TAG = "dex_grid"

// ─── 미리보기 (가짜 UiState) ───

private val PreviewCards = listOf(
    DexCardUi.Discovered("eoraptor", 1, "에오랍토르", EggGrade.COMMON),
    DexCardUi.Locked("coelophysis", 2),
    DexCardUi.Discovered("plateosaurus", 3, "플라테오사우루스", EggGrade.COMMON),
    DexCardUi.Discovered("herrerasaurus", 4, "헤레라사우루스", EggGrade.RARE),
    DexCardUi.Locked("stegosaurus", 5),
    DexCardUi.Discovered(
        "archaeopteryx",
        6,
        "아르카이옵테릭스(시조새)",
        EggGrade.COMMON,
    ),
    DexCardUi.Locked("compsognathus", 7),
    DexCardUi.Locked("kentrosaurus", 8),
    DexCardUi.Locked("dilophosaurus", 9),
    DexCardUi.Discovered("brachiosaurus", 13, "브라키오사우루스", EggGrade.LEGENDARY),
    DexCardUi.Discovered("velociraptor", 14, "벨로키랍토르", EggGrade.COMMON),
    DexCardUi.Locked("iguanodon", 15),
    DexCardUi.Discovered("koreanosaurus", 20, "코리아노사우루스", EggGrade.COMMON, isKorean = true),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun DexContentPreview() {
    DinoTheme {
        DexContent(
            uiState = DexUiState(
                isLoading = false,
                progress = CollectionProgress(discovered = 6, total = 30),
                cards = PreviewCards,
                filteredProgress = CollectionProgress(discovered = 6, total = 30),
                claimableRewardCount = 2,
            ),
            onCardClick = {},
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun DexContentFilteredPreview() {
    DinoTheme {
        DexContent(
            uiState = DexUiState(
                isLoading = false,
                progress = CollectionProgress(discovered = 6, total = 30),
                filter = DexFilter(period = Period.TRIASSIC),
                cards = PreviewCards.take(TRIASSIC_PREVIEW_COUNT),
                filteredProgress = CollectionProgress(discovered = 3, total = TRIASSIC_PREVIEW_COUNT),
            ),
            onCardClick = {},
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun DexContentEmptyResultPreview() {
    DinoTheme {
        DexContent(
            uiState = DexUiState(
                isLoading = false,
                progress = CollectionProgress(discovered = 6, total = 30),
                filter = DexFilter(period = Period.TRIASSIC, grade = EggGrade.LEGENDARY),
            ),
            onCardClick = {},
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun DexContentLoadingPreview() {
    DinoTheme { DexContent(uiState = DexUiState(), onCardClick = {}, onEvent = {}) }
}

private const val TRIASSIC_PREVIEW_COUNT = 4
