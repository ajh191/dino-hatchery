package com.dinohatchery.feature.dex.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.AffectionHearts
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.core.designsystem.objectLabelRes
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.feature.dex.AffectionUi
import com.dinohatchery.feature.dex.DexDetailDialog
import com.dinohatchery.feature.dex.FactUi

/** 테스트에서 찾는 태그. */
const val DEX_PET_BUTTON_TAG = "dex_pet_button"
const val DEX_FEED_BUTTON_TAG = "dex_feed_button"
const val DEX_PETS_TODAY_TAG = "dex_pets_today"

/**
 * 16-5 호감도 칸: 하트 5칸 게이지 + 다음 하트까지 막대 + [쓰다듬기] [간식 주기] + "오늘 쓰다듬기 n / 3".
 * 결정(D-293): 오늘 쓰다듬기를 다 써도 [쓰다듬기] 는 누를 수 있다 → 누르면 "내일 또 쓰다듬어 줘요!" 를 부드럽게 알려 준다
 * (흐린 버튼은 아이가 왜 안 되는지 모른다). 하트 5 친구는 횟수 없이 쓰다듬고, 간식은 주지 않는다(점수가 더 안 오름).
 */
@Composable
fun DexAffectionCard(
    affection: AffectionUi,
    petsUsedToday: Int,
    petsPerDay: Int,
    petsDone: Boolean,
    enabled: Boolean,
    onPet: () -> Unit,
    onFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DexInfoCard(modifier = modifier, title = stringResource(R.string.affection_title), titleIconRes = R.drawable.ic_heart) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            AffectionHearts(level = affection.level)
            if (!affection.isMaxed) {
                LinearProgressIndicator(
                    progress = { affection.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ProgressHeight)
                        .clip(CircleShape),
                    color = HeartPink,
                    trackColor = HeartTrack,
                    drawStopIndicator = {},
                )
            }
            Text(
                text = affection.pointsToNext?.let { stringResource(R.string.affection_to_next, formatAmount(it.toLong())) }
                    ?: stringResource(R.string.affection_maxed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
            DinoPrimaryButton(
                text = stringResource(R.string.action_pet),
                onClick = onPet,
                iconRes = R.drawable.ic_heart,
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .testTag(DEX_PET_BUTTON_TAG),
            )
            DinoSecondaryButton(
                text = stringResource(R.string.action_feed_snack),
                onClick = onFeed,
                iconRes = R.drawable.ic_snack_fruit,
                enabled = enabled && !affection.isMaxed,
                modifier = Modifier
                    .weight(1f)
                    .testTag(DEX_FEED_BUTTON_TAG),
            )
        }
        PetCounter(petsUsedToday, petsPerDay, petsDone, affection.isMaxed)
    }
}

