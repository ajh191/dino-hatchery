package com.dinohatchery.feature.minigame.meteor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ability.formatDecimal
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusCalculator
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.feature.minigame.meteor.component.MeteorBonusBar
import com.dinohatchery.feature.minigame.meteor.component.MeteorBonusStatus
import com.dinohatchery.feature.minigame.meteor.component.MeteorFeedbackState
import com.dinohatchery.feature.minigame.meteor.component.MeteorHelperDino
import com.dinohatchery.feature.minigame.meteor.component.MeteorHelperState
import com.dinohatchery.feature.minigame.meteor.component.rememberMeteorHelperState
import com.dinohatchery.feature.minigame.meteor.component.MeteorFinishBanner
import com.dinohatchery.feature.minigame.meteor.component.MeteorHud
import com.dinohatchery.feature.minigame.meteor.component.MeteorPauseDialog
import com.dinohatchery.feature.minigame.meteor.component.MeteorReadyPanel
import com.dinohatchery.feature.minigame.meteor.component.MeteorSky
import com.dinohatchery.feature.minigame.meteor.component.MeteorView
import com.dinohatchery.feature.minigame.meteor.component.rememberMeteorFeedbackState
import com.dinohatchery.feature.minigame.result.MeteorResultDialog
import kotlinx.coroutines.isActive
import kotlinx.serialization.Serializable

/**
 * 3.3 운석 부수기. 탭 밖 전체 화면(하단 탭·재화바 없음, D-008).
 * @param debugSpeciesId 디버그 메뉴에서만: 보유하지 않은 공룡도 이 공룡(과 그 운석 보너스)으로 한다(러너와 같은 방식, D-223).
 */
@Serializable
data class MeteorRoute(val debugSpeciesId: String? = null) {
    companion object {
        /** SavedStateHandle 에 들어 있는 [debugSpeciesId] 의 키(속성 이름). */
        const val DEBUG_SPECIES_ID_KEY = "debugSpeciesId"
    }
}

/** [시작하기] 를 연타해도 게임 화면이 두 겹 쌓이지 않는다. */
fun NavController.navigateToMeteor(debugSpeciesId: String? = null) {
    navigate(MeteorRoute(debugSpeciesId)) { launchSingleTop = true }
}

fun NavGraphBuilder.meteorScreen(onExit: () -> Unit) {
    composable<MeteorRoute> { MeteorScreen(onExit = onExit) }
}

@Composable
fun MeteorScreen(
    onExit: () -> Unit,
    viewModel: MeteorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val frameTick = remember { mutableLongStateOf(0L) }
    val feedbackState = rememberMeteorFeedbackState(key = uiState.runId)
    val helperState = rememberMeteorHelperState(key = uiState.runId)

    // 게임 루프(Compose withFrameNanos): 하는 동안에만 돌며 시간을 반영하고 시간 막대를 다시 그린다.
    val isPlaying = uiState.phase == MeteorScreenPhase.Playing
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (isActive) {
            withFrameNanos { frameTimeNanos ->
                viewModel.onFrame()
                frameTick.longValue = frameTimeNanos
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner, feedbackState) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is MeteorEffect.Hit -> feedbackState.onHit(effect.x, effect.y, effect.strong, golden = effect.weakSpot)
                    MeteorEffect.Broken -> feedbackState.onBroken()
                    MeteorEffect.TimeUp -> feedbackState.onTimeUp()
                    is MeteorEffect.HelperHit -> helperState.onHelperHit(feedbackState, effect.strong)
                }
            }
        }
    }
    // 앱이 화면 밖으로 가면(홈 버튼, 전화 등) 자동으로 쉰다 → 아이가 없는 동안 시간이 줄지 않는다.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.onEvent(MeteorUiEvent.AppPaused)
    }
    // 결정: 하는 중 뒤로 가기 = 쉬기, 쉬는 중 = 계속하기, 이어 하기를 기다리는 중 = 쉬는 팝업(그만하기 선택 가능).
    BackHandler {
        when (val phase = uiState.phase) {
            MeteorScreenPhase.Playing -> viewModel.onEvent(MeteorUiEvent.PauseClicked)
            MeteorScreenPhase.Paused -> viewModel.onEvent(MeteorUiEvent.ResumeClicked)
            is MeteorScreenPhase.Ready -> if (phase.isResume) viewModel.onEvent(MeteorUiEvent.PauseClicked) else onExit()
            is MeteorScreenPhase.Finishing -> Unit
            is MeteorScreenPhase.Result -> onExit()
        }
    }

    MeteorContent(
        uiState = uiState,
        feedbackState = feedbackState,
        helperState = helperState,
        timeFraction = { viewModel.timeFraction },
        frameTick = { frameTick.longValue },
        onEvent = viewModel::onEvent,
        onExit = onExit,
    )
}

