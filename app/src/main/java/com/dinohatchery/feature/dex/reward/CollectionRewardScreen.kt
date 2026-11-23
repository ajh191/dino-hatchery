package com.dinohatchery.feature.dex.reward

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.CollectionNames
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.RewardList
import com.dinohatchery.core.designsystem.component.RewardPill
import com.dinohatchery.core.designsystem.component.rewardDescription
import com.dinohatchery.core.designsystem.description
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.domain.model.CollectionStatus
import com.dinohatchery.domain.model.Reward
import kotlinx.serialization.Serializable

/** 2.3 도감 보상. 탭 밖 전체 화면(하단 탭 없음, 뒤로 가기 상단 바, D-008). */
@Serializable
data object CollectionRewardRoute

/** 버튼을 연타해도 화면이 두 겹 쌓이지 않는다. */
fun NavController.navigateToCollectionRewards() {
    navigate(CollectionRewardRoute) { launchSingleTop = true }
}

fun NavGraphBuilder.collectionRewardScreen(onBackClick: () -> Unit) {
    composable<CollectionRewardRoute> { CollectionRewardScreen(onBackClick = onBackClick) }
}

/** 테스트에서 카드·버튼을 찾을 때 쓰는 태그. */
fun collectionCardTag(rewardId: String): String = "collection_card_$rewardId"
fun collectionClaimTag(rewardId: String): String = "collection_claim_$rewardId"
const val COLLECTION_LIST_TAG = "collection_list"

@Composable
fun CollectionRewardScreen(
    onBackClick: () -> Unit,
    viewModel: CollectionRewardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectionRewardContent(uiState = uiState, onEvent = viewModel::onEvent, onBackClick = onBackClick)
}

/**
 * 안내 → 컬렉션 보상 7개(GameConfig 순서) → 받은 선물 팝업.
 * 결정(D-155): 카드 순서는 GameConfig 순서 그대로다(받을 수 있는 것을 위로 올리지 않음 → 받는 순간 카드가 움직이지 않는다).
 */
@Composable
fun CollectionRewardContent(
    uiState: CollectionRewardUiState,
    onEvent: (CollectionRewardUiEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DinoBackTopBar(title = stringResource(R.string.screen_collection_rewards), onBackClick = onBackClick) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag(COLLECTION_LIST_TAG),
            contentPadding = PaddingValues(start = DinoDimens.SpaceL, end = DinoDimens.SpaceL, bottom = DinoDimens.SpaceXL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            item(key = "#guide") {
                Text(
                    text = stringResource(R.string.collection_rewards_guide),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // 불러오기 전에는 비워 둔다(D-069 와 같은 이유: "0 / 0마리" 깜빡임 방지).
            if (!uiState.isLoading) {
                items(uiState.cards, key = { it.rewardId }) { card ->
                    CollectionRewardCard(
                        card = card,
                        claiming = uiState.claimingId == card.rewardId,
                        onClaim = { onEvent(CollectionRewardUiEvent.ClaimClicked(card.rewardId)) },
                    )
                }
            }
        }
    }

    uiState.dialog?.let { dialog ->
        CollectionRewardDialogHost(dialog = dialog, onDismiss = { onEvent(CollectionRewardUiEvent.DismissDialog) })
    }
}

/**
 * 카드: [선물 아이콘] 이름·조건 / 진행 막대 + "3 / 4마리" / 선물 + [보상 받기] 또는 "받았어요".
 * 다 모은 카드는 주황 테두리로, 받은 카드는 흐린 바탕으로 구분한다.
 */
@Composable
private fun CollectionRewardCard(card: CollectionRewardCardUi, claiming: Boolean, onClaim: () -> Unit) {
    val name = stringResource(CollectionNames.nameRes(card.rewardId))
    val condition = card.condition.description()
    val rewardText = rewardDescription(card.reward)
    val current = formatAmount(card.current.toLong())
    val target = formatAmount(card.target.toLong())
    val description = if (card.state == CollectionRewardState.CLAIMED) {
        stringResource(R.string.cd_collection_card_claimed, name, rewardText)
    } else {
        stringResource(R.string.cd_collection_card, name, condition, current, target, rewardText)
    }
    val shape = MaterialTheme.shapes.large
    val claimable = card.state == CollectionRewardState.CLAIMABLE
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(collectionCardTag(card.rewardId))
            .then(if (claimable) Modifier.border(CLAIMABLE_BORDER, MaterialTheme.colorScheme.primary, shape) else Modifier),
        shape = shape,
        color = if (card.state == CollectionRewardState.CLAIMED) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            // TalkBack 은 카드 설명 한 문장을 읽고, 버튼은 따로 읽는다.
            Column(
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
                ) {
                    CardIcon(state = card.state)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                        Text(text = name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = condition,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
                ) {
                    ProgressGauge(
                        fraction = card.progressFraction,
                        complete = card.state != CollectionRewardState.IN_PROGRESS,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.collection_progress, current, target),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
            ) {
                RewardPill(reward = card.reward)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    ClaimButton(state = card.state, claiming = claiming, onClaim = onClaim, rewardId = card.rewardId)
                }
            }
        }
    }
}

