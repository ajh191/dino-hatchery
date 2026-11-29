package com.dinohatchery.feature.expedition

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DestinationStyle
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ExpeditionDestinations
import com.dinohatchery.core.designsystem.component.AffectionGainLine
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.component.RewardList
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.remainingTimeText
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Reward
import kotlinx.serialization.Serializable

/** 테스트에서 탐험지 카드·버튼을 찾을 때 쓰는 태그. */
fun expeditionCardTag(destinationId: String): String = "expedition_card_$destinationId"
fun expeditionSendTag(destinationId: String): String = "expedition_send_$destinationId"
fun expeditionClaimTag(destinationId: String): String = "expedition_claim_$destinationId"
fun expeditionCancelTag(destinationId: String): String = "expedition_cancel_$destinationId"

/** 4.2 탐험하기 — 하단 탭 (결정 D-266: 상점의 세그먼트에서 탭으로 옮김). */
@Serializable
data object ExpeditionRoute

/** @param onOpenSetup 탐험지 카드의 [탐험 보내기] → 그 탐험지의 탐험 준비 화면. */
fun NavGraphBuilder.expeditionScreen(onOpenSetup: (destinationId: String) -> Unit) {
    composable<ExpeditionRoute> { ExpeditionScreen(onOpenSetup = onOpenSetup) }
}

/**
 * 4.2 탐험하기. ViewModel 을 연결하고 상태 없는 [ExpeditionContent] 에 넘긴다.
 * @param onOpenSetup [탐험 보내기] → 그 탐험지의 탐험 준비 화면.
 */