@Composable
private fun PetCounter(used: Int, perDay: Int, done: Boolean, maxed: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DEX_PETS_TODAY_TAG)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                R.string.affection_pets_today,
                formatAmount(used.coerceAtMost(perDay).toLong()),
                formatAmount(perDay.toLong()),
            ),
            style = MaterialTheme.typography.titleSmall,
        )
        val hint = when {
            maxed -> stringResource(R.string.affection_pet_free)
            done -> stringResource(R.string.affection_pets_done)
            else -> stringResource(R.string.affection_rub_hint)
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** 16-4 재미있는 이야기 3개: 열린 이야기는 문장, 안 열린 이야기는 자물쇠 + "하트 3개가 되면 알려 줄게요!". */
@Composable
fun DexFactsCard(facts: List<FactUi>, modifier: Modifier = Modifier) {
    DexInfoCard(modifier = modifier, title = stringResource(R.string.dex_facts_title), titleIconRes = R.drawable.ic_info_fact) {
        facts.forEach { fact ->
            when (fact) {
                is FactUi.Open -> DexFactItem(fact = fact.text)
                is FactUi.Locked -> LockedFactItem(fact.unlockLevel)
            }
        }
    }
}

@Composable
private fun LockedFactItem(unlockLevel: Int) {
    val level = formatAmount(unlockLevel.toLong())
    val description = stringResource(R.string.cd_fact_locked, level)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceS)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Text(
            text = stringResource(R.string.fact_locked, level),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 상세 화면 팝업들(간식 고르기·쓰다듬기 다 씀·안 먹음·간식 없음·저장 실패). */
@Composable
fun DexDetailDialogHost(
    dialog: DexDetailDialog?,
    snacks: Map<Snack, Int>,
    onPick: (Snack) -> Unit,
    onBuySnacks: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        null -> Unit
        DexDetailDialog.SnackPicker -> DinoPopup(
            title = stringResource(R.string.snack_picker_title),
            message = stringResource(R.string.snack_picker_message),
            confirmText = stringResource(R.string.action_cancel),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
        ) {
            Snack.entries.forEach { snack ->
                SnackRow(snack = snack, count = snacks[snack] ?: 0, onGive = { onPick(snack) }, onBuy = onBuySnacks)
            }
        }
        DexDetailDialog.PetLimit -> DinoPopup(
            title = stringResource(R.string.affection_pet_limit_title),
            message = stringResource(
                R.string.affection_pet_limit_message,
                formatAmount(GameConfig.Affection.PETS_PER_DAY.toLong()),
            ),
            iconRes = R.drawable.ic_heart,
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
            sound = PopupSound.SOFT_ERROR,
        )
        is DexDetailDialog.SnackRefused -> DinoPopup(
            title = stringResource(R.string.snack_refused_title),
            message = stringResource(R.string.snack_refused_message, stringResource(dialog.favorite.objectLabelRes())),
            iconRes = dialog.favorite.iconRes(),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
            // 먹지 않는 소리(snack_no)는 SoundEffectsListener 가 낸다.
            sound = PopupSound.NONE,
        )
        is DexDetailDialog.NoSnack -> DinoPopup(
            title = stringResource(R.string.snack_none_title),
            message = stringResource(R.string.snack_none_message, stringResource(dialog.snack.objectLabelRes())),
            iconRes = dialog.snack.iconRes(),
            confirmText = stringResource(R.string.action_buy_in_shop),
            onConfirm = onBuySnacks,
            dismissText = stringResource(R.string.action_cancel),
            onDismissRequest = onDismiss,
            sound = PopupSound.SOFT_ERROR,
        )
        DexDetailDialog.Failed -> DinoPopup(
            title = stringResource(R.string.affection_failed),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = onDismiss,
            onDismissRequest = onDismiss,
            sound = PopupSound.SOFT_ERROR,
        )
    }
}

/** 간식 고르기 한 줄: 그림 + 이름 + "2개 있어요" + [주기]. 0개면 [상점에서 사기] (16-5). */
@Composable
private fun SnackRow(snack: Snack, count: Int, onGive: () -> Unit, onBuy: () -> Unit) {
    val name = stringResource(snack.labelRes())
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .padding(DinoDimens.SpaceS)
                .heightIn(min = DinoDimens.MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            Icon(
                painter = painterResource(snack.iconRes()),
                contentDescription = null, // 이름이 옆에 있다
                tint = Color.Unspecified,
                modifier = Modifier.size(SnackIconSize),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.snack_count, formatAmount(count.toLong())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // TalkBack 은 버튼만 읽어도 어떤 간식인지 알 수 있게 "나뭇잎 주기, 2개 있어요" / "열매 없어요. 상점에서 사기".
            if (count > 0) {
                val description = stringResource(R.string.cd_snack_give, name, formatAmount(count.toLong()))
                DinoPrimaryButton(
                    text = stringResource(R.string.action_give_snack),
                    onClick = onGive,
                    modifier = Modifier.semantics { contentDescription = description },
                )
            } else {
                val description = stringResource(R.string.cd_snack_buy, name)
                DinoSecondaryButton(
                    text = stringResource(R.string.action_buy_in_shop),
                    onClick = onBuy,
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
        }
    }
}

private val ProgressHeight = 12.dp
private val SnackIconSize = 36.dp
private val HeartPink = Color(0xFFFF6F91)
private val HeartTrack = Color(0xFFFBE3EA)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexAffectionCardPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            DexAffectionCard(
                affection = AffectionUi(level = 2, progress = 0.4f, pointsToNext = 9),
                petsUsedToday = 1,
                petsPerDay = 3,
                petsDone = false,
                enabled = true,
                onPet = {},
                onFeed = {},
            )
            DexFactsCard(
                facts = listOf(FactUi.Open("등에 커다란 골판이 두 줄로 솟아 있었어요."), FactUi.Locked(3), FactUi.Locked(5)),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexAffectionCardMaxedPreview() {
    DinoTheme {
        DexAffectionCard(
            affection = AffectionUi(level = 5, progress = 1f, pointsToNext = null),
            petsUsedToday = 3,
            petsPerDay = 3,
            petsDone = false,
            enabled = true,
            onPet = {},
            onFeed = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
