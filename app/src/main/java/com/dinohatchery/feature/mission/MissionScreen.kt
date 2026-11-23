package com.dinohatchery.feature.mission

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.CurrencyChip
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.DailyMissionBoard
import com.dinohatchery.domain.model.MissionType
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 6.0 일일 미션 (상단 바 미션 아이콘). */
@Serializable
data object MissionRoute

/** 같은 화면이 두 겹 쌓이지 않게 한다(아이콘 연타). */
fun NavController.navigateToMissions() {
    navigate(MissionRoute) { launchSingleTop = true }
}

fun NavGraphBuilder.missionScreen(onBackClick: () -> Unit, onOpenQuiz: () -> Unit) {
    composable<MissionRoute> { MissionScreen(onBackClick = onBackClick, onOpenQuiz = onOpenQuiz) }
}

/** 테스트에서 미션 [받기] 버튼·보너스 버튼을 찾을 때 쓰는 태그. */
fun missionClaimTag(slot: Int): String = "mission_claim_$slot"
const val MISSION_BONUS_CLAIM_TAG = "mission_bonus_claim"

/** 받은 다이아 한 번의 날아가기 연출. */
data class DiamondFlight(val id: Long, val key: Int, val diamonds: Long)

@Composable
fun MissionScreen(
    onBackClick: () -> Unit,
    onOpenQuiz: () -> Unit,
    viewModel: MissionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val flights = remember { mutableStateListOf<DiamondFlight>() }
    var nextId by remember { mutableLongStateOf(0L) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect -> flights += DiamondFlight(nextId++, effect.key, effect.diamonds) }
    }
    MissionContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onOpenQuiz = onOpenQuiz,
        flights = flights,
        onFlightFinished = { id -> flights.removeAll { it.id == id } },
    )
}

/**
 * 6.1 오늘의 미션 3개(진행도 + [받기]) → 모두 받기 보너스 → 오늘의 퀴즈 바로가기.
 * 결정(D-237): 재촉 표현을 넣지 않는다 — 남은 시간·"오늘만!"·깜빡임 없음. 안내는 "내일은 새 미션이 와요" 뿐.
 * 받으면 받은 칸에서 다이아가 오른쪽 위 다이아 보유량으로 날아간다(명세: 재화바로 날아가는 연출).
 */
@Composable
fun MissionContent(
    uiState: MissionUiState,
    onEvent: (MissionUiEvent) -> Unit,
    onBackClick: () -> Unit,
    onOpenQuiz: () -> Unit,
    modifier: Modifier = Modifier,
    flights: List<DiamondFlight> = emptyList(),
    onFlightFinished: (Long) -> Unit = {},
) {
    // 연출 위치: 버튼·다이아 보유량의 창 좌표를 기억했다가 이 화면 기준으로 바꾼다.
    val anchors = remember { mutableStateMapOf<Int, Offset>() }
    var target by remember { mutableStateOf(Offset.Unspecified) }
    var origin by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { origin = it.positionInWindow() },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            DinoBackTopBar(title = stringResource(R.string.screen_missions), onBackClick = onBackClick)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.missions_guide),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    uiState.diamond?.let { diamond ->
                        Spacer(Modifier.width(DinoDimens.SpaceS))
                        CurrencyChip(
                            iconRes = R.drawable.ic_diamond,
                            amount = diamond,
                            description = stringResource(R.string.currency_diamond_amount, formatAmount(diamond)),
                            modifier = Modifier.onGloballyPositioned { target = it.boundsInWindow().center },
                        )
                    }
                }
                val board = uiState.board
                when {
                    uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.padding(DinoDimens.SpaceXL))
                    board != null -> {
                        board.missions.forEach { mission ->
                            MissionCard(
                                mission = mission,
                                claiming = uiState.claimingKey != null,
                                onClaim = { onEvent(MissionUiEvent.ClaimMission(mission.slot)) },
                                onButtonPositioned = { anchors[mission.slot] = it },
                            )
                        }
                        BonusCard(
                            board = board,
                            claiming = uiState.claimingKey != null,
                            onClaim = { onEvent(MissionUiEvent.ClaimBonus) },
                            onButtonPositioned = { anchors[MissionUiState.BONUS_KEY] = it },
                        )
                    }
                }
                DinoSecondaryButton(
                    text = stringResource(R.string.action_go_quiz),
                    onClick = onOpenQuiz,
                    iconRes = R.drawable.ic_quiz,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(DinoDimens.SpaceL))
            }
        }
        flights.forEach { flight ->
            val start = anchors[flight.key]
            if (start == null || target == Offset.Unspecified) {
                LaunchedEffect(flight.id) { onFlightFinished(flight.id) }
            } else {
                FlyingDiamond(
                    start = start - origin,
                    end = target - origin,
                    diamonds = flight.diamonds,
                    onFinished = { onFlightFinished(flight.id) },
                )
            }
        }
    }

    when (uiState.dialog) {
        MissionDialog.ClaimFailed -> DinoPopup(
            title = stringResource(R.string.mission_claim_failed_title),
            message = stringResource(R.string.mission_claim_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = { onEvent(MissionUiEvent.DismissDialog) },
            onDismissRequest = { onEvent(MissionUiEvent.DismissDialog) },
        )
        MissionDialog.DayChanged -> DinoPopup(
            title = stringResource(R.string.mission_day_changed_title),
            message = stringResource(R.string.mission_day_changed_message),
            iconRes = R.drawable.ic_mission,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = { onEvent(MissionUiEvent.DismissDialog) },
            onDismissRequest = { onEvent(MissionUiEvent.DismissDialog) },
        )
        null -> Unit
    }
}

