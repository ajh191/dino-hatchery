package com.dinohatchery.feature.minigame.runner

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.runner.ObstacleKind
import com.dinohatchery.domain.logic.runner.RunnerEngine
import com.dinohatchery.domain.logic.runner.RunnerWorldView
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.feature.minigame.result.RunnerResultDialog
import com.dinohatchery.core.designsystem.dino.GridDinoFrameBounds
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.feature.minigame.runner.component.GROUND_LEVEL
import com.dinohatchery.feature.minigame.runner.component.RunnerControls
import com.dinohatchery.feature.minigame.runner.component.RunnerCountdownOverlay
import com.dinohatchery.feature.minigame.runner.component.RunnerGameCanvas
import com.dinohatchery.feature.minigame.runner.component.RunnerAbilitySlot
import com.dinohatchery.feature.minigame.runner.component.RunnerAbilityTip
import com.dinohatchery.feature.minigame.runner.component.RunnerHudWithStatus
import com.dinohatchery.feature.minigame.runner.component.RunnerPauseDialog
import com.dinohatchery.feature.minigame.runner.component.RunnerReadyOverlay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * 3.2 공룡 러닝. 탭 밖 전체 화면(하단 탭·재화바 없음, D-008).
 * @param debugSpeciesId 디버그 메뉴에서만: 보유하지 않은 공룡도 이 공룡으로 달린다(결정 D-223). 보통은 null(고른 플레이 캐릭터).
 */
@Serializable
data class RunnerRoute(val debugSpeciesId: String? = null) {
    companion object {
        /** SavedStateHandle 에 들어 있는 [debugSpeciesId] 의 키(속성 이름). */
        const val DEBUG_SPECIES_ID_KEY = "debugSpeciesId"
    }
}

/** [시작하기] 를 연타해도 게임 화면이 두 겹 쌓이지 않는다. */
fun NavController.navigateToRunner(debugSpeciesId: String? = null) {
    navigate(RunnerRoute(debugSpeciesId)) { launchSingleTop = true }
}

fun NavGraphBuilder.runnerScreen(onExit: () -> Unit) {
    composable<RunnerRoute> { RunnerScreen(onExit = onExit) }
}

@Composable
fun RunnerScreen(
    onExit: () -> Unit,
    viewModel: RunnerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val frameTick = remember { mutableLongStateOf(0L) }

    // 게임 루프: 달리는 동안에만 돈다(멈춰 있을 때는 프레임을 요청하지 않아 배터리를 아낀다).
    // 프레임 시각을 같은 프레임 안에서 기록 → 그 프레임의 그리기에 바로 반영된다.
    val isPlaying = uiState.phase == RunnerPhase.Playing
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (isActive) {
            withFrameNanos { frameTimeNanos ->
                viewModel.onFrame(frameTimeNanos)
                frameTick.longValue = frameTimeNanos
            }
        }
    }
    // 앱이 백그라운드로 가면(홈 버튼, 전화 등) 자동으로 일시정지한다.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.onEvent(RunnerUiEvent.AppPaused)
    }
    // 결정: 달리는 중 뒤로 가기 = 일시정지, 일시정지 중 = 계속하기 → 실수로 게임에서 나가지 않는다.
    BackHandler {
        when (uiState.phase) {
            RunnerPhase.Playing, is RunnerPhase.Countdown -> viewModel.onEvent(RunnerUiEvent.PauseClicked)
            RunnerPhase.Paused -> viewModel.onEvent(RunnerUiEvent.ResumeClicked)
            RunnerPhase.Finishing -> Unit
            RunnerPhase.Ready, is RunnerPhase.Result -> onExit()
        }
    }

    RunnerContent(
        uiState = uiState,
        worldProvider = { viewModel.world },
        alphaProvider = { viewModel.renderAlpha },
        frameTick = { frameTick.longValue },
        abilityCooldownProvider = { viewModel.abilityCooldownProgress },
        abilityRunningProvider = { viewModel.abilityRunningProgress },
        onEvent = viewModel::onEvent,
        onExit = onExit,
    )
}

