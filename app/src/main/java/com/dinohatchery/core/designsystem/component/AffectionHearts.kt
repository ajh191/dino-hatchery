package com.dinohatchery.core.designsystem.component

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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.hasFinalConsonant
import com.dinohatchery.domain.model.AffectionChange

/** 하트 5칸 게이지(16-5). 채운 하트 = 지금 단계. TalkBack 은 "하트 5개 중 3개" 로 한 번에 읽는다. */
@Composable
fun AffectionHearts(
    level: Int,
    modifier: Modifier = Modifier,
    heartSize: Dp = HeartSize,
) {
    val max = GameConfig.Affection.MAX_LEVEL
    val description = stringResource(R.string.cd_affection_hearts, formatAmount(level.toLong()), formatAmount(max.toLong()))
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        repeat(max) { index ->
            Icon(
                painter = painterResource(if (index < level) R.drawable.ic_heart else R.drawable.ic_heart_empty),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(heartSize),
            )
        }
    }
}

/**
 * 도감 카드의 작은 하트 표시(16-5): 하트 + 단계 숫자. 하트 5 는 분홍 바탕으로 눈에 띄게(16-3).
 * 그림·숫자는 카드 설명이 대신 읽어 준다(장식).
 */
@Composable
fun AffectionHeartBadge(level: Int, modifier: Modifier = Modifier) {
    val maxed = level >= GameConfig.Affection.MAX_LEVEL
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (maxed) MaxedBadgeColor else MaterialTheme.colorScheme.surface)
            .padding(horizontal = DinoDimens.SpaceXS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_heart),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(BadgeHeartSize),
        )
        Text(
            text = formatAmount(level.toLong()),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (maxed) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * 러닝·운석·탐험 결과 한 줄(16-2): "벨로키랍토르와 더 친해졌어요! ♥ +1".
 * @param newLevel 이번에 하트 단계가 올랐으면 새 단계(한 줄 더: "하트 3개가 됐어요!").
 * @param maxed 하트 5 라 점수가 더 오르지 않았다 → "가장 친한 친구예요!"
 */
data class AffectionGainUi(
    val speciesId: String,
    val name: String,
    val gained: Int,
    val maxed: Boolean,
    val newLevel: Int? = null,
)

fun AffectionChange.toGainUi(name: String): AffectionGainUi = AffectionGainUi(
    speciesId = speciesId,
    name = name,
    gained = gained,
    maxed = gained == 0 && after.isMaxed,
    newLevel = levelUps.lastOrNull()?.level,
)

@Composable
fun AffectionGainLine(gain: AffectionGainUi, modifier: Modifier = Modifier) {
    val consonant = hasFinalConsonant(gain.name)
    val text = when {
        gain.maxed -> stringResource(
            if (consonant) R.string.affection_gain_max_consonant else R.string.affection_gain_max_vowel,
            gain.name,
        )
        else -> stringResource(
            if (consonant) R.string.affection_gain_consonant else R.string.affection_gain_vowel,
            gain.name,
            formatAmount(gain.gained.toLong()),
        )
    }
    val levelText = gain.newLevel?.let { stringResource(R.string.affection_gain_level, formatAmount(it.toLong())) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(AffectionLineColor)
            .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceS)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
            Icon(
                painter = painterResource(R.drawable.ic_heart),
                contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
                tint = Color.Unspecified,
                modifier = Modifier.size(DinoDimens.IconSmall),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = AffectionTextColor,
                textAlign = TextAlign.Center,
            )
        }
        if (levelText != null) {
            Text(text = levelText, style = MaterialTheme.typography.labelLarge, color = AffectionTextColor)
        }
    }
}

private val HeartSize = 28.dp
private val BadgeHeartSize = 14.dp

/** 호감도 분홍(ic_heart 와 같은 계열). 밝은 바탕 위 글자 대비 4.5:1 이상. */
private val MaxedBadgeColor = Color(0xFFE0557A)
private val AffectionLineColor = Color(0xFFFDE7EE)
private val AffectionTextColor = Color(0xFF9C2A4C)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AffectionHeartsPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            AffectionHearts(level = 3)
            Row(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                AffectionHeartBadge(level = 2)
                AffectionHeartBadge(level = 5)
            }
            AffectionGainLine(AffectionGainUi("velociraptor", "벨로키랍토르", gained = 1, maxed = false))
            AffectionGainLine(AffectionGainUi("triceratops", "트리케라톱스", gained = 2, maxed = false, newLevel = 3))
            AffectionGainLine(AffectionGainUi("stegosaurus", "스테고사우루스", gained = 0, maxed = true))
        }
    }
}
