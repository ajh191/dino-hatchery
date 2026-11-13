package com.dinohatchery.feature.minigame.character

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinosaurImage
import com.dinohatchery.domain.model.EggGrade
import kotlinx.serialization.Serializable

/** 3.2.1 캐릭터 선택. 탭 밖 전체 화면(하단 탭 없음, 뒤로 가기 상단 바, D-008). */
@Serializable
data object CharacterSelectRoute

/** [바꾸기] 를 연타해도 화면이 두 겹 쌓이지 않는다. */
fun NavController.navigateToCharacterSelect() {
    navigate(CharacterSelectRoute) { launchSingleTop = true }
}

fun NavGraphBuilder.characterSelectScreen(onBackClick: () -> Unit) {
    composable<CharacterSelectRoute> { CharacterSelectScreen(onBackClick = onBackClick) }
}

/** 테스트에서 카드를 찾을 때 쓰는 태그. */
fun characterCardTag(speciesId: String): String = "character_card_$speciesId"

const val CHARACTER_GRID_TAG = "character_grid"

@Composable
fun CharacterSelectScreen(
    onBackClick: () -> Unit,
    viewModel: CharacterSelectViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CharacterSelectContent(uiState = uiState, onEvent = viewModel::onEvent, onBackClick = onBackClick)
}

/**
 * 안내 → 보유 공룡 3열 그리드(지금 친구 = 주황 테두리 + "골랐어요", 탐험 중 = 흑백 + "탐험 중") → [다 골랐어요].
 * 결정: 카드를 누르는 순간 저장한다. [다 골랐어요]·뒤로 가기는 저장 없이 로비로 돌아가기만 한다(누가 골라져 있는지 화면에 늘 보임).
 */
@Composable
fun CharacterSelectContent(
    uiState: CharacterSelectUiState,
    onEvent: (CharacterSelectUiEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DinoBackTopBar(title = stringResource(R.string.screen_character_select), onBackClick = onBackClick) },
        bottomBar = {
            DinoPrimaryButton(
                text = stringResource(R.string.action_done_select),
                onClick = onBackClick,
                iconRes = R.drawable.ic_check,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DinoDimens.SpaceL),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Text(
                text = stringResource(R.string.character_select_guide),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (uiState.isLoading) return@Column // 불러오기 전에는 비워 둔다(D-069 와 같은 이유)
            LazyVerticalGrid(
                columns = GridCells.Fixed(GRID_COLUMNS),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(CHARACTER_GRID_TAG)
                    .selectableGroup(),
                contentPadding = PaddingValues(bottom = DinoDimens.SpaceL),
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            ) {
                items(uiState.cards, key = { it.speciesId }) { card ->
                    CharacterCard(
                        card = card,
                        onClick = { onEvent(CharacterSelectUiEvent.CardClicked(card.speciesId)) },
                    )
                }
                item(key = HINT_ITEM_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.character_select_more_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = DinoDimens.SpaceM),
                    )
                }
            }
        }
    }
}

/**
 * 공룡 카드. 고를 수 있으면 누를 수 있고(라디오 버튼처럼 "선택됨" 을 읽음), 탐험 중이면 흑백·흐리게 + "탐험 중" 이고 누를 수 없다.
 */
@Composable
private fun CharacterCard(card: CharacterCardUi, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val enabled = !card.isOnExpedition
    val description = when {
        card.isOnExpedition -> stringResource(R.string.cd_character_card_away, card.name)
        card.isSelected -> stringResource(R.string.cd_character_card_selected, card.name)
        else -> card.name
    }
    val clickLabel = stringResource(R.string.action_select_character)
    val borderColor = when {
        card.isSelected -> MaterialTheme.colorScheme.primary
        card.isOnExpedition -> MaterialTheme.colorScheme.outline
        else -> DinoColors.grade(card.grade)
    }
    Box(
        modifier = Modifier
            .testTag(characterCardTag(card.speciesId))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(if (card.isSelected) SelectedBorder else CardBorder, borderColor, shape)
            .selectable(selected = card.isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = description
                if (enabled) onClick(label = clickLabel) { onClick(); true }
            },
    ) {
        Column(
            modifier = Modifier
                .padding(DinoDimens.SpaceS)
                .alpha(if (enabled) 1f else AWAY_ALPHA),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            DinosaurImage(
                imageRes = card.imageRes,
                contentDescription = null, // 카드 설명이 대신 읽어 준다
                grayscale = card.isOnExpedition,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (enabled) DinoColors.gradeContainer(card.grade) else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .padding(DinoDimens.SpaceXS),
            )
            CardName(card.name)
        }
        when {
            card.isOnExpedition -> Badge(
                text = stringResource(R.string.character_away_badge),
                background = MaterialTheme.colorScheme.onSurfaceVariant,
                iconRes = null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = DinoDimens.SpaceS),
            )
            card.isSelected -> Badge(
                text = stringResource(R.string.character_selected_badge),
                background = MaterialTheme.colorScheme.primary,
                iconRes = R.drawable.ic_check,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = DinoDimens.SpaceS),
            )
        }
    }
}

/** 카드 이름: 도감 카드처럼 두 줄 높이를 늘 차지해 카드 높이가 같다. */
@Composable
private fun CardName(name: String) {
    val style = MaterialTheme.typography.labelLarge
    val boxHeight = with(LocalDensity.current) { (style.lineHeight * NAME_MAX_LINES).toDp() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(boxHeight)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            style = style,
            textAlign = TextAlign.Center,
            maxLines = NAME_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Badge(text: String, background: Color, iconRes: Int?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = DinoDimens.SpaceS, vertical = BadgeVerticalPadding)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BadgeIconGap),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(DinoDimens.IconSmall),
            )
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

private const val GRID_COLUMNS = 3
private const val NAME_MAX_LINES = 2
private const val AWAY_ALPHA = 0.55f
private const val HINT_ITEM_KEY = "#character_hint"
private val CardBorder = 2.dp
private val SelectedBorder = 4.dp
private val BadgeVerticalPadding = 2.dp
private val BadgeIconGap = 2.dp

// ─── 미리보기 (가짜 UiState) ───

private val PreviewCards = listOf(
    CharacterCardUi("eoraptor", "에오랍토르", "dino_eoraptor", "roar_eoraptor", EggGrade.COMMON, false, false),
    CharacterCardUi("herrerasaurus", "헤레라사우루스", "dino_herrerasaurus", "roar_herrerasaurus", EggGrade.RARE, false, true),
    CharacterCardUi("brachiosaurus", "브라키오사우루스", "dino_brachiosaurus", "roar_brachiosaurus", EggGrade.LEGENDARY, false, false),
    CharacterCardUi("velociraptor", "벨로키랍토르", "dino_velociraptor", "roar_velociraptor", EggGrade.COMMON, true, false),
    CharacterCardUi("triceratops", "트리케라톱스", "dino_triceratops", "roar_triceratops", EggGrade.RARE, false, true),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CharacterSelectPreview() {
    DinoTheme {
        CharacterSelectContent(
            uiState = CharacterSelectUiState(isLoading = false, cards = PreviewCards),
            onEvent = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CharacterSelectStarterPreview() {
    DinoTheme {
        CharacterSelectContent(
            uiState = CharacterSelectUiState(isLoading = false, cards = PreviewCards.filter { it.isSelected }),
            onEvent = {},
            onBackClick = {},
        )
    }
}
