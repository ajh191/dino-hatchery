package com.dinohatchery.feature.expedition.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ExpeditionDestinations
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinosaurImage
import com.dinohatchery.core.designsystem.component.RewardIcon
import com.dinohatchery.core.designsystem.component.rewardAmount
import com.dinohatchery.core.designsystem.component.rewardAmountText
import com.dinohatchery.core.designsystem.component.rewardDescription
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.logic.ExpeditionRules
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ExpeditionRewardPreview
import com.dinohatchery.domain.model.Reward
import kotlinx.serialization.Serializable

/** 4.2.1 탐험 준비. 탭 밖 전체 화면(하단 탭 없음, 뒤로 가기 상단 바, D-008). */
@Serializable
data class ExpeditionSetupRoute(val destinationId: String)

/**
 * 결정: 탐험 준비는 상점 탭 위에 하나만 둔다(부르는 쪽이 [navOptions] 로 popUpTo 상점) → [탐험 보내기] 를 빠르게 두 번 눌러도
 * 두 겹 쌓이지 않는다. launchSingleTop 은 쓰지 않는다: 다른 탐험지를 열 때 이전 ViewModel(이전 탐험지)이 재사용되기 때문(D-072 와 같다).
 */
fun NavController.navigateToExpeditionSetup(destinationId: String, navOptions: NavOptionsBuilder.() -> Unit = {}) {
    navigate(ExpeditionSetupRoute(destinationId), navOptions)
}

fun NavGraphBuilder.expeditionSetupScreen(onBackClick: () -> Unit) {
    composable<ExpeditionSetupRoute> { entry ->
        val destinationId = entry.toRoute<ExpeditionSetupRoute>().destinationId
        ExpeditionSetupScreen(
            onBackClick = onBackClick,
            viewModel = hiltViewModel<ExpeditionSetupViewModel, ExpeditionSetupViewModel.Factory>(
                creationCallback = { factory -> factory.create(destinationId) },
            ),
        )
    }
}

/** 테스트에서 찾을 때 쓰는 태그. */
fun setupDinoTag(speciesId: String): String = "setup_dino_$speciesId"
fun setupDurationTag(hours: Int): String = "setup_duration_$hours"
const val SETUP_GRID_TAG = "setup_grid"
const val SETUP_START_TAG = "setup_start"
const val SETUP_GOLD_TAG = "setup_gold"

@Composable
fun ExpeditionSetupScreen(
    onBackClick: () -> Unit,
    viewModel: ExpeditionSetupViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // FN-SYS-002: 처음 탐험을 보낼 때 알림 권한을 묻는다. 결과는 기다리지 않는다(설정 화면에서 보여 준다).
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val currentLauncher by rememberUpdatedState(permissionLauncher)
    val currentOnBack by rememberUpdatedState(onBackClick)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is ExpeditionSetupEffect.Started -> {
                        if (effect.askNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            currentLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        currentOnBack()
                    }
                }
            }
        }
    }

    ExpeditionSetupContent(uiState = uiState, onEvent = viewModel::onEvent, onBackClick = onBackClick)
}

/**
 * 함께 갈 친구(3열 그리드, 맨 위에 안내) → 시간 칩 → 받을 선물 → 아래에 고정된 [탐험 출발!].
 * 결정(D-156): 한 화면에서 위에서 아래로 차례대로 고른다(단계 화면을 나누지 않음 → 아이가 길을 잃지 않는다).
 */
@Composable
fun ExpeditionSetupContent(
    uiState: ExpeditionSetupUiState,
    onEvent: (ExpeditionSetupUiEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val destinationName = stringResource(ExpeditionDestinations.nameRes(uiState.destinationId))
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DinoBackTopBar(
                title = stringResource(R.string.screen_expedition_setup, destinationName),
                onBackClick = onBackClick,
            )
        },
        bottomBar = {
            DinoPrimaryButton(
                text = stringResource(R.string.action_start_expedition),
                onClick = { onEvent(ExpeditionSetupUiEvent.StartClicked) },
                iconRes = ExpeditionDestinations.styleOf(uiState.destinationId).iconRes,
                enabled = uiState.canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DinoDimens.SpaceL)
                    .testTag(SETUP_START_TAG),
            )
        },
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.padding(padding)) // 불러오기 전에는 비워 둔다(D-069 와 같은 이유)
            return@Scaffold
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag(SETUP_GRID_TAG)
                .selectableGroup(),
            contentPadding = PaddingValues(start = DinoDimens.SpaceL, end = DinoDimens.SpaceL, bottom = DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            dinoSection(uiState, onEvent)
            fullWidthItem("#duration") {
                DurationSection(
                    selected = uiState.durationHours,
                    durations = uiState.durations,
                    onSelected = { onEvent(ExpeditionSetupUiEvent.DurationSelected(it)) },
                )
            }
            uiState.preview?.let { preview ->
                fullWidthItem("#preview") { RewardPreviewSection(preview) }
            }
        }
    }

    uiState.dialog?.let { dialog ->
        when (dialog) {
            is ExpeditionSetupDialog.StartFailed -> DinoPopup(
                title = stringResource(R.string.expedition_start_failed_title),
                message = stringResource(R.string.expedition_start_failed_message),
                confirmText = stringResource(R.string.action_ok),
                onConfirm = { onEvent(ExpeditionSetupUiEvent.DismissDialog) },
                onDismissRequest = { onEvent(ExpeditionSetupUiEvent.DismissDialog) },
            )
        }
    }
}

private fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

/** 제목 "함께 갈 친구 (1 / 3마리)" + 안내 + 공룡 카드(또는 보낼 친구가 없다는 안내). */
private fun LazyGridScope.dinoSection(uiState: ExpeditionSetupUiState, onEvent: (ExpeditionSetupUiEvent) -> Unit) {
    fullWidthItem("#dinos_title") {
        Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
            SectionTitle(
                stringResource(
                    R.string.expedition_setup_dinos_title,
                    formatAmount(uiState.selectedCount.toLong()),
                    formatAmount(uiState.maxSelectable.coerceAtLeast(0).toLong()),
                ),
            )
            when {
                uiState.isDestinationBusy -> Hint(stringResource(R.string.expedition_setup_destination_busy))
                uiState.hasNoDinoToSend -> Hint(stringResource(R.string.expedition_setup_no_dinos))
                else -> {
                    Hint(
                        stringResource(
                            R.string.expedition_setup_dinos_hint,
                            formatAmount(GameConfig.Expedition.EXTRA_DINO_BONUS_PERCENT.toLong()),
                        ),
                    )
                    Hint(
                        stringResource(
                            R.string.expedition_setup_keep_one,
                            formatAmount(GameConfig.Expedition.MIN_DINOS_AT_HOME.toLong()),
                        ),
                    )
                }
            }
        }
    }
    items(uiState.dinos, key = { it.speciesId }) { dino ->
        SetupDinoCard(
            dino = dino,
            maxSelectable = uiState.maxSelectable,
            onClick = { onEvent(ExpeditionSetupUiEvent.DinoClicked(dino.speciesId)) },
        )
    }
}

/**
 * 공룡 카드: 고르면 주황 굵은 테두리 + "같이 가요", 다른 탐험 중이면 흑백 + "탐험 중"(누를 수 없음),
 * 이미 다 골랐으면 흐리게(누를 수 없음). TalkBack 은 체크박스처럼 "선택됨" 을 읽는다.
 */
