package com.dinohatchery.core.designsystem.component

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.eggLabelRes
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Reward

/*
 * 보상(골드·다이아·알·아이템) 표시 공통 부품. 운석 결과·도감 보상·탐험 보상이 함께 쓴다.
 * 결정(D-158): 운석 결과 팝업에만 있던 보상 줄을 여기로 옮겨 모든 보상 종류를 같은 아이콘·문구로 그린다
 * → GameConfig 에서 보상 종류를 바꿔도 어느 화면에서나 그대로 보인다.
 */

/** 보상 한 줄: 설명 ─ 아이콘 + 양. TalkBack 은 "골드 200개" 처럼 최종 양만 읽는다(카운트업 숫자는 읽지 않음). */
@Composable
fun RewardRow(label: String, reward: Reward, countUp: Boolean, modifier: Modifier = Modifier) {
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
        RewardIcon(reward)
        RewardAmount(reward = reward, countUp = countUp)
    }
}

/** 받은 선물 목록(설명 없이 아이콘 + 양만, 가운데 정렬). 골드처럼 큰 숫자는 카운트업한다. */
@Composable
fun RewardList(rewards: List<Reward>, modifier: Modifier = Modifier, countUp: Boolean = true) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        rewards.forEach { reward ->
            val description = rewardDescription(reward)
            Row(
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            ) {
                RewardIcon(reward)
                RewardAmount(reward = reward, countUp = countUp && reward.isCurrency)
            }
        }
    }
}

/** 작은 알약 모양 보상 표시(카드 안의 "다이아 30"). */
@Composable
fun RewardPill(reward: Reward, modifier: Modifier = Modifier) {
    val description = rewardDescription(reward)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceXS)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        RewardIcon(reward, size = DinoDimens.Icon)
        Text(
            text = rewardAmountText(reward, formatAmount(rewardAmount(reward))),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun RewardAmount(reward: Reward, countUp: Boolean) {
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

/**
 * 보상 아이콘. 재화·아이템 그림은 색이 들어 있어 그대로 그리고,
 * 알은 한 가지 색 아이콘(`ic_tab_hatchery`)이라 등급 색(일반 초록·희귀 보라·전설 금색)으로 칠한다.
 */
@Composable
fun RewardIcon(reward: Reward, modifier: Modifier = Modifier, size: Dp = DinoDimens.IconLarge) {
    Icon(
        painter = painterResource(rewardIconRes(reward)),
        contentDescription = null, // 줄 설명이 같은 내용을 읽어 준다
        tint = if (reward is Reward.Egg) DinoColors.grade(reward.grade) else Color.Unspecified,
        modifier = modifier.size(size),
    )
}

private val Reward.isCurrency: Boolean get() = this is Reward.Gold || this is Reward.Diamond

fun rewardAmount(reward: Reward): Long = when (reward) {
    is Reward.Gold -> reward.amount
    is Reward.Diamond -> reward.amount
    is Reward.Item -> reward.count.toLong()
    is Reward.Egg -> reward.count.toLong()
}

@DrawableRes
fun rewardIconRes(reward: Reward): Int = when (reward) {
    is Reward.Gold -> Currency.GOLD.iconRes()
    is Reward.Diamond -> Currency.DIAMOND.iconRes()
    is Reward.Item -> reward.type.iconRes()
    is Reward.Egg -> R.drawable.ic_tab_hatchery
}

/** 화면에 보이는 양: "골드 200", "다이아 30", "부화 망치 1개", "희귀 알 1개". */
@Composable
fun rewardAmountText(reward: Reward, amount: String): String = when (reward) {
    is Reward.Gold -> stringResource(R.string.reward_gold, amount)
    is Reward.Diamond -> stringResource(R.string.reward_diamond, amount)
    is Reward.Item -> stringResource(R.string.reward_item, stringResource(reward.type.labelRes()), amount)
    is Reward.Egg -> stringResource(R.string.reward_egg, stringResource(reward.grade.eggLabelRes()), amount)
}

/** TalkBack 이 읽는 양: "골드 200개", "희귀 알 1개". */
@Composable
fun rewardDescription(reward: Reward): String {
    val amount = formatAmount(rewardAmount(reward))
    return when (reward) {
        is Reward.Gold -> stringResource(R.string.currency_gold_amount, amount)
        is Reward.Diamond -> stringResource(R.string.currency_diamond_amount, amount)
        is Reward.Item -> stringResource(R.string.reward_item, stringResource(reward.type.labelRes()), amount)
        is Reward.Egg -> stringResource(R.string.reward_egg, stringResource(reward.grade.eggLabelRes()), amount)
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RewardRowPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            RewardRow(label = "부순 선물", reward = Reward.Gold(200), countUp = false)
            RewardList(
                rewards = listOf(Reward.Gold(1_200), Reward.Egg(EggGrade.COMMON), Reward.Item(ItemType.HATCH_HAMMER)),
                countUp = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                RewardPill(Reward.Diamond(30))
                RewardPill(Reward.Egg(EggGrade.RARE))
            }
        }
    }
}
