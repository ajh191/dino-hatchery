package com.dinohatchery.feature.minigame.result

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.CountUpText
import com.dinohatchery.core.designsystem.component.AffectionGainLine
import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.logic.RunnerRewardCalculator
import com.dinohatchery.domain.model.RunMilestone
import com.dinohatchery.domain.model.RunnerReward
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.model.RunnerSettlement
import kotlin.math.roundToLong

/** 테스트에서 지급한 골드 합계를 찾을 때 쓰는 태그(contentDescription = "골드 N"). */
const val RUNNER_RESULT_TOTAL_TAG = "runner_result_total"

/**
 * 3.4 게임 결과 팝업: 점수(달린 거리), 최고 기록, 받은 선물 정산, [다시하기] [로비로].
 * 보상은 이 팝업이 뜨기 전에 이미 지갑·아이템에 저장돼 있다(이 팝업은 보여 주기만 한다).
 * 결정: 바깥을 눌러도 닫히지 않는다(실수로 결과를 못 보는 일 방지). 뒤로 가기 = 로비로.
 *
 * @param settlement null 이면 저장에 실패했다 → 점수만 보여 주고 다시 해 보자고 안내한다.
 */
@Composable
fun RunnerResultDialog(
    run: RunnerRunResult,
    settlement: RunnerSettlement?,
    onRetry: () -> Unit,
    onLobby: () -> Unit,
    affectionGains: List<AffectionGainUi> = emptyList(),
) {
    Dialog(onDismissRequest = onLobby, properties = DialogProperties(dismissOnClickOutside = false)) {
        RunnerResultCard(run = run, settlement = settlement, onRetry = onRetry, onLobby = onLobby, affectionGains = affectionGains)
    }
}

