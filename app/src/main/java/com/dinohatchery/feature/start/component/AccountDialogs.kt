package com.dinohatchery.feature.start.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.displayClockText
import com.dinohatchery.core.designsystem.displayDateText
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.data.sync.SaveSummary
import java.time.ZoneId

/** 기록 고르기 카드에 보여 줄 요약 (FN-SYS-004: 모은 공룡 수, 골드, 마지막 플레이 시각). */
data class SaveSummaryUi(
    val dinosaurCount: Int,
    val gold: Long,
    val lastPlayed: DisplayTime,
)

/** 시각은 기기 시간대로 나눈다(Clock 에서 받은 [now]·[zone]). */
fun SaveSummary.toUi(now: Long, zone: ZoneId): SaveSummaryUi = SaveSummaryUi(
    dinosaurCount = dinosaurCount,
    gold = gold,
    lastPlayed = DisplayTime.of(lastPlayedAt, now, zone),
)

/** 테스트에서 기록 카드를 찾을 때 쓰는 태그. */
object AccountDialogTags {
    const val DEVICE_SAVE = "save_card_device"
    const val CLOUD_SAVE = "save_card_cloud"
}

/**
 * "지금은 로그인할 수 없어요. 게스트로 먼저 놀아 볼까요?" (FN-SYS-003: 네트워크 없음·취소·실패 모두 같은 안내).
 * @param onClose null 이면 [닫기] 를 그리지 않는다(설정: 이미 게스트라 [게스트로 놀기] 가 곧 닫기).
 */
@Composable
fun SignInFailedDialog(
    onPlayAsGuest: () -> Unit,
    onClose: (() -> Unit)?,
) {
    DinoPopup(
        title = stringResource(R.string.sign_in_failed_title),
        message = stringResource(R.string.sign_in_failed_message),
        confirmText = stringResource(R.string.action_play_as_guest),
        onConfirm = onPlayAsGuest,
        onDismissRequest = onClose ?: onPlayAsGuest,
        dismissText = onClose?.let { stringResource(R.string.action_close) },
    )
}

/**
 * "어떤 기록으로 이어서 할까요?" (FN-SYS-004: 둘 다 진행 기록이 있을 때 두 기록 요약을 나란히).
 * 결정(D-175): 카드 전체가 버튼이다(좁은 화면에서 두 카드 안에 버튼을 따로 넣으면 글자가 잘린다). 고르지 않은 기록은 지워진다고
 * 미리 알려 주고, [다음에 할게요] 는 로그인을 그만두고 원래대로 돌아간다(밖을 눌러도 같다).
 */
@Composable
fun ChooseSaveDialog(
    device: SaveSummaryUi,
    cloud: SaveSummaryUi,
    onChoose: (SaveChoice) -> Unit,
    onCancel: () -> Unit,
) {
    Dialog(onDismissRequest = onCancel) {
        ChooseSaveContent(device = device, cloud = cloud, onChoose = onChoose, onCancel = onCancel)
    }
}

@Composable
fun ChooseSaveContent(
    device: SaveSummaryUi,
    cloud: SaveSummaryUi,
    onChoose: (SaveChoice) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(DinoDimens.SpaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            Text(
                text = stringResource(R.string.choose_save_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = DinoDimens.SpaceS),
            )
            Text(
                text = stringResource(R.string.choose_save_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            ) {
                SaveCard(
                    iconRes = R.drawable.ic_device,
                    title = stringResource(R.string.save_card_device),
                    summary = device,
                    onClick = { onChoose(SaveChoice.DEVICE) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(AccountDialogTags.DEVICE_SAVE),
                )
                SaveCard(
                    iconRes = R.drawable.ic_cloud,
                    title = stringResource(R.string.save_card_cloud),
                    summary = cloud,
                    onClick = { onChoose(SaveChoice.CLOUD) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(AccountDialogTags.CLOUD_SAVE),
                )
            }
            DinoSecondaryButton(
                text = stringResource(R.string.action_later),
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 기록 한 벌 요약 카드. TalkBack 은 "이 기기 기록, 모은 공룡 3마리, 골드 1,250, 마지막으로 논 때 …, 이걸로 할래요" 로 읽는다. */
@Composable
private fun SaveCard(
    @DrawableRes iconRes: Int,
    title: String,
    summary: SaveSummaryUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(CardBorder, MaterialTheme.colorScheme.primary),
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null, // 옆의 제목이 같은 뜻
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DinoDimens.Icon),
                )
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            InfoRow(
                iconRes = R.drawable.ic_tab_dex,
                iconDescription = stringResource(R.string.cd_collected_dinosaurs),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                text = stringResource(R.string.save_card_dinosaurs, formatAmount(summary.dinosaurCount.toLong())),
            )
            InfoRow(
                iconRes = R.drawable.ic_gold,
                iconDescription = stringResource(R.string.cd_gold),
                tint = Color.Unspecified,
                text = formatAmount(summary.gold),
            )
            Column {
                Text(
                    text = stringResource(R.string.save_card_last_played),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = displayDateText(summary.lastPlayed), style = MaterialTheme.typography.bodyMedium)
                Text(text = displayClockText(summary.lastPlayed), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.weight(1f))
            // 카드 전체가 버튼이라 이것은 "누르면 이 기록으로" 를 알려 주는 표시다.
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.action_choose_this_save),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = DinoDimens.SpaceS),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    @DrawableRes iconRes: Int,
    iconDescription: String,
    tint: Color,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = iconDescription,
            tint = tint,
            modifier = Modifier.size(DinoDimens.IconSmall),
        )
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

private val CardBorder = 2.dp

private val PreviewTime = DisplayTime(year = 2026, month = 11, day = 14, isPm = true, hour = 3, minute = 20, showYear = false)

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ChooseSaveContentPreview() {
    DinoTheme {
        ChooseSaveContent(
            device = SaveSummaryUi(dinosaurCount = 3, gold = 1_250, lastPlayed = PreviewTime),
            cloud = SaveSummaryUi(
                dinosaurCount = 12,
                gold = 48_300,
                lastPlayed = PreviewTime.copy(month = 10, day = 2, isPm = false, hour = 9, minute = 5),
            ),
            onChoose = {},
            onCancel = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