@Composable
private fun MissionCard(
    mission: DailyMission,
    claiming: Boolean,
    onClaim: () -> Unit,
    onButtonPositioned: (Offset) -> Unit,
) {
    val title = stringResource(mission.type.labelRes(), formatAmount(mission.target.toLong()))
    val diamonds = formatAmount(GameConfig.Mission.DIAMONDS_PER_MISSION)
    val description = when {
        mission.claimed -> stringResource(R.string.cd_mission_card_claimed, title, diamonds)
        mission.isComplete -> stringResource(R.string.cd_mission_card_ready, title, diamonds)
        else -> stringResource(
            R.string.cd_mission_card,
            title,
            formatAmount(mission.progress.toLong()),
            formatAmount(mission.target.toLong()),
            diamonds,
        )
    }
    MissionCardFrame(highlighted = mission.canClaim) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            MissionIconBadge(mission.type)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { (mission.progress.toFloat() / mission.target).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ProgressHeight)
                        .clip(CircleShape),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            R.string.mission_progress,
                            formatAmount(mission.progress.toLong()),
                            formatAmount(mission.target.toLong()),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    DiamondAmount(diamonds = diamonds)
                }
            }
        }
        Spacer(Modifier.width(DinoDimens.SpaceS))
        ClaimButton(
            claimed = mission.claimed,
            enabled = mission.canClaim && !claiming,
            onClick = onClaim,
            modifier = Modifier
                .testTag(missionClaimTag(mission.slot))
                .onGloballyPositioned { onButtonPositioned(it.boundsInWindow().center) },
        )
    }
}

@Composable
private fun BonusCard(
    board: DailyMissionBoard,
    claiming: Boolean,
    onClaim: () -> Unit,
    onButtonPositioned: (Offset) -> Unit,
) {
    val claimedCount = board.missions.count { it.claimed }
    MissionCardFrame(highlighted = board.canClaimBonus) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Box(
                modifier = Modifier
                    .size(IconBox)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gift_color),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Text(text = stringResource(R.string.mission_bonus_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(if (board.bonusClaimed) R.string.mission_bonus_done else R.string.mission_bonus_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            R.string.mission_progress,
                            formatAmount(claimedCount.toLong()),
                            formatAmount(board.missions.size.toLong()),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    DiamondAmount(diamonds = formatAmount(GameConfig.Mission.ALL_CLEAR_BONUS_DIAMONDS))
                }
            }
        }
        Spacer(Modifier.width(DinoDimens.SpaceS))
        ClaimButton(
            claimed = board.bonusClaimed,
            enabled = board.canClaimBonus && !claiming,
            onClick = onClaim,
            modifier = Modifier
                .testTag(MISSION_BONUS_CLAIM_TAG)
                .onGloballyPositioned { onButtonPositioned(it.boundsInWindow().center) },
        )
    }
}