/** 게임 화면 + 상단 표시 + 단계별 안내·팝업. 상태 없는 화면이라 미리보기·테스트에 쓴다. */
@Composable
fun RunnerContent(
    uiState: RunnerUiState,
    worldProvider: () -> RunnerWorldView,
    alphaProvider: () -> Float,
    frameTick: () -> Long,
    onEvent: (RunnerUiEvent) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    abilityCooldownProvider: () -> Float = { 1f },
    abilityRunningProvider: () -> Float = { 0f },
) {
    val phase = uiState.phase
    // 부딪히면 화면이 살짝 흔들린다.
    val shake = remember { Animatable(0f) }
    val crashed = phase == RunnerPhase.Finishing && worldProvider().crashedObstacleId != null
    LaunchedEffect(crashed) {
        // 흔들기가 끝나기 전에 새 판이 시작되면(느린 기기) 흔들린 자리에 멈춰 있지 않게 제자리로 돌린다.
        if (!crashed) {
            shake.snapTo(0f)
            return@LaunchedEffect
        }
        repeat(SHAKE_COUNT) {
            shake.animateTo(SHAKE_PX, tween(SHAKE_STEP_MILLIS))
            shake.animateTo(-SHAKE_PX, tween(SHAKE_STEP_MILLIS))
        }
        shake.animateTo(0f, tween(SHAKE_STEP_MILLIS))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 다시하기(runId 변경) → 멈춰 있던 그림을 새 판으로 다시 그린다.
        key(uiState.runId) {
            RunnerGameCanvas(
                worldProvider = worldProvider,
                alphaProvider = alphaProvider,
                frameTick = frameTick,
                characterSpeciesId = uiState.characterSpeciesId,
                onWidthChanged = { onEvent(RunnerUiEvent.ViewSized(it)) },
                modifier = Modifier
                    .fillMaxSize()
                    // 정수 픽셀만 흔든다 → 공룡 도트가 흐려지지 않는다.
                    .graphicsLayer { translationX = shake.value.roundToInt().toFloat() },
            )
        }
        // 조작 버튼은 땅 아래 빈 흙 부분에 둔다 → 버튼이 공룡·장애물을 가리지 않는다.
        RunnerControls(
            enabled = uiState.canControl,
            onJump = { onEvent(RunnerUiEvent.Jump) },
            onJumpRelease = { onEvent(RunnerUiEvent.JumpReleased) },
            onSlidePress = { onEvent(RunnerUiEvent.SlidePressed) },
            onSlideRelease = { onEvent(RunnerUiEvent.SlideReleased) },
            hint = uiState.obstacleHint,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = DinoDimens.SpaceXL),
        )
        // 능력 칸(명세 12-2): 가로는 오른쪽 끝, 세로는 화면 가운데(결정 D-225). 액티브면 큰 능력 버튼,
        // 패시브만 있으면 작은 아이콘. 안내·팝업보다 먼저 그려서 그 아래에 깔린다.
        uiState.ability?.let { ability ->
            RunnerAbilitySlot(
                hud = ability,
                ready = uiState.abilityReady,
                running = uiState.abilityRunning,
                enabled = uiState.canUseAbility,
                cooldownProgress = abilityCooldownProvider,
                runningProgress = abilityRunningProvider,
                frameTick = frameTick,
                onPress = { onEvent(RunnerUiEvent.AbilityPressed) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = DinoDimens.SpaceL),
            )
        }
        RunnerHudWithStatus(
            distanceMeters = uiState.distanceMeters,
            coins = uiState.coins,
            bestScore = uiState.bestScore,
            canPause = uiState.canPause,
            onPause = { onEvent(RunnerUiEvent.PauseClicked) },
            shields = uiState.shields,
            revives = uiState.revives,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        // 안내는 하늘 가운데(땅 위)에 띄운다.
        val overlayCenter = Modifier
            .align(Alignment.TopCenter)
            .padding(top = maxHeight * OVERLAY_TOP)
        when (phase) {
            RunnerPhase.Ready -> RunnerReadyOverlay(overlayCenter, tip = uiState.abilityTip())
            is RunnerPhase.Countdown -> RunnerCountdownOverlay(phase.secondsLeft, overlayCenter)
            RunnerPhase.Paused -> RunnerPauseDialog(
                onResume = { onEvent(RunnerUiEvent.ResumeClicked) },
                onQuit = { onEvent(RunnerUiEvent.QuitClicked) },
            )
            is RunnerPhase.Result -> RunnerResultDialog(
                run = phase.run,
                settlement = phase.settlement,
                affectionGains = uiState.affectionGains,
                onRetry = { onEvent(RunnerUiEvent.RetryClicked) },
                onLobby = onExit,
            )
            RunnerPhase.Playing, RunnerPhase.Finishing -> Unit
        }
    }
}

