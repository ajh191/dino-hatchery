package com.dinohatchery.feature.minigame.lobby

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinosaurImage
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.EggGrade
import kotlinx.serialization.Serializable

/** 3.0 미니게임 센터 로비 (하단 탭 3). */
@Serializable
data object MiniGameRoute

fun NavGraphBuilder.miniGameScreen(onOpenRunner: () -> Unit) {
    composable<MiniGameRoute> { MiniGameLobbyScreen(onOpenRunner = onOpenRunner) }
}

@Composable
fun MiniGameLobbyScreen(
    onOpenRunner: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MiniGameLobbyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MiniGameLobbyContent(uiState = uiState, onOpenRunner = onOpenRunner, modifier = modifier)
}

/** 3.1 게임 로비: 함께 뛸 친구(플레이 캐릭터) + 게임 고르기 카드. */
@Composable
fun MiniGameLobbyContent(
    uiState: MiniGameLobbyUiState,
    onOpenRunner: () -> Unit,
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
        uiState.character?.let { PlayCharacterCard(it) }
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
        )
        // FN-GAME-002 운석 부수기는 다음 단계에서 만든다. 자리만 보여 주고 누를 수 없게 둔다.
        GameModeCard(
            iconRes = R.drawable.ic_game_meteor,
            iconBackground = MaterialTheme.colorScheme.primaryContainer,
            title = stringResource(R.string.minigame_meteor_title),
            description = stringResource(R.string.minigame_meteor_desc),
            record = null,
            buttonText = stringResource(R.string.screen_coming_soon),
            onPlay = null,
        )
    }
}

/** 현재 플레이 캐릭터 (3.1). 선택 기능(FN-GAME-003)은 다음 단계. */
@Composable
private fun PlayCharacterCard(character: PlayCharacterUi) {
    val description = stringResource(R.string.cd_play_character, character.name)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            DinosaurImage(
                imageRes = character.imageRes,
                contentDescription = null,
                modifier = Modifier
                    .size(CharacterImageSize)
                    .clip(MaterialTheme.shapes.medium)
                    .background(DinoColors.gradeContainer(character.grade))
                    .padding(DinoDimens.SpaceS),
            )
            Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Text(
                    text = stringResource(R.string.minigame_character_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = character.name, style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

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
            DinoPrimaryButton(
                text = buttonText,
                onClick = { onPlay?.invoke() },
                enabled = onPlay != null,
                iconRes = if (onPlay != null) R.drawable.ic_tab_minigame else null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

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
                character = PlayCharacterUi(name = "벨로키랍토르", imageRes = "dino_velociraptor", grade = EggGrade.COMMON),
                runnerBestScore = 1_234,
            ),
            onOpenRunner = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun MiniGameLobbyNoRecordPreview() {
    DinoTheme { MiniGameLobbyContent(uiState = MiniGameLobbyUiState(isLoading = false), onOpenRunner = {}) }
}