@Composable
private fun ClaimButton(state: CollectionRewardState, claiming: Boolean, onClaim: () -> Unit, rewardId: String) {
    val modifier = Modifier.testTag(collectionClaimTag(rewardId))
    when (state) {
        CollectionRewardState.CLAIMED -> DinoSecondaryButton(
            text = stringResource(R.string.collection_claimed),
            onClick = {},
            iconRes = R.drawable.ic_check,
            enabled = false,
            modifier = modifier,
        )
        // 조건을 채우기 전에는 [보상 받기] 를 누를 수 없다(명세 FN-DOCK-004: 조건 달성 시 활성화).
        CollectionRewardState.IN_PROGRESS, CollectionRewardState.CLAIMABLE -> DinoPrimaryButton(
            text = stringResource(R.string.action_claim_reward),
            onClick = onClaim,
            iconRes = R.drawable.ic_gift,
            enabled = state == CollectionRewardState.CLAIMABLE && !claiming,
            modifier = modifier,
        )
    }
}

@Composable
private fun CardIcon(state: CollectionRewardState) {
    val (background, tint) = when (state) {
        CollectionRewardState.CLAIMABLE -> MaterialTheme.colorScheme.primary to Color.White
        CollectionRewardState.CLAIMED -> MaterialTheme.colorScheme.secondary to Color.White
        CollectionRewardState.IN_PROGRESS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
    }
    Box(
        modifier = Modifier
            .size(ICON_BOX)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (state == CollectionRewardState.CLAIMED) R.drawable.ic_check else R.drawable.ic_gift),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(DinoDimens.Icon),
        )
    }
}

@Composable
private fun ProgressGauge(fraction: Float, complete: Boolean, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(GAUGE_ANIM_MILLIS),
        label = "collectionRewardGauge",
    )
    val fill = if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier
            .height(GAUGE_HEIGHT)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(CircleShape)
                    .background(fill),
            )
        }
    }
}

@Composable
private fun CollectionRewardDialogHost(dialog: CollectionRewardDialog, onDismiss: () -> Unit) {
    when (dialog) {
        is CollectionRewardDialog.Claimed -> DinoPopup(
            title = stringResource(R.string.collection_claimed_title),
            message = stringResource(CollectionNames.nameRes(dialog.rewardId)),
            iconRes = R.drawable.ic_gift_color,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
            // 받는 순간 reward_claim + jingle_collection 이 난다.
            sound = PopupSound.NONE,
        ) {
            RewardList(rewards = listOf(dialog.reward))
            if (dialog.reward is Reward.Egg) {
                Text(
                    text = stringResource(R.string.collection_claimed_egg_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        CollectionRewardDialog.NotReady -> DinoPopup(
            title = stringResource(R.string.collection_not_ready_title),
            message = stringResource(R.string.collection_not_ready_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
        CollectionRewardDialog.Failed -> DinoPopup(
            title = stringResource(R.string.collection_claim_failed_title),
            message = stringResource(R.string.collection_claim_failed_message),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        )
    }
}

private val ICON_BOX = 48.dp
private val GAUGE_HEIGHT = 12.dp
private val CLAIMABLE_BORDER = 3.dp
private const val GAUGE_ANIM_MILLIS = 600

// ─── 미리보기 (가짜 UiState) ───

private fun previewCards(): List<CollectionRewardCardUi> {
    val defs = GameConfig.Collections.ALL
    val progress = listOf(4 to 4, 3 to 9, 17 to 17, 5 to 5, 2 to 5, 0 to 2, 1 to 5)
    val claimed = setOf("cretaceous_explorer")
    return defs.mapIndexed { i, def ->
        val (current, target) = progress[i]
        CollectionStatus(def, current, target, claimed = def.id in claimed).toCardUi()
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CollectionRewardPreview() {
    DinoTheme {
        CollectionRewardContent(
            uiState = CollectionRewardUiState(isLoading = false, cards = previewCards()),
            onEvent = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CollectionRewardClaimedDialogPreview() {
    DinoTheme {
        CollectionRewardContent(
            uiState = CollectionRewardUiState(
                isLoading = false,
                cards = previewCards(),
                dialog = CollectionRewardDialog.Claimed("triassic_explorer", Reward.Diamond(30)),
            ),
            onEvent = {},
            onBackClick = {},
        )
    }
}