/**
 * 밤하늘 위: 상단 시간·단단함 → 가운데 큰 운석(두드리는 곳) → 아래 안내·연출 글자 + 단계별 팝업.
 * 상태 없는 화면이라 미리보기·테스트에 쓴다.
 */
@Composable
fun MeteorContent(
    uiState: MeteorUiState,
    feedbackState: MeteorFeedbackState,
    timeFraction: () -> Float,
    frameTick: () -> Long,
    onEvent: (MeteorUiEvent) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    helperState: MeteorHelperState = rememberMeteorHelperState(key = uiState.runId),
) {
    Box(modifier = modifier.fillMaxSize()) {
        MeteorSky(Modifier.fillMaxSize())
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MeteorHud(
                secondsLeft = uiState.secondsLeft,
                isTimerWarning = uiState.isTimerWarning,
                timeFraction = timeFraction,
                frameTick = frameTick,
                remainingDurability = uiState.remainingDurability,
                durability = uiState.durability,
                canPause = uiState.canPause,
                onPause = { onEvent(MeteorUiEvent.PauseClicked) },
            )
            // 함께하는 공룡과 운석 보너스(명세 12-2·12-4).
            val speciesId = uiState.characterSpeciesId
            val name = uiState.characterName
            if (speciesId != null && name != null) {
                MeteorBonusBar(speciesId = speciesId, name = name, bonus = uiState.meteorBonus)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                // 다시하기(runId 변경) → 부서진 운석을 새 판의 둥근 운석으로 다시 그린다.
                key(uiState.runId) {
                    val meteorDescription = stringResource(
                        R.string.cd_meteor,
                        formatAmount(uiState.remainingDurability.toLong()),
                    )
                    val weakSpotDescription = stringResource(R.string.cd_meteor_weak_spot)
                    MeteorView(
                        crackStage = uiState.crackStage,
                        feedbackState = feedbackState,
                        contentDescription = if (uiState.weakSpot != null) {
                            "$meteorDescription. $weakSpotDescription"
                        } else {
                            meteorDescription
                        },
                        enabled = uiState.canTap,
                        onTap = { x, y, fx, fy -> onEvent(MeteorUiEvent.MeteorTapped(x, y, fx, fy)) },
                        weakSpot = uiState.weakSpot,
                        finisher = uiState.isFinisherActive,
                        modifier = Modifier
                            .fillMaxWidth(METEOR_WIDTH_FRACTION)
                            .aspectRatio(1f)
                            .onSizeChanged { helperState.meteorSize = it },
                    )
                }
                // HELPER: 운석 왼쪽 아래에서 1초마다 공룡이 함께 두드린다.
                if (uiState.hasHelper && speciesId != null && name != null) {
                    MeteorHelperDino(
                        speciesId = speciesId,
                        name = name,
                        state = helperState,
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }
            // 안내·연출 글자 칸: 높이를 고정해 운석이 위아래로 움직이지 않게 한다.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BottomAreaMinHeight)
                    .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceL),
                contentAlignment = Alignment.Center,
            ) {
                when (val phase = uiState.phase) {
                    is MeteorScreenPhase.Ready -> MeteorReadyPanel(
                        isResume = phase.isResume,
                        timeLimitMillis = uiState.timeLimitMillis,
                        tapsToBreak = uiState.tapsToBreak,
                    )
                    is MeteorScreenPhase.Finishing -> MeteorFinishBanner(broken = phase.broken)
                    MeteorScreenPhase.Playing -> {
                        // 운석 보너스 안내 한 줄(명세 12-4): 마무리 구간 / 콤보 / 약점.
                        val finisherPercent = uiState.meteorBonus?.let { MeteorBonusCalculator(it).finisherPercent }
                        MeteorBonusStatus(
                            finisherTimes = finisherPercent
                                ?.takeIf { uiState.isFinisherActive }
                                ?.let { formatDecimal(it / PERCENT) },
                            combo = uiState.combo.takeIf { uiState.showsCombo },
                            showWeakSpotHint = uiState.weakSpot != null,
                        )
                    }
                    else -> Unit
                }
            }
        }
        when (val phase = uiState.phase) {
            MeteorScreenPhase.Paused -> MeteorPauseDialog(
                onResume = { onEvent(MeteorUiEvent.ResumeClicked) },
                onQuit = onExit,
            )
            is MeteorScreenPhase.Result -> MeteorResultDialog(
                run = phase.run,
                settlement = phase.settlement,
                affectionGains = uiState.affectionGains,
                onRetry = { onEvent(MeteorUiEvent.RetryClicked) },
                onLobby = onExit,
            )
            else -> Unit
        }
    }
}

