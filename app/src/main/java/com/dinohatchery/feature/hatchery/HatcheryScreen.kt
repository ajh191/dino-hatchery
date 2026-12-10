package com.dinohatchery.feature.hatchery

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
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
import com.dinohatchery.core.designsystem.component.TapHintFinger
import com.dinohatchery.core.designsystem.component.tipAt
import com.dinohatchery.core.designsystem.component.primaryButtonWidth
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.feature.hatchery.component.BoostItemSlots
import com.dinohatchery.feature.hatchery.component.EggInventorySheet
import com.dinohatchery.feature.hatchery.component.EggTapFeedbackState
import com.dinohatchery.feature.hatchery.component.EmptyIncubator
import com.dinohatchery.feature.hatchery.component.HatchProgressPanel
import com.dinohatchery.feature.hatchery.component.HatchResultDialog
import com.dinohatchery.feature.hatchery.component.HatcheryDialogHost
import com.dinohatchery.feature.hatchery.component.TappableEgg
import com.dinohatchery.feature.hatchery.component.rememberEggTapFeedbackState
import kotlinx.serialization.Serializable

/** 1.0 메인 알 부화장 (하단 탭 1, 앱 시작 기본 탭). */
@Serializable
data object HatcheryRoute

/**
 * @param onOpenShop 빈 부화대의 [상점에 가기] → 상점 탭.
 * @param onOpenShopItems 아이템 0개 팝업의 [상점에 가기] → 상점 탭의 가속 아이템 목록.
 * @param onOpenMiniGame 부화 망치 0개 팝업의 [미니게임 하러 가기] → 미니게임 탭.
 */
fun NavGraphBuilder.hatcheryScreen(
    onOpenDexDetail: (speciesId: String) -> Unit,
    onOpenShop: () -> Unit,
    onOpenShopItems: () -> Unit,
    onOpenMiniGame: () -> Unit,
) {
    composable<HatcheryRoute> {
        HatcheryScreen(
            onOpenDexDetail = onOpenDexDetail,
            onOpenShop = onOpenShop,
            onOpenShopItems = onOpenShopItems,
            onOpenMiniGame = onOpenMiniGame,
        )
    }
}

