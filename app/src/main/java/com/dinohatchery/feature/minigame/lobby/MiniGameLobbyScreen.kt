package com.dinohatchery.feature.minigame.lobby

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.PixelFrameDefaults
import com.dinohatchery.core.designsystem.component.pixelFrame
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.formatSeconds
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.RunGoal
import kotlinx.serialization.Serializable

/** 3.0 미니게임 센터 로비 (하단 탭 3). */
@Serializable
data object MiniGameRoute

fun NavGraphBuilder.miniGameScreen(
    onOpenRunner: () -> Unit,
    onOpenMeteor: () -> Unit,
    onOpenCharacterSelect: () -> Unit,
) {
    composable<MiniGameRoute> {
        MiniGameLobbyScreen(
            onOpenRunner = onOpenRunner,
            onOpenMeteor = onOpenMeteor,
            onOpenCharacterSelect = onOpenCharacterSelect,
        )
    }
}

@Composable
fun MiniGameLobbyScreen(
    onOpenRunner: () -> Unit,
    onOpenMeteor: () -> Unit,
    onOpenCharacterSelect: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MiniGameLobbyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MiniGameLobbyContent(
        uiState = uiState,
        onOpenRunner = onOpenRunner,
        onOpenMeteor = onOpenMeteor,
        onOpenCharacterSelect = onOpenCharacterSelect,
        modifier = modifier,
    )
}

/** 3.1 게임 로비: 함께 뛸 친구(플레이 캐릭터, 눌러서 바꾸기) + 게임 고르기 카드. */
@Composable
fun MiniGameLobbyContent(
    uiState: MiniGameLobbyUiState,
    onOpenRunner: () -> Unit,
    onOpenMeteor: () -> Unit,
    onOpenCharacterSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
    ) {
        Text(text = stringResource(R.string.screen_minigame), style = MaterialTheme.typography.titleLarge)
        uiState.character?.let { PlayCharacterCard(character = it, onClick = onOpenCharacterSelect) }
        GameModeCard(
            iconRes = R.drawable.ic_game_runner,
            iconBackground = MaterialTheme.colorScheme.secondaryContainer,
            title = stringResource(R.string.minigame_runner_title),
            description = stringResource(R.string.minigame_runner_desc),
            record = if (uiState.runnerBestScore > 0) {
                stringResource(R.string.minigame_best_record, formatAmount(uiState.runnerBestScore))
            } else {
                stringResource(R.string.minigame_no_record)
            },
            buttonText = stringResource(R.string.action_play),
            // 결정: 불러오기 전에도 누를 수 있다. 기록·캐릭터 표시와 상관없이 게임은 시작된다.
            onPlay = onOpenRunner,
            playTag = RUNNER_PLAY_TAG,
            extra = uiState.runGoal?.let { goal -> { RunGoalBar(goal) } },
        )
        val meteorBest = uiState.meteorBestClearMillis
        GameModeCard(
            iconRes = R.drawable.ic_game_meteor,
            iconBackground = MaterialTheme.colorScheme.primaryContainer,
            title = stringResource(R.string.minigame_meteor_title),
            description = stringResource(
                R.string.minigame_meteor_desc,
                formatAmount(GameConfig.Meteor.TIME_LIMIT_MILLIS / MILLIS_PER_SECOND),
            ),
            record = if (meteorBest != null) {
                stringResource(R.string.minigame_meteor_best_record, formatSeconds(meteorBest))
            } else {
                stringResource(R.string.minigame_no_record)
            },
            buttonText = stringResource(R.string.action_play),
            onPlay = onOpenMeteor,
            playTag = METEOR_PLAY_TAG,
        )
    }
}

/**
 * 현재 플레이 캐릭터 (3.1). 카드 전체를 누르면 캐릭터 선택(3.2.1, FN-GAME-003)으로 간다.
 * 결정: [바꾸기] 는 카드 안의 표시일 뿐 따로 누르는 버튼이 아니다 → TalkBack 이 카드 하나로 읽고, 어디를 눌러도 된다.
 */
@Composable
private fun PlayCharacterCard(character: PlayCharacterUi, onClick: () -> Unit) {
    val description = stringResource(R.string.cd_play_character, character.name)
    val clickLabel = stringResource(R.string.action_change_character_label)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(PLAY_CHARACTER_CARD_TAG)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            // 카드 설명 한 문장만 읽게 안쪽 글자는 숨긴다.
            modifier = Modifier
                .padding(DinoDimens.SpaceL)
                .clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            // 결정(D-207): 지금 캐릭터는 숨 쉬는 도트 그림 + 등급 도트 테두리. 카드 설명이 이름을 읽어 준다.
            Box(
                modifier = Modifier
                    .size(CharacterImageSize)
                    .pixelFrame(PixelFrameDefaults.grade(character.grade), DinoColors.gradeContainer(character.grade))
                    .padding(PixelFrameDefaults.Thickness),
            ) {
                DinoImage(speciesId = character.speciesId, animate = true, modifier = Modifier.fillMaxSize())
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
            ) {
                Text(
                    text = stringResource(R.string.minigame_character_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = character.name, style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = stringResource(R.string.action_change_character),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
            )
        }
    }
}

