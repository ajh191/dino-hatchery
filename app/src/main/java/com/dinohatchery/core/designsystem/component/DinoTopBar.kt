package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.ProfileDino

/** 테스트에서 상단 바 미션 아이콘·빨간 점을 찾을 때 쓰는 태그. */
const val MISSION_BUTTON_TAG = "mission_button"
const val MISSION_DOT_TAG = "mission_dot"

/** 테스트에서 상단 바 재화바를 찾을 때 쓰는 태그. */
const val CURRENCY_BAR_TAG = "currency_bar"

/**
 * 메인 탭 공통 상단 바: 계정 프로필 → 재화바 → (오른쪽) 미션(체크리스트) 아이콘 · 설정(톱니) 아이콘
 * (명세 4절, FN-SYS-005, 13절 FN-ECON-002).
 *
 * 결정(D-303): Material TopAppBar 대신 Row 로 폭을 직접 나눈다(TopAppBar 는 왼쪽 칸에 폭을 먼저 줘서 긴 이름이 재화바를 밀어낸다).
 * 폭은 아이콘 → 재화바 → 프로필 이름 순서로 주고, 이름이 남은 폭에 맞춰 "…" 로 줄어든다. 프로필 최소 폭([ProfileChipMinWidth])은
 * 늘 남겨 두고, 그래도 모자라면(아주 좁은 화면·아주 큰 글자) 재화 글자가 작아진다 → 서로 겹치거나 숫자가 잘리지 않는다.
 *
 * [profile]·[profileDino] 가 null 이면 아직 불러오는 중이라 자리만 비워 둔다("Guest" 나 기본 공룡이 잠깐 보였다 바뀌지 않게).
 * [gold]/[diamond] 가 null 이면 아직 불러오는 중이라 재화바를 비워 둔다(0 → 값 카운트업 방지).
 * [hasMissionReward] 면 미션 아이콘에 작은 빨간 점(받을 보상이 있어요). 재촉하는 숫자·깜빡임은 넣지 않는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinoMainTopBar(
    profile: AccountProfile?,
    profileDino: ProfileDino?,
    gold: Long?,
    diamond: Long?,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasMissionReward: Boolean = false,
    onMissionClick: () -> Unit = {},
) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .heightIn(min = TopBarMinHeight)
                .padding(start = DinoDimens.SpaceS, end = DinoDimens.SpaceXS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val currencyMaxWidth =
                    (maxWidth - ProfileChipMinWidth - ProfileCurrencyGap).coerceAtLeast(0.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ProfileCurrencyGap),
                ) {
                    if (profile != null && profileDino != null) {
                        ProfileChip(
                            profile = profile,
                            dino = profileDino,
                            onClick = onProfileClick,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    } else {
                        Spacer(modifier = Modifier.size(DinoDimens.MinTouchTarget))
                    }
                    if (gold != null && diamond != null) {
                        CurrencyBar(
                            gold = gold,
                            diamond = diamond,
                            modifier = Modifier
                                .widthIn(max = currencyMaxWidth)
                                .testTag(CURRENCY_BAR_TAG),
                        )
                    }
                }
            }
            IconButton(
                onClick = withUiSound(SoundKey.UI_TAP, onMissionClick),
                modifier = Modifier
                    .size(DinoDimens.MinTouchTarget)
                    .testTag(MISSION_BUTTON_TAG),
            ) {
                Box {
                    Icon(
                        painter = painterResource(R.drawable.ic_mission),
                        contentDescription = stringResource(
                            if (hasMissionReward) R.string.cd_missions_ready else R.string.cd_missions,
                        ),
                        modifier = Modifier.size(DinoDimens.IconLarge),
                    )
                    if (hasMissionReward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = DotOffset, y = -DotOffset)
                                .size(DotSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                                .testTag(MISSION_DOT_TAG),
                        )
                    }
                }
            }
            IconButton(
                onClick = withUiSound(SoundKey.UI_TAP, onSettingsClick),
                modifier = Modifier.size(DinoDimens.MinTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.cd_settings),
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
        }
    }
}

private val TopBarMinHeight = 64.dp
private val ProfileCurrencyGap = 4.dp
private val DotSize = 12.dp
private val DotOffset = 2.dp

/** 탭 밖 화면(설정 등)의 상단 바: 뒤로 가기 + 가운데 제목. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinoBackTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CenterAlignedTopAppBar(
        modifier = modifier,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(
                onClick = withUiSound(SoundKey.UI_BACK, onBackClick),
                modifier = Modifier.size(DinoDimens.MinTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Preview(name = "게스트", showBackground = true, widthDp = 360)
@Composable
private fun DinoMainTopBarPreview() {
    DinoTheme {
        DinoMainTopBar(
            profile = AccountProfile.Guest,
            profileDino = ProfileDino.DEFAULT,
            gold = 1_000,
            diamond = 50,
            onProfileClick = {},
            onSettingsClick = {},
            hasMissionReward = true,
        )
    }
}

/** FN-SYS-005: 작은 화면(360dp) + 큰 재화(골드 9,999,999)에서 이름 종류마다 겹치지 않는지. */
@Preview(name = "360dp 큰 재화", showBackground = true, widthDp = 360)
@Preview(name = "360dp 큰 재화, 글자 1.3배", showBackground = true, widthDp = 360, fontScale = 1.3f)
@Preview(name = "360dp 큰 재화, 글자 2배", showBackground = true, widthDp = 360, fontScale = 2f)
@Preview(name = "320dp 큰 재화", showBackground = true, widthDp = 320)
@Preview(name = "411dp 큰 재화", showBackground = true, widthDp = 411)
@Composable
private fun DinoMainTopBarLargeAmountPreview() {
    DinoTheme {
        Column {
            listOf(
                AccountProfile.Guest,
                AccountProfile.Google(displayName = null),
                AccountProfile.Google(stringResource(R.string.preview_display_name)),
                AccountProfile.Google(stringResource(R.string.preview_display_name_long)),
            ).forEach { profile ->
                DinoMainTopBar(
                    profile = profile,
                    profileDino = ProfileDino.DEFAULT,
                    gold = 9_999_999,
                    diamond = 99_999,
                    onProfileClick = {},
                    onSettingsClick = {},
                    hasMissionReward = true,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DinoBackTopBarPreview() {
    DinoTheme {
        DinoBackTopBar(title = stringResource(R.string.screen_settings), onBackClick = {})
    }
}
