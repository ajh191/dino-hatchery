package com.dinohatchery.feature.hatchery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.GradeBadge
import com.dinohatchery.core.designsystem.component.primaryButtonWidth
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.feature.hatchery.component.EggInventorySheet
import com.dinohatchery.feature.hatchery.component.EggTapFeedbackState
import com.dinohatchery.feature.hatchery.component.EmptyIncubator
import com.dinohatchery.feature.hatchery.component.HatchProgressPanel
import com.dinohatchery.feature.hatchery.component.HatchResultDialog
import com.dinohatchery.feature.hatchery.component.TappableEgg
import com.dinohatchery.feature.hatchery.component.rememberEggTapFeedbackState
import kotlinx.serialization.Serializable

/** 1.0 메인 알 부화장 (하단 탭 1, 앱 시작 기본 탭). */
@Serializable
data object HatcheryRoute

fun NavGraphBuilder.hatcheryScreen(
    onOpenDexDetail: (speciesId: String) -> Unit,
    onOpenShop: () -> Unit,
) {
    composable<HatcheryRoute> { HatcheryScreen(onOpenDexDetail = onOpenDexDetail, onOpenShop = onOpenShop) }
}

@Composable
fun HatcheryScreen(
    onOpenDexDetail: (speciesId: String) -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HatcheryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val feedbackState = rememberEggTapFeedbackState()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is HatcheryEffect.TapAccepted -> feedbackState.onTapAccepted(effect.x, effect.y, effect.strong)
                }
            }
        }
    }
    // FN-SYS-001: 앱이 백그라운드로 가거나 다른 탭으로 이동하면 메모리 탭을 바로 저장한다.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.onEvent(HatcheryUiEvent.ScreenStopped)
    }

    HatcheryContent(
        uiState = uiState,
        feedbackState = feedbackState,
        onEvent = viewModel::onEvent,
        onViewInDex = { speciesId ->
            viewModel.onEvent(HatcheryUiEvent.DismissHatchResult)
            onOpenDexDetail(speciesId)
        },
        onOpenShop = onOpenShop,
        modifier = modifier,
    )
}

@Composable
fun HatcheryContent(
    uiState: HatcheryUiState,
    feedbackState: EggTapFeedbackState,
    onEvent: (HatcheryUiEvent) -> Unit,
    /** 부화 결과 팝업의 [도감에서 보기]: 방금 태어난 공룡의 도감 상세로 간다. */
    onViewInDex: (speciesId: String) -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Text(text = stringResource(R.string.screen_hatchery), style = MaterialTheme.typography.titleLarge)

        val egg = uiState.incubatorEgg
        when {
            uiState.isLoading -> Box(Modifier.weight(1f))

            egg != null -> IncubatorEggSection(
                egg = egg,
                isHatching = uiState.isHatching,
                hatchFailed = uiState.hatchFailed,
                feedbackState = feedbackState,
                onTap = { x, y -> onEvent(HatcheryUiEvent.EggTapped(x, y)) },
                modifier = Modifier.weight(1f),
            )

            else -> EmptyIncubator(
                hasEggs = uiState.inventoryEggs.isNotEmpty(),
                onNextEgg = { onEvent(HatcheryUiEvent.OpenEggSheet) },
                onGoShop = onOpenShop,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }

        DinoSecondaryButton(
            text = stringResource(R.string.action_my_eggs, formatAmount(uiState.inventoryEggs.size.toLong())),
            onClick = { onEvent(HatcheryUiEvent.OpenEggSheet) },
            iconRes = R.drawable.ic_tab_hatchery,
            modifier = Modifier.primaryButtonWidth(),
        )
    }

    if (uiState.isEggSheetOpen) {
        EggInventorySheet(
            eggs = uiState.inventoryEggs,
            canPlaceEgg = uiState.canPlaceEgg,
            onPlaceEgg = { onEvent(HatcheryUiEvent.PlaceEgg(it)) },
            onDismiss = { onEvent(HatcheryUiEvent.DismissEggSheet) },
        )
    }

    uiState.hatchResult?.let { result ->
        HatchResultDialog(
            result = result,
            onConfirm = { onEvent(HatcheryUiEvent.DismissHatchResult) },
            onViewInDex = { onViewInDex(result.species.id) },
        )
    }
}

/**
 * 1.1.1~1.1.2: 남은 탭·게이지 → 등급 뱃지 → 큰 알 → 안내 문구.
 * 남은 탭·게이지는 제목과 등급 뱃지 사이 빈 공간의 가운데에 온다(위·아래 빈칸 weight 가 같음).
 * 알의 weight 가 커서 알이 빈 공간을 먼저 쓴다 → 작은 화면에서는 알이 줄어들고 글자는 잘리지 않는다.
 */
