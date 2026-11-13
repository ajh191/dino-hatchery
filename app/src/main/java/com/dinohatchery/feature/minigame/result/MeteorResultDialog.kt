package com.dinohatchery.feature.minigame.result

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.CountUpText
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.formatSeconds
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MeteorReward
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.MeteorSettlement
import com.dinohatchery.domain.model.Reward

/** 테스트에서 받은 보상 줄을 찾을 때 쓰는 태그(contentDescription = "골드 200개", "부화 망치 1개"). */
const val METEOR_RESULT_BASE_TAG = "meteor_result_base"
const val METEOR_RESULT_BONUS_TAG = "meteor_result_bonus"

/**
 * 3.4 운석 부수기 결과 팝업: 결과(부숨/시간 끝) + 기록(부순 시간 / 남은 단단함) + 최고 기록 + 받은 선물 + [다시하기] [로비로].
 * 보상은 이 팝업이 뜨기 전에 이미 지갑·아이템에 저장돼 있다(보여 주기만 한다).
 * 결정: 러너 결과(D-091)와 같이 바깥을 눌러도 닫히지 않고, 뒤로 가기 = 로비로.
 *
 * @param settlement null 이면 저장에 실패했다 → 결과만 보여 주고 다시 해 보자고 안내한다.
 */
@Composable
fun MeteorResultDialog(
    run: MeteorRunResult,
    settlement: MeteorSettlement?,
    onRetry: () -> Unit,
    onLobby: () -> Unit,
) {
    Dialog(onDismissRequest = onLobby, properties = DialogProperties(dismissOnClickOutside = false)) {
        MeteorResultCard(run = run, settlement = settlement, onRetry = onRetry, onLobby = onLobby)
    }
}