@Composable
private fun SetupDinoCard(dino: SetupDinoUi, maxSelectable: Int, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val description = when {
        dino.isAway -> stringResource(R.string.cd_expedition_dino_away, dino.name)
        dino.isSelected -> stringResource(R.string.cd_expedition_dino_selected, dino.name)
        !dino.canSelect -> stringResource(R.string.cd_expedition_dino_full, dino.name, formatAmount(maxSelectable.toLong()))
        else -> dino.name
    }
    val borderColor = when {
        dino.isSelected -> MaterialTheme.colorScheme.primary
        dino.isAway -> MaterialTheme.colorScheme.outline
        else -> DinoColors.grade(dino.grade)
    }
    Box(
        modifier = Modifier
            .testTag(setupDinoTag(dino.speciesId))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(if (dino.isSelected) SELECTED_BORDER else CARD_BORDER, borderColor, shape)
            .toggleable(
                value = dino.isSelected,
                enabled = dino.canSelect,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            )
            .semantics { contentDescription = description },
    ) {
        Column(
            modifier = Modifier
                .padding(DinoDimens.SpaceS)
                .alpha(if (dino.canSelect) 1f else DISABLED_ALPHA),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            DinosaurImage(
                imageRes = dino.imageRes,
                contentDescription = null, // 카드 설명이 대신 읽어 준다
                grayscale = dino.isAway,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (dino.isAway) MaterialTheme.colorScheme.surfaceVariant else DinoColors.gradeContainer(dino.grade),
                    )
                    .padding(DinoDimens.SpaceXS),
            )
            Text(
                text = dino.name,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = NAME_MAX_LINES,
                minLines = NAME_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        when {
            dino.isAway -> CardBadge(
                text = stringResource(R.string.character_away_badge),
                background = MaterialTheme.colorScheme.onSurfaceVariant,
                iconRes = null,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            dino.isSelected -> CardBadge(
                text = stringResource(R.string.expedition_setup_selected_badge),
                background = MaterialTheme.colorScheme.primary,
                iconRes = R.drawable.ic_check,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun CardBadge(text: String, background: Color, iconRes: Int?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .padding(top = DinoDimens.SpaceS)
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = DinoDimens.SpaceS, vertical = BADGE_VERTICAL_PADDING)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BADGE_ICON_GAP),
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

/** "얼마나 다녀올까요?" + [1시간][4시간][8시간] (56dp 높이 세그먼트). */
@Composable
private fun DurationSection(selected: Int, durations: List<Int>, onSelected: (Int) -> Unit) {
    Column(
        modifier = Modifier.padding(top = DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        SectionTitle(stringResource(R.string.expedition_setup_duration_title))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            durations.forEachIndexed { index, hours ->
                SegmentedButton(
                    selected = hours == selected,
                    onClick = { onSelected(hours) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = durations.size),
                    modifier = Modifier
                        .heightIn(min = DinoDimens.MinTouchTarget)
                        .testTag(setupDurationTag(hours)),
                    label = {
                        Text(
                            text = stringResource(R.string.time_hours, formatAmount(hours.toLong())),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                )
            }
        }
    }
}

/**
 * "받을 선물": 골드(공룡 수 보너스 포함) + 반드시 받는 알 + "30% 확률로 일반 알 1개".
 * 결정(D-156): 확률 보상도 확률을 숫자로 보여 준다(명세 9절 확률 공개와 같은 원칙).
 */
@Composable
private fun RewardPreviewSection(preview: ExpeditionRewardPreview) {
    Column(
        modifier = Modifier.padding(top = DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        SectionTitle(stringResource(R.string.expedition_setup_reward_title))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surface)
                .padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            PreviewLine(reward = preview.gold, modifier = Modifier.testTag(SETUP_GOLD_TAG))
            preview.guaranteed.forEach { PreviewLine(reward = it) }
            preview.chances.forEach { chance ->
                val text = stringResource(
                    R.string.expedition_setup_chance,
                    formatAmount(chance.chancePercent.toLong()),
                    rewardDescription(chance.reward),
                )
                Row(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                ) {
                    RewardIcon(chance.reward)
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewLine(reward: Reward, modifier: Modifier = Modifier) {
    val description = rewardDescription(reward)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        RewardIcon(reward)
        Text(
            text = rewardAmountText(reward, formatAmount(rewardAmount(reward))),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private const val GRID_COLUMNS = 3
private const val NAME_MAX_LINES = 2
private const val DISABLED_ALPHA = 0.5f
private val CARD_BORDER = 2.dp
private val SELECTED_BORDER = 4.dp
private val BADGE_VERTICAL_PADDING = 2.dp
private val BADGE_ICON_GAP = 2.dp

// ─── 미리보기 (가짜 UiState) ───

private val PreviewDinos = listOf(
    SetupDinoUi("eoraptor", "에오랍토르", "dino_eoraptor", EggGrade.COMMON, isAway = false, isSelected = true, canSelect = true),
    SetupDinoUi("stegosaurus", "스테고사우루스", "dino_stegosaurus", EggGrade.COMMON, isAway = true, isSelected = false, canSelect = false),
    SetupDinoUi("velociraptor", "벨로키랍토르", "dino_velociraptor", EggGrade.COMMON, isAway = false, isSelected = true, canSelect = true),
    SetupDinoUi("triceratops", "트리케라톱스", "dino_triceratops", EggGrade.RARE, isAway = false, isSelected = false, canSelect = true),
    SetupDinoUi("tyrannosaurus", "티라노사우루스", "dino_tyrannosaurus", EggGrade.LEGENDARY, isAway = false, isSelected = false, canSelect = true),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ExpeditionSetupPreview() {
    DinoTheme {
        ExpeditionSetupContent(
            uiState = ExpeditionSetupUiState(
                destinationId = "volcano",
                isLoading = false,
                dinos = PreviewDinos,
                selectedIds = listOf("eoraptor", "velociraptor"),
                maxSelectable = 3,
                durationHours = 8,
                preview = ExpeditionRules.preview(durationHours = 8, dinoCount = 2),
            ),
            onEvent = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ExpeditionSetupNoDinoPreview() {
    DinoTheme {
        ExpeditionSetupContent(
            uiState = ExpeditionSetupUiState(
                destinationId = "coastal_cliff",
                isLoading = false,
                dinos = PreviewDinos.take(1).map { it.copy(isSelected = false, canSelect = false) },
                maxSelectable = 0,
                preview = ExpeditionRules.preview(durationHours = 1, dinoCount = 1),
            ),
            onEvent = {},
            onBackClick = {},
        )
    }
}