@Composable
private fun IncubatorEggSection(
    egg: IncubatorEggUi,
    isHatching: Boolean,
    hatchFailed: Boolean,
    feedbackState: EggTapFeedbackState,
    onTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val eggLabel = stringResource(egg.grade.eggLabelRes())
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        // 남는 공간은 아래로 보낸다(위쪽 두 빈칸이 정확히 같아야 가운데가 맞는다).
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Spacer(Modifier.weight(GAP_WEIGHT))
        HatchProgressPanel(grade = egg.grade, progress = egg.progress, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.weight(GAP_WEIGHT))
        GradeBadge(grade = egg.grade, label = eggLabel)
        TappableEgg(
            grade = egg.grade,
            colorVariant = egg.colorVariant,
            crackStage = egg.crackStage,
            feedbackState = feedbackState,
            contentDescription = stringResource(
                R.string.cd_tappable_egg,
                eggLabel,
                formatAmount(egg.remainingTaps.toLong()),
                formatAmount(egg.totalTaps.toLong()),
            ),
            onTap = onTap,
            enabled = !isHatching,
            modifier = Modifier
                .fillMaxWidth(EGG_WIDTH_FRACTION)
                .weight(EGG_WEIGHT, fill = false)
                .aspectRatio(EGG_ASPECT_RATIO),
        )
        Text(
            text = stringResource(hintRes(egg, isHatching, hatchFailed)),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.weight(GAP_WEIGHT))
    }
}

private fun hintRes(egg: IncubatorEggUi, isHatching: Boolean, hatchFailed: Boolean): Int = when {
    isHatching -> R.string.hatch_hint_hatching
    // 부화 처리가 실패해 100% 에서 기다리는 알: 다시 두드리면 다시 부화한다(D-112).
    hatchFailed -> R.string.hatch_hint_retry
    egg.progress.isComplete -> R.string.hatch_hint_hatching
    egg.progress.doneTaps == 0 -> R.string.hatch_hint_start
    egg.crackStage == CrackStage.CRACK_2 -> R.string.hatch_hint_crack_2
    egg.crackStage == CrackStage.CRACK_1 -> R.string.hatch_hint_crack_1
    else -> R.string.hatch_hint_keep_going
}

/** 알 영역 폭 = 화면 폭의 이 비율. 세로는 [EGG_ASPECT_RATIO] 로 정해진다. */
private const val EGG_WIDTH_FRACTION = 0.62f
private const val EGG_ASPECT_RATIO = 0.8f

/** 빈칸(제목 아래 / 게이지 아래 / 안내 문구 아래)과 알이 남는 세로 공간을 나누는 비율. */
private const val GAP_WEIGHT = 1f
private const val EGG_WEIGHT = 10f

// ─── 미리보기 (가짜 UiState) ───

private val PreviewInventory = listOf(
    Egg(eggId = 2, grade = EggGrade.COMMON, colorVariant = 1, source = EggSource.START, acquiredAt = 0),
)

@Composable
private fun HatcheryPreview(uiState: HatcheryUiState) {
    DinoTheme {
        HatcheryContent(
            uiState = uiState,
            feedbackState = rememberEggTapFeedbackState(),
            onEvent = {},
            onViewInDex = {},
            onOpenShop = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryIncubatingPreview() {
    HatcheryPreview(
        HatcheryUiState(
            isLoading = false,
            incubatorEgg = IncubatorEggUi(
                eggId = 1,
                grade = EggGrade.COMMON,
                colorVariant = 0,
                progress = HatchProgress(totalTaps = 100, remainingTaps = 58),
            ),
            inventoryEggs = PreviewInventory,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryLegendaryPreview() {
    HatcheryPreview(
        HatcheryUiState(
            isLoading = false,
            incubatorEgg = IncubatorEggUi(
                eggId = 1,
                grade = EggGrade.LEGENDARY,
                colorVariant = 0,
                progress = HatchProgress(totalTaps = 10_000, remainingTaps = 1_200),
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryHatchFailedPreview() {
    HatcheryPreview(
        HatcheryUiState(
            isLoading = false,
            incubatorEgg = IncubatorEggUi(
                eggId = 1,
                grade = EggGrade.RARE,
                colorVariant = 1,
                progress = HatchProgress(totalTaps = 500, remainingTaps = 0),
            ),
            hatchFailed = true,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryEmptyPreview() {
    HatcheryPreview(HatcheryUiState(isLoading = false, inventoryEggs = PreviewInventory))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryNoEggsPreview() {
    HatcheryPreview(HatcheryUiState(isLoading = false))
}