/** 능력 안내 말풍선 내용(처음 그 공룡으로 할 때만). 아이콘은 버튼으로 쓰는 액티브, 없으면 첫 패시브. */
private fun RunnerUiState.abilityTip(): RunnerAbilityTip? {
    if (!showAbilityTip) return null
    val hud = ability ?: return null
    val speciesId = characterSpeciesId ?: return null
    val icon = hud.activeType ?: hud.passiveTypes.firstOrNull() ?: return null
    return RunnerAbilityTip(speciesId, hud.name, hud.description, icon, hud.bonusItem)
}

/** 안내 패널 위쪽 위치(화면 높이 대비). 땅([GROUND_LEVEL]) 위 하늘에 온다. */
private const val OVERLAY_TOP = GROUND_LEVEL * 0.3f
private const val SHAKE_COUNT = 3
private const val SHAKE_PX = 14f
private const val SHAKE_STEP_MILLIS = 40

// ─── 미리보기 (가짜 월드·UiState) ───

/** 나무 위 코인 아치, 다가오는 익룡과 운석이 있는 장면(벨로키랍토르 모양). */
private fun previewWorld(): RunnerWorldView = RunnerEngine(
    Random(PREVIEW_SEED),
    autoSpawn = false,
    character = GridDinoFrameBounds.runnerCharacter("velociraptor") ?: RunnerCharacter.Fallback,
).apply {
    placeObstacle(ObstacleKind.TREE, x = 5.0)
    placeCoin(centerX = 5.0, centerY = 1.35)
    placeCoin(centerX = 5.7, centerY = 1.85)
    placeCoin(centerX = 6.4, centerY = 1.35)
    placeObstacle(ObstacleKind.PTEROSAUR, x = 8.4)
    placeObstacle(ObstacleKind.METEOR, x = 10.2)
    repeat(PREVIEW_STEPS) { step(1.0 / 120) }
}

private const val PREVIEW_SEED = 7
private const val PREVIEW_STEPS = 6

@Composable
private fun RunnerPreview(uiState: RunnerUiState) {
    val world = remember { previewWorld() }
    DinoTheme {
        RunnerContent(
            uiState = uiState,
            worldProvider = { world },
            alphaProvider = { 1f },
            frameTick = { 0L },
            onEvent = {},
            onExit = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun RunnerPlayingPreview() {
    RunnerPreview(
        RunnerUiState(
            phase = RunnerPhase.Playing,
            distanceMeters = 123,
            coins = 7,
            bestScore = 456,
            characterSpeciesId = "velociraptor",
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun RunnerReadyPreview() {
    RunnerPreview(RunnerUiState(phase = RunnerPhase.Ready, characterSpeciesId = "velociraptor"))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun RunnerCountdownPreview() {
    RunnerPreview(
        RunnerUiState(phase = RunnerPhase.Countdown(2), distanceMeters = 87, coins = 3, characterSpeciesId = "velociraptor"),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun RunnerSettleFailedPreview() {
    RunnerPreview(
        RunnerUiState(
            phase = RunnerPhase.Result(RunnerRunResult(distanceMeters = 87, coins = 3), settlement = null),
            characterSpeciesId = "velociraptor",
        ),
    )
}

/** 능력 버튼(쿨타임 중)과 왼쪽 위 보호막·부활 아이콘이 있는 장면 (명세 12-2). */
@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun RunnerAbilityPreview() {
    RunnerPreview(
        RunnerUiState(
            phase = RunnerPhase.Playing,
            distanceMeters = 123,
            coins = 7,
            characterSpeciesId = "velociraptor",
            ability = RunnerAbilityHud(
                name = "쿵쿵 방패",
                activeType = RunnerAbilityType.TIMED_SHIELD,
                passiveTypes = listOf(RunnerAbilityType.REVIVE),
            ),
            abilityReady = true,
            shields = 2,
            revives = 1,
        ),
    )
}