@Composable
fun ExpeditionScreen(
    onOpenSetup: (destinationId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExpeditionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExpeditionContent(uiState = uiState, onEvent = viewModel::onEvent, onOpenSetup = onOpenSetup, modifier = modifier)
}

/** 제목·안내 → 탐험지 카드 3장(GameConfig 순서) → 돌아온 선물 팝업. */
@Composable
fun ExpeditionContent(
    uiState: ExpeditionUiState,
    onEvent: (ExpeditionUiEvent) -> Unit,
    onOpenSetup: (destinationId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = DinoDimens.SpaceL,
            end = DinoDimens.SpaceL,
            top = DinoDimens.SpaceM,
            bottom = DinoDimens.SpaceXL,
        ),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
    ) {
        // 다른 탭(부화장·도감·미니게임)처럼 맨 위에 화면 제목.
        item(key = "#title") {
            Text(
                text = stringResource(R.string.screen_expedition),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "#guide") {
            Text(
                text = stringResource(R.string.expedition_board_guide),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!uiState.isLoading) {
            items(uiState.cards, key = { it.destinationId }) { card ->
                DestinationCard(
                    card = card,
                    claiming = card.expeditionIdOrNull() != null && card.expeditionIdOrNull() == uiState.claimingId,
                    onSend = { onOpenSetup(card.destinationId) },
                    onClaim = { id -> onEvent(ExpeditionUiEvent.ClaimClicked(id)) },
                    onCancel = { id -> onEvent(ExpeditionUiEvent.CancelClicked(id)) },
                )
            }
        }
    }

    uiState.dialog?.let { dialog ->
        ExpeditionDialogHost(
            dialog = dialog,
            affectionGains = uiState.affectionGains,
            onDismiss = { onEvent(ExpeditionUiEvent.DismissDialog) },
            onConfirmCancel = { onEvent(ExpeditionUiEvent.ConfirmCancel) },
        )
    }
}

private fun DestinationCardUi.expeditionIdOrNull(): Long? = when (this) {
    is DestinationCardUi.Idle -> null
    is DestinationCardUi.InProgress -> expeditionId
    is DestinationCardUi.Finished -> expeditionId
}

/**
 * 탐험지 카드: [그림] 이름·설명 / (탐험 중) 함께 간 친구 + 남은 시간 + 진행 막대 / 버튼.
 * 쉬는 중 = [탐험 보내기], 탐험 중 = 남은 시간 + [탐험 그만두기](D-301), 끝남 = 주황 테두리 + [보상 받기].
 */
@Composable
private fun DestinationCard(
    card: DestinationCardUi,
    claiming: Boolean,
    onSend: () -> Unit,
    onClaim: (expeditionId: Long) -> Unit,
    onCancel: (expeditionId: Long) -> Unit = {},
) {
    val style = ExpeditionDestinations.styleOf(card.destinationId)
    val name = stringResource(style.nameRes)
    val shape = MaterialTheme.shapes.large
    val finished = card is DestinationCardUi.Finished
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(expeditionCardTag(card.destinationId))
            .then(if (finished) Modifier.border(FINISHED_BORDER, MaterialTheme.colorScheme.primary, shape) else Modifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            CardSummary(card = card, style = style, name = name)
            when (card) {
                is DestinationCardUi.Idle -> DinoPrimaryButton(
                    text = stringResource(R.string.action_send_expedition),
                    onClick = onSend,
                    iconRes = R.drawable.ic_tab_expedition,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(expeditionSendTag(card.destinationId)),
                )
                is DestinationCardUi.InProgress -> DinoSecondaryButton(
                    text = stringResource(R.string.action_cancel_expedition),
                    onClick = { onCancel(card.expeditionId) },
                    enabled = !claiming,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(expeditionCancelTag(card.destinationId)),
                )
                is DestinationCardUi.Finished -> DinoPrimaryButton(
                    text = stringResource(R.string.action_claim_reward),
                    onClick = { onClaim(card.expeditionId) },
                    iconRes = R.drawable.ic_gift,
                    enabled = !claiming,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(expeditionClaimTag(card.destinationId)),
                )
            }
        }
    }
}

/** 카드 윗부분. TalkBack 은 한 문장으로 읽는다("화산 지대 탐험 중. 3시간 12분 남았어요. 함께 간 친구: …"). */
@Composable
private fun CardSummary(card: DestinationCardUi, style: DestinationStyle, name: String) {
    val separator = stringResource(R.string.expedition_list_separator)
    val description = when (card) {
        is DestinationCardUi.Idle -> stringResource(R.string.cd_expedition_idle, name, stringResource(style.descriptionRes))
        is DestinationCardUi.InProgress -> stringResource(
            R.string.cd_expedition_in_progress,
            name,
            remainingTimeText(card.remainingMillis),
            card.party.joinToString(separator) { it.name },
        )
        is DestinationCardUi.Finished -> stringResource(R.string.cd_expedition_finished, name)
    }
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Box(
                modifier = Modifier
                    .size(ICON_BOX)
                    .clip(CircleShape)
                    .background(style.containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(style.iconRes),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when (card) {
                        is DestinationCardUi.Idle -> stringResource(style.descriptionRes)
                        is DestinationCardUi.InProgress -> stringResource(
                            R.string.expedition_party_duration,
                            stringResource(R.string.time_hours, formatAmount(card.durationHours.toLong())),
                        )
                        is DestinationCardUi.Finished -> stringResource(R.string.expedition_finished)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (card is DestinationCardUi.Finished) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        when (card) {
            is DestinationCardUi.Idle -> Unit
            is DestinationCardUi.InProgress -> {
                PartyRow(card.party)
                RemainingRow(card = card, color = style.color)
            }
            is DestinationCardUi.Finished -> PartyRow(card.party)
        }
    }
}

/** 함께 간 친구 그림(최대 3마리). */
@Composable
private fun PartyRow(party: List<PartyDinoUi>) {
    Row(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
        party.forEach { dino ->
            DinoImage(
                speciesId = dino.speciesId, // 이름 없음 = 그림은 읽지 않는다(카드 설명이 이름을 읽어 준다)
                modifier = Modifier
                    .size(PARTY_IMAGE)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

/** 시계 + "3시간 12분 남았어요" + 진행 막대(탐험지 색). */
@Composable
private fun RemainingRow(card: DestinationCardUi.InProgress, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_clock),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(DinoDimens.Icon),
            )
            Text(
                text = stringResource(R.string.expedition_remaining, remainingTimeText(card.remainingMillis)),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GAUGE_HEIGHT)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo(card.progress, 0f..1f) },
        ) {
            if (card.progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(card.progress.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun ExpeditionDialogHost(
    dialog: ExpeditionDialog,
    affectionGains: List<AffectionGainUi>,
    onDismiss: () -> Unit,
    onConfirmCancel: () -> Unit = {},
) {
    when (dialog) {
        is ExpeditionDialog.ConfirmCancel -> DinoPopup(
            title = stringResource(R.string.expedition_cancel_title),
            message = stringResource(
                R.string.expedition_cancel_message,
                stringResource(ExpeditionDestinations.nameRes(dialog.destinationId)),
            ),
            iconRes = ExpeditionDestinations.styleOf(dialog.destinationId).iconRes,
            confirmText = stringResource(R.string.action_confirm_cancel_expedition),
            onConfirm = onConfirmCancel,
            dismissText = stringResource(R.string.action_keep_expedition),
            onDismissRequest = onDismiss,
        )
        is ExpeditionDialog.Cancelled -> DinoPopup(
            title = stringResource(R.string.expedition_cancelled_title),
            message = stringResource(R.string.expedition_cancelled_message),
            iconRes = ExpeditionDestinations.styleOf(dialog.destinationId).iconRes,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
        ExpeditionDialog.CancelFailed -> DinoPopup(
            title = stringResource(R.string.expedition_cancel_failed_title),
            message = stringResource(R.string.expedition_cancel_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
            sound = PopupSound.SOFT_ERROR,
        )
        is ExpeditionDialog.Claimed -> DinoPopup(
            title = stringResource(R.string.expedition_claimed_title),
            message = stringResource(
                R.string.expedition_claimed_message,
                stringResource(ExpeditionDestinations.nameRes(dialog.destinationId)),
            ),
            iconRes = ExpeditionDestinations.styleOf(dialog.destinationId).iconRes,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
            // 받는 순간 reward_claim + expedition_back 이 난다.
            sound = PopupSound.NONE,
        ) {
            RewardList(rewards = dialog.rewards)
            // 16-2 함께 놀기: 함께 간 공룡마다 "○○와 더 친해졌어요! ♥ +2".
            affectionGains.forEach { AffectionGainLine(it) }
            if (dialog.rewards.any { it is Reward.Egg }) {
                Text(
                    text = stringResource(R.string.expedition_claimed_egg_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        ExpeditionDialog.Failed -> DinoPopup(
            title = stringResource(R.string.expedition_claim_failed_title),
            message = stringResource(R.string.expedition_claim_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
    }
}

private val ICON_BOX = 48.dp
/** 결정(D-207): 도트 64픽셀이 2배(128px)로 들어가게 안쪽 여백 없이 56dp (420dpi 기준 147px). */
private val PARTY_IMAGE = 56.dp
private val GAUGE_HEIGHT = 12.dp
private val FINISHED_BORDER = 3.dp

// ─── 미리보기 (가짜 UiState) ───

private val PreviewParty = listOf(
    PartyDinoUi("velociraptor", "벨로키랍토르"),
    PartyDinoUi("triceratops", "트리케라톱스"),
)

private val PreviewCards = listOf(
    DestinationCardUi.InProgress(
        destinationId = "volcano",
        expeditionId = 1,
        party = PreviewParty,
        durationHours = 4,
        remainingMillis = 3 * 3_600_000L + 12 * 60_000L,
        progress = 0.2f,
    ),
    DestinationCardUi.Finished("ancient_forest", expeditionId = 2, party = PreviewParty.take(1), durationHours = 1),
    DestinationCardUi.Idle("coastal_cliff"),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ExpeditionPreview() {
    DinoTheme {
        ExpeditionContent(
            uiState = ExpeditionUiState(isLoading = false, cards = PreviewCards),
            onEvent = {},
            onOpenSetup = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ExpeditionClaimedPreview() {
    DinoTheme {
        ExpeditionContent(
            uiState = ExpeditionUiState(
                isLoading = false,
                cards = PreviewCards,
                dialog = ExpeditionDialog.Claimed(
                    destinationId = "ancient_forest",
                    rewards = listOf(Reward.Gold(2_400), Reward.Egg(EggGrade.COMMON)),
                ),
                affectionGains = listOf(AffectionGainUi("triceratops", "트리케라톱스", gained = 2, maxed = false)),
            ),
            onEvent = {},
            onOpenSetup = {},
        )
    }
}