@Composable
fun HatcheryScreen(
    onOpenDexDetail: (speciesId: String) -> Unit,
    onOpenShop: () -> Unit,
    onOpenShopItems: () -> Unit,
    onOpenMiniGame: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HatcheryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val feedbackState = rememberEggTapFeedbackState()

    // FN-SYS-002: 알림 권한은 처음 필요한 순간(자동 망치 사용)에 ViewModel 이 요청한다. 결과는 설정 화면에서 보여 준다.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val currentLauncher by rememberUpdatedState(permissionLauncher)

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is HatcheryEffect.TapAccepted -> feedbackState.onTapAccepted(effect.x, effect.y, effect.strong)
                    is HatcheryEffect.AutoHammerHit -> feedbackState.onAutoHammerHit(effect.strong)
                    HatcheryEffect.BoostApplied -> feedbackState.onBoostApplied()
                }
            }
        }
    }
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.permissionRequests.collect {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    currentLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
    // FN-MAIN-004: 화면이 보이면 자동 망치 오프라인 경과분을 정산하고 초당 5탭 연출을 시작한다.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.onEvent(HatcheryUiEvent.ScreenStarted)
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
        onOpenShopItems = {
            viewModel.onEvent(HatcheryUiEvent.DismissDialog)
            onOpenShopItems()
        },
        onOpenMiniGame = {
            viewModel.onEvent(HatcheryUiEvent.DismissDialog)
            onOpenMiniGame()
        },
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
    onOpenShopItems: () -> Unit,
    onOpenMiniGame: () -> Unit,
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

            egg != null -> {
                IncubatorEggSection(
                    egg = egg,
                    isHatching = uiState.isHatching,
                    hatchFailed = uiState.hatchFailed,
                    showTapHint = uiState.showTapHint,
                    feedbackState = feedbackState,
                    onTap = { x, y -> onEvent(HatcheryUiEvent.EggTapped(x, y)) },
                    modifier = Modifier.weight(1f),
                )
                // 1.1.3 가속 도구 슬롯 (FN-MAIN-004)
                BoostItemSlots(
                    counts = uiState.items,
                    autoHammerSecondsLeft = egg.autoHammerSecondsLeft,
                    enabled = uiState.canUseItems,
                    onItemClick = { onEvent(HatcheryUiEvent.ItemClicked(it)) },
                )
            }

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

    uiState.dialog?.let { dialog ->
        HatcheryDialogHost(
            dialog = dialog,
            confirmTaps = uiState.confirmItemTaps,
            remainingTaps = uiState.incubatorEgg?.remainingTaps ?: 0,
            onConfirmUse = { onEvent(HatcheryUiEvent.ConfirmUseItem) },
            onGoShop = onOpenShopItems,
            onGoMiniGame = onOpenMiniGame,
            onDismiss = { onEvent(HatcheryUiEvent.DismissDialog) },
        )
    }

    uiState.hatchResult?.let { result ->
        HatchResultDialog(
            result = result,
            onConfirm = { onEvent(HatcheryUiEvent.DismissHatchResult) },
            onViewInDex = { onViewInDex(result.species.id) },
            isProfile = uiState.isHatchedDinoProfile,
            onUseAsProfile = { onEvent(HatcheryUiEvent.UseHatchedAsProfile) },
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
    showTapHint: Boolean,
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
        // 결정: 폭 상한은 바깥 Box 가, 비율은 알이 맡는다. 알에 바로 fillMaxWidth 를 걸면 폭이 고정돼서
        // 세로가 모자랄 때(가속 도구 슬롯이 생긴 작은 화면) 알이 줄지 못하고 뱃지·안내 문구 위로 넘친다.
        Box(
            modifier = Modifier
                .fillMaxWidth(EGG_WIDTH_FRACTION)
                .weight(EGG_WEIGHT, fill = false),
            contentAlignment = Alignment.Center,
        ) {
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
                autoHammerActive = egg.isAutoHammerActive && !egg.progress.isComplete,
                modifier = Modifier.aspectRatio(EGG_ASPECT_RATIO),
            )
            // R-6 손가락 안내(D-322): 처음 보는 알 위에서 톡톡. 그림만 그려서 손가락 위를 눌러도 알이 눌린다.
            if (showTapHint) {
                val offset = tipAt(EggHintTip)
                TapHintFinger(Modifier.align(Alignment.Center).offset(x = offset.x, y = offset.y))
            }
        }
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
    // FN-MAIN-004: 자동 망치가 두드리는 동안은 그 사실을 알려 준다.
    egg.isAutoHammerActive -> R.string.hatch_hint_auto_hammer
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

/** 손가락 안내(D-322)의 손가락 끝 = 알 가운데보다 조금 아래(알이 가장 넓은 곳). 손은 알 아래쪽으로 내려온다. */
private val EggHintTip = DpOffset(0.dp, 16.dp)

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
            onOpenShopItems = {},
            onOpenMiniGame = {},
        )
    }
}

private val PreviewItems = mapOf(ItemType.AUTO_HAMMER to 1, ItemType.POTION to 1, ItemType.HATCH_HAMMER to 0)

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
            items = PreviewItems,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryTapHintPreview() {
    HatcheryPreview(
        HatcheryUiState(
            isLoading = false,
            incubatorEgg = IncubatorEggUi(
                eggId = 1,
                grade = EggGrade.COMMON,
                colorVariant = 0,
                progress = HatchProgress(totalTaps = 100, remainingTaps = 100),
            ),
            inventoryEggs = PreviewInventory,
            items = PreviewItems,
            showTapHint = true,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HatcheryAutoHammerPreview() {
    HatcheryPreview(
        HatcheryUiState(
            isLoading = false,
            incubatorEgg = IncubatorEggUi(
                eggId = 1,
                grade = EggGrade.RARE,
                colorVariant = 2,
                progress = HatchProgress(totalTaps = 500, remainingTaps = 260),
                autoHammerSecondsLeft = 45,
            ),
            items = PreviewItems,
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