/** 테스트에서 로비의 플레이 캐릭터 카드·게임별 [시작하기] 버튼을 찾을 때 쓰는 태그. */
const val PLAY_CHARACTER_CARD_TAG = "play_character_card"
const val RUNNER_PLAY_TAG = "minigame_play_runner"
const val METEOR_PLAY_TAG = "minigame_play_meteor"

private const val MILLIS_PER_SECOND = 1_000L

/**
 * 게임 고르기 카드: 아이콘 + 이름 + 설명 + 최고 기록 + 큰 [시작하기] 버튼.
 * @param onPlay null 이면 아직 할 수 없는 게임(버튼 비활성).
 */
@Composable
private fun GameModeCard(
    @DrawableRes iconRes: Int,
    iconBackground: Color,
    title: String,
    description: String,
    record: String?,
    buttonText: String,
    onPlay: (() -> Unit)?,
    playTag: String,
    extra: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CardBorder, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
            ) {
                Box(
                    modifier = Modifier
                        .size(ModeIconBox)
                        .clip(CircleShape)
                        .background(iconBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null, // 옆의 게임 이름이 같은 내용을 읽어 준다
                        tint = Color.Unspecified,
                        modifier = Modifier.size(ModeIconSize),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (record != null) {
                        Text(text = record, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            extra?.invoke()
            DinoPrimaryButton(
                text = buttonText,
                onClick = { onPlay?.invoke() },
                enabled = onPlay != null,
                iconRes = if (onPlay != null) R.drawable.ic_tab_minigame else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(playTag),
            )
        }
    }
}

/** 테스트에서 러닝 다음 기록 목표 막대를 찾을 때 쓰는 태그. */
const val RUN_GOAL_TAG = "run_goal"

/**
 * 3.1 러닝 "다음 목표: 1,000m (다이아 20)" 진행 막대 (FN-ECON-003). 막대 = 최고 기록 ÷ 목표 거리.
 * 모든 단계를 달성하면 "모든 기록을 달성했어요!".
 */
@Composable
private fun RunGoalBar(goal: RunGoal) {
    val next = goal.next
    val description = if (next != null) {
        stringResource(
            R.string.cd_runner_goal,
            formatAmount(next.distanceMeters.toLong()),
            formatAmount(next.diamonds),
            formatAmount(goal.bestMeters),
        )
    } else {
        stringResource(R.string.runner_goal_all_done)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceM)
            .testTag(RUN_GOAL_TAG)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
            Icon(
                painter = painterResource(R.drawable.ic_diamond),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(DinoDimens.IconSmall),
            )
            Text(
                text = if (next != null) {
                    stringResource(R.string.runner_goal_next, formatAmount(next.distanceMeters.toLong()), formatAmount(next.diamonds))
                } else {
                    stringResource(R.string.runner_goal_all_done)
                },
                style = MaterialTheme.typography.titleSmall,
            )
        }
        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(GoalBarHeight)
                .clip(CircleShape),
        )
        if (next != null) {
            Text(
                text = stringResource(
                    R.string.runner_goal_best,
                    formatAmount(goal.bestMeters.coerceAtMost(next.distanceMeters.toLong())),
                    formatAmount(next.distanceMeters.toLong()),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val GoalBarHeight = 10.dp
private val CharacterImageSize = 88.dp
private val ModeIconBox = 56.dp
private val ModeIconSize = 36.dp
private val CardBorder = 2.dp

// ─── 미리보기 (가짜 UiState) ───

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MiniGameLobbyPreview() {
    DinoTheme {
        MiniGameLobbyContent(
            uiState = MiniGameLobbyUiState(
                isLoading = false,
                character = PlayCharacterUi(name = "벨로키랍토르", speciesId = "velociraptor", grade = EggGrade.COMMON),
                runnerBestScore = 1_234,
                meteorBestClearMillis = 12_345,
                runGoal = RunGoal(next = GameConfig.RunMilestones.ALL[2], bestMeters = 1_234),
            ),
            onOpenRunner = {},
            onOpenMeteor = {},
            onOpenCharacterSelect = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MiniGameLobbyNoRecordPreview() {
    DinoTheme {
        MiniGameLobbyContent(
            uiState = MiniGameLobbyUiState(isLoading = false),
            onOpenRunner = {},
            onOpenMeteor = {},
            onOpenCharacterSelect = {},
        )
    }
}