@Composable
fun RunnerResultCard(
    run: RunnerRunResult,
    settlement: RunnerSettlement?,
    onRetry: () -> Unit,
    onLobby: () -> Unit,
    modifier: Modifier = Modifier,
    affectionGains: List<AffectionGainUi> = emptyList(),
) {
    val isNewBest = settlement?.isNewBest == true
    DinoPopupContent(
        title = stringResource(if (isNewBest) R.string.runner_result_new_best_title else R.string.runner_result_title),
        confirmText = stringResource(R.string.action_retry),
        onConfirm = onRetry,
        dismissText = stringResource(R.string.action_to_lobby),
        onDismiss = onLobby,
        modifier = modifier,
    ) {
        ScoreBlock(meters = run.distanceMeters, bestScore = settlement?.bestScore, isNewBest = isNewBest)
        if (settlement != null && settlement.milestones.isNotEmpty()) {
            MilestoneBlock(settlement.milestones)
        }
        // 16-2 함께 놀기: "벨로키랍토르와 더 친해졌어요! ♥ +1".
        affectionGains.forEach { AffectionGainLine(it) }
        if (settlement != null) {
            RewardSummary(run = run, reward = settlement.reward)
        } else {
            Text(
                text = stringResource(R.string.runner_settle_failed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ScoreBlock(meters: Int, bestScore: Long?, isNewBest: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.runner_result_score, formatAmount(meters.toLong())),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        if (bestScore != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            ) {
                Text(
                    text = stringResource(R.string.runner_result_best, formatAmount(bestScore)),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isNewBest) {
                    Text(
                        text = stringResource(R.string.hatch_result_new_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = DinoDimens.SpaceS, vertical = DinoDimens.SpaceXS),
                    )
                }
            }
        }
    }
}

/** 테스트에서 기록 달성 칸을 찾을 때 쓰는 태그. */
const val RUNNER_MILESTONE_TAG = "runner_milestone"

/**
 * FN-ECON-003 "기록 달성!": 이번 판에 처음 넘은 단계와 받은 다이아(이미 지갑에 들어가 있다). 여러 단계를 넘으면 모두 보여 준다.
 * 들어올 때 살짝 커졌다 돌아오는 축하 연출.
 */
@Composable
private fun MilestoneBlock(milestones: List<RunMilestone>) {
    val pop = remember { Animatable(MILESTONE_POP_START) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(DinoDimens.SpaceL)
            .testTag(RUNNER_MILESTONE_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(
            text = stringResource(R.string.runner_milestone_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        milestones.forEach { milestone ->
            val diamonds = stringResource(R.string.currency_diamond_amount, formatAmount(milestone.diamonds))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            ) {
                Text(
                    text = stringResource(R.string.runner_milestone_line, formatAmount(milestone.distanceMeters.toLong())),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                RewardIcon(R.drawable.ic_diamond)
                Text(text = diamonds, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private const val MILESTONE_POP_START = 0.85f

/** 받은 선물: 거리 골드 + 코인 골드 = 합계(카운트업), 부화 망치 보너스 또는 다음 목표 안내. */
@Composable
private fun RewardSummary(run: RunnerRunResult, reward: RunnerReward) {
    val totalDescription = stringResource(R.string.currency_gold_amount, formatAmount(reward.totalGold))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(text = stringResource(R.string.runner_result_reward_title), style = MaterialTheme.typography.titleSmall)
        val meters = formatAmount(run.distanceMeters.toLong())
        RewardLine(
            // 거리 보상 배율(DISTANCE_BONUS 능력)이 있으면 "(1.5배)" 를 붙인다.
            label = if (run.distanceRewardScale > 1.0) {
                stringResource(R.string.runner_reward_distance_bonus, meters, formatScale(run.distanceRewardScale))
            } else {
                stringResource(R.string.runner_reward_distance, meters)
            },
            value = stringResource(R.string.runner_reward_gold, formatAmount(reward.distanceGold)),
        )
        RewardLine(
            label = stringResource(R.string.runner_reward_coins, formatAmount(run.coins.toLong())),
            value = stringResource(R.string.runner_reward_gold, formatAmount(reward.coinGold)),
        )
        if (reward.itemGold > 0) {
            RewardLine(
                label = stringResource(R.string.runner_reward_item_gold),
                value = stringResource(R.string.runner_reward_gold, formatAmount(reward.itemGold)),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(RUNNER_RESULT_TOTAL_TAG)
                // 숫자가 올라가는 동안 바뀌는 값을 읽지 않고 최종 합계만 읽는다.
                .clearAndSetSemantics { contentDescription = totalDescription },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            Text(text = stringResource(R.string.runner_reward_total), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            RewardIcon(R.drawable.ic_gold)
            CountUpText(
                target = reward.totalGold,
                style = MaterialTheme.typography.titleLarge,
                format = { stringResource(R.string.runner_reward_gold, it) },
            )
        }
        val bonus = reward.bonus
        val bonusDistance = formatAmount(GameConfig.Runner.HATCH_HAMMER_BONUS_DISTANCE_METERS.toLong())
        if (bonus != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                RewardIcon(R.drawable.ic_item_hatch_hammer)
                Column {
                    Text(
                        text = stringResource(R.string.runner_reward_hammer, formatAmount(bonus.count.toLong())),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.runner_hammer_earned, bonusDistance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.runner_hammer_hint, bonusDistance),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 배율 글자: 2.0 → "2", 1.5 → "1.5". */
private fun formatScale(scale: Double): String {
    val whole = scale.toLong()
    return if (scale == whole.toDouble()) whole.toString() else ((scale * SCALE_DECIMALS).roundToLong() / SCALE_DECIMALS).toString()
}

private const val SCALE_DECIMALS = 10.0

@Composable
private fun RewardLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun RewardIcon(@DrawableRes iconRes: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
        tint = Color.Unspecified,
        modifier = Modifier.size(DinoDimens.IconLarge),
    )
}

// ─── 미리보기 (가짜 정산) ───

private fun previewSettlement(meters: Int, coins: Int, best: Long, isNewBest: Boolean): RunnerSettlement {
    val run = RunnerRunResult(distanceMeters = meters, coins = coins)
    return RunnerSettlement(
        run,
        RunnerRewardCalculator.calculate(run),
        bestScore = best,
        isNewBest = isNewBest,
        milestones = GameConfig.RunMilestones.ALL.filter { it.distanceMeters <= meters },
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RunnerResultNewBestPreview() {
    val settlement = previewSettlement(meters = 1_023, coins = 14, best = 1_023, isNewBest = true)
    DinoTheme {
        RunnerResultCard(
            settlement.run,
            settlement,
            onRetry = {},
            onLobby = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
            affectionGains = listOf(AffectionGainUi("velociraptor", "벨로키랍토르", gained = 1, maxed = false, newLevel = 2)),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RunnerResultPreview() {
    val settlement = previewSettlement(meters = 87, coins = 3, best = 523, isNewBest = false)
    DinoTheme {
        RunnerResultCard(settlement.run, settlement, onRetry = {}, onLobby = {}, modifier = Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RunnerResultFailedPreview() {
    DinoTheme {
        RunnerResultCard(
            run = RunnerRunResult(distanceMeters = 87, coins = 3),
            settlement = null,
            onRetry = {},
            onLobby = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