/** 운석 칸은 화면 폭의 이 비율(정사각형). 아이 손가락이 넉넉히 닿게 크게. */
private const val METEOR_WIDTH_FRACTION = 0.9f
private val BottomAreaMinHeight = 150.dp
private const val PERCENT = 100.0

// ─── 미리보기 (가짜 UiState) ───

@Composable
private fun MeteorPreview(uiState: MeteorUiState) {
    DinoTheme {
        MeteorContent(
            uiState = uiState,
            feedbackState = rememberMeteorFeedbackState(key = 0),
            timeFraction = { uiState.secondsLeft / PREVIEW_TOTAL_SECONDS },
            frameTick = { 0L },
            onEvent = {},
            onExit = {},
        )
    }
}

private const val PREVIEW_TOTAL_SECONDS = 15f

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MeteorReadyPreview() {
    MeteorPreview(MeteorUiState())
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MeteorPlayingPreview() {
    MeteorPreview(
        MeteorUiState(
            phase = MeteorScreenPhase.Playing,
            remainingDurability = 70,
            crackStage = CrackStage.CRACK_1,
            secondsLeft = 9,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MeteorWarningPreview() {
    MeteorPreview(
        MeteorUiState(
            phase = MeteorScreenPhase.Playing,
            remainingDurability = 12,
            crackStage = CrackStage.CRACK_2,
            secondsLeft = 3,
            isTimerWarning = true,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MeteorWeakSpotPreview() {
    MeteorPreview(
        MeteorUiState(
            phase = MeteorScreenPhase.Playing,
            remainingDurability = 90,
            secondsLeft = 11,
            characterSpeciesId = "triceratops",
            characterName = "트리케라톱스",
            meteorBonus = MeteorBonus(MeteorBonusType.WEAK_SPOT),
            weakSpot = MeteorBonusCalculator(MeteorBonus(MeteorBonusType.WEAK_SPOT)).weakSpotAt(0L),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MeteorFinisherPreview() {
    MeteorPreview(
        MeteorUiState(
            phase = MeteorScreenPhase.Playing,
            remainingDurability = 30,
            crackStage = CrackStage.CRACK_2,
            secondsLeft = 6,
            characterSpeciesId = "ankylosaurus",
            characterName = "안킬로사우루스",
            meteorBonus = MeteorBonus(MeteorBonusType.FINISHER),
            isFinisherActive = true,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MeteorResumePreview() {
    MeteorPreview(
        MeteorUiState(
            phase = MeteorScreenPhase.Ready(isResume = true),
            remainingDurability = 48,
            crackStage = CrackStage.CRACK_1,
            secondsLeft = 7,
        ),
    )
}