@Composable
fun MeteorResultCard(
    run: MeteorRunResult,
    settlement: MeteorSettlement?,
    onRetry: () -> Unit,
    onLobby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNewBest = settlement?.isNewBest == true
    val title = when {
        isNewBest -> R.string.runner_result_new_best_title
        run.broken -> R.string.meteor_result_success_title
        else -> R.string.meteor_result_fail_title
    }
    DinoPopupContent(
        title = stringResource(title),
        iconRes = R.drawable.ic_game_meteor,
        confirmText = stringResource(R.string.action_retry),
        onConfirm = onRetry,
        dismissText = stringResource(R.string.action_to_lobby),
        onDismiss = onLobby,
        modifier = modifier,
    ) {
        ScoreBlock(run = run, bestClearMillis = settlement?.bestClearMillis, isNewBest = isNewBest)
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

/** 부쉈으면 "12.3초 만에 부쉈어요", 못 부쉈으면 "운석 단단함이 25 남았어요" + 최고 기록(+ NEW!). */
@Composable
private fun ScoreBlock(run: MeteorRunResult, bestClearMillis: Long?, isNewBest: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val clear = run.clearMillis
        Text(
            text = if (clear != null) {
                stringResource(R.string.meteor_result_clear_time, formatSeconds(clear))
            } else {
                stringResource(R.string.meteor_result_remaining, formatAmount(run.remainingDurability.toLong()))
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        if (bestClearMillis != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            ) {
                Text(
                    text = stringResource(R.string.meteor_result_best, formatSeconds(bestClearMillis)),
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

/**
 * 받은 선물: 기본 보상(성공 200골드 / 실패 30골드, 카운트업) + 확률 보너스(부화 망치) 또는 다음 목표 안내.
 * 결정: 보너스 확률(30%)을 결과 팝업에서 숫자로 알려 준다(명세 9절 확률 공개와 같은 원칙).
 */
@Composable
private fun RewardSummary(run: MeteorRunResult, reward: MeteorReward) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(text = stringResource(R.string.runner_result_reward_title), style = MaterialTheme.typography.titleSmall)
        RewardRow(
            label = stringResource(if (run.broken) R.string.meteor_reward_base else R.string.meteor_reward_try),
            reward = reward.base,
            countUp = true,
            modifier = Modifier.testTag(METEOR_RESULT_BASE_TAG),
        )
        val bonus = reward.bonus
        when {
            bonus != null -> {
                RewardRow(
                    label = stringResource(R.string.meteor_bonus_earned),
                    reward = bonus,
                    countUp = false,
                    modifier = Modifier.testTag(METEOR_RESULT_BONUS_TAG),
                )
            }
            run.broken -> HintText(
                stringResource(
                    R.string.meteor_bonus_hint,
                    formatAmount(GameConfig.Meteor.SUCCESS_BONUS.chancePercent.toLong()),
                ),
            )
            else -> HintText(
                stringResource(
                    R.string.meteor_fail_hint,
                    formatAmount(GameConfig.Meteor.TIME_LIMIT_MILLIS / MILLIS_PER_SECOND),
                    formatAmount((GameConfig.Meteor.SUCCESS_REWARD as? Reward.Gold)?.amount ?: 0L),
                ),
            )
        }
    }
}

/** 보상 한 줄: 설명 ─ 아이콘 + 양. TalkBack 은 "골드 200개" 처럼 최종 양만 읽는다(카운트업 숫자는 읽지 않음). */
@Composable
private fun RewardRow(label: String, reward: Reward, countUp: Boolean, modifier: Modifier = Modifier) {
    val description = rewardDescription(reward)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        RewardIcon(rewardIconRes(reward))
        val amount = rewardAmount(reward)
        if (countUp) {
            CountUpText(
                target = amount,
                style = MaterialTheme.typography.titleLarge,
                format = { rewardAmountText(reward, it) },
            )
        } else {
            Text(text = rewardAmountText(reward, formatAmount(amount)), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RewardIcon(@DrawableRes iconRes: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null, // 줄 설명이 같은 내용을 읽어 준다
        tint = Color.Unspecified,
        modifier = Modifier.size(DinoDimens.IconLarge),
    )
}

// 결정: 운석 보상은 GameConfig 에서 골드가 아닌 것(다이아·알·아이템)으로 바꿔도 그대로 보이도록 모든 보상 종류를 그린다.

private fun rewardAmount(reward: Reward): Long = when (reward) {
    is Reward.Gold -> reward.amount
    is Reward.Diamond -> reward.amount
    is Reward.Item -> reward.count.toLong()
    is Reward.Egg -> reward.count.toLong()
}

@DrawableRes
private fun rewardIconRes(reward: Reward): Int = when (reward) {
    is Reward.Gold -> Currency.GOLD.iconRes()
    is Reward.Diamond -> Currency.DIAMOND.iconRes()
    is Reward.Item -> reward.type.iconRes()
    is Reward.Egg -> R.drawable.ic_tab_hatchery
}

@Composable
private fun rewardAmountText(reward: Reward, amount: String): String = when (reward) {
    is Reward.Gold -> stringResource(R.string.reward_gold, amount)
    is Reward.Diamond -> stringResource(R.string.reward_diamond, amount)
    is Reward.Item -> stringResource(R.string.reward_item, stringResource(reward.type.labelRes()), amount)
    is Reward.Egg -> stringResource(R.string.reward_egg, stringResource(reward.grade.eggLabelRes()), amount)
}

@Composable
private fun rewardDescription(reward: Reward): String {
    val amount = formatAmount(rewardAmount(reward))
    return when (reward) {
        is Reward.Gold -> stringResource(R.string.currency_gold_amount, amount)
        is Reward.Diamond -> stringResource(R.string.currency_diamond_amount, amount)
        is Reward.Item -> stringResource(R.string.reward_item, stringResource(reward.type.labelRes()), amount)
        is Reward.Egg -> stringResource(R.string.reward_egg, stringResource(reward.grade.eggLabelRes()), amount)
    }
}

private const val MILLIS_PER_SECOND = 1_000L

// ─── 미리보기 (가짜 정산) ───

private fun previewRun(broken: Boolean, remaining: Int = 0, played: Long = 12_345) = MeteorRunResult(
    broken = broken,
    durability = GameConfig.Meteor.DURABILITY,
    remainingDurability = remaining,
    playedMillis = played,
)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MeteorResultSuccessBonusPreview() {
    val run = previewRun(broken = true)
    val settlement = MeteorSettlement(
        run = run,
        reward = MeteorReward(GameConfig.Meteor.SUCCESS_REWARD, Reward.Item(ItemType.HATCH_HAMMER, 1)),
        bestClearMillis = 12_345,
        isNewBest = true,
    )
    DinoTheme {
        MeteorResultCard(run, settlement, onRetry = {}, onLobby = {}, modifier = Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MeteorResultSuccessPreview() {
    val run = previewRun(broken = true, played = 13_870)
    val settlement = MeteorSettlement(
        run = run,
        reward = MeteorReward(GameConfig.Meteor.SUCCESS_REWARD, bonus = null),
        bestClearMillis = 12_345,
        isNewBest = false,
    )
    DinoTheme {
        MeteorResultCard(run, settlement, onRetry = {}, onLobby = {}, modifier = Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MeteorResultFailPreview() {
    val run = previewRun(broken = false, remaining = 25, played = GameConfig.Meteor.TIME_LIMIT_MILLIS)
    val settlement = MeteorSettlement(
        run = run,
        reward = MeteorReward(GameConfig.Meteor.FAILURE_REWARD, bonus = null),
        bestClearMillis = null,
        isNewBest = false,
    )
    DinoTheme {
        MeteorResultCard(run, settlement, onRetry = {}, onLobby = {}, modifier = Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MeteorResultSaveFailedPreview() {
    DinoTheme {
        MeteorResultCard(
            run = previewRun(broken = false, remaining = 25, played = GameConfig.Meteor.TIME_LIMIT_MILLIS),
            settlement = null,
            onRetry = {},
            onLobby = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