@Composable
private fun MissionCardFrame(highlighted: Boolean, content: @Composable RowScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            CardBorder,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceM),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun MissionIconBadge(type: MissionType) {
    val icon = type.icon()
    Box(
        modifier = Modifier
            .size(IconBox)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon.res),
            contentDescription = null, // 옆의 미션 글자가 같은 내용을 읽어 준다
            tint = if (icon.colored) Color.Unspecified else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(DinoDimens.IconLarge),
        )
    }
}

@Composable
private fun DiamondAmount(diamonds: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
        Icon(
            painter = painterResource(R.drawable.ic_diamond),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(DinoDimens.IconSmall),
        )
        Text(text = stringResource(R.string.mission_reward, diamonds), style = MaterialTheme.typography.titleSmall)
    }
}

/** [받기] 또는 받은 뒤 "받았어요". 받을 수 없을 때도 자리를 지켜 카드 높이·폭이 흔들리지 않는다. */
@Composable
private fun ClaimButton(claimed: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (claimed) {
        Row(
            modifier = modifier
                .widthIn(min = ClaimButtonWidth)
                .heightIn(min = DinoDimens.MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(DinoDimens.Icon),
            )
            Text(
                text = stringResource(R.string.mission_claimed),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        Button(
            onClick = withUiSound(SoundKey.UI_TAP, onClick),
            enabled = enabled,
            shape = MaterialTheme.shapes.large,
            modifier = modifier
                .widthIn(min = ClaimButtonWidth)
                .heightIn(min = DinoDimens.MinTouchTarget),
        ) {
            Text(text = stringResource(R.string.action_claim_mission), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** 다이아 아이콘 + "+3" 이 받은 칸에서 둥글게 떠올라 다이아 보유량으로 날아간다. */
@Composable
private fun FlyingDiamond(start: Offset, end: Offset, diamonds: Long, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(FLIGHT_MILLIS, easing = FastOutSlowInEasing))
        currentOnFinished()
    }
    val arcPx = with(LocalDensity.current) { FlightArc.toPx() }
    val halfPx = with(LocalDensity.current) { (FlightIcon / 2).toPx() }
    val p = progress.value
    val position = lerp(start, end, p) - Offset(0f, arcPx * sin(PI * p).toFloat())
    Row(
        modifier = Modifier
            .offset { IntOffset((position.x - halfPx).roundToInt(), (position.y - halfPx).roundToInt()) }
            .graphicsLayer {
                val scale = 1f - FLIGHT_SHRINK * p
                scaleX = scale
                scaleY = scale
            }
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_diamond),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(FlightIcon),
        )
        Text(
            text = stringResource(R.string.mission_diamond_plus, formatAmount(diamonds)),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private const val FLIGHT_MILLIS = 800
private const val FLIGHT_SHRINK = 0.4f
private val FlightArc = 48.dp
private val FlightIcon = 32.dp
private val IconBox = 48.dp
private val CardBorder = 2.dp
private val ProgressHeight = 10.dp
private val ClaimButtonWidth = 88.dp

// ─── 미리보기 (가짜 UiState) ───

private fun previewBoard(bonusClaimed: Boolean = false) = DailyMissionBoard(
    dateKey = "2026-11-22",
    missions = listOf(
        DailyMission("2026-11-22", 0, MissionType.TAP_EGG, 200, 120, claimed = false),
        DailyMission("2026-11-22", 1, MissionType.RUN_DISTANCE, 300, 300, claimed = false),
        DailyMission("2026-11-22", 2, MissionType.QUIZ_CORRECT, 1, 1, claimed = true),
    ),
    bonusClaimed = bonusClaimed,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MissionContentPreview() {
    DinoTheme {
        MissionContent(
            uiState = MissionUiState(isLoading = false, board = previewBoard(), diamond = 62),
            onEvent = {},
            onBackClick = {},
            onOpenQuiz = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MissionContentAllDonePreview() {
    val board = previewBoard(bonusClaimed = true).let { b -> b.copy(missions = b.missions.map { it.copy(progress = it.target, claimed = true) }) }
    DinoTheme {
        MissionContent(
            uiState = MissionUiState(isLoading = false, board = board, diamond = 76),
            onEvent = {},
            onBackClick = {},
            onOpenQuiz = {},
        )
    }
}
