package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound

/** 테스트에서 상단 바 미션 아이콘·빨간 점을 찾을 때 쓰는 태그. */
const val MISSION_BUTTON_TAG = "mission_button"
const val MISSION_DOT_TAG = "mission_dot"

/**
 * 메인 탭 공통 상단 바: 좌측 재화바, 우측 미션(체크리스트) 아이콘 + 설정(톱니) 아이콘 (명세 4절, 13절 FN-ECON-002).
 * [gold]/[diamond] 가 null 이면 아직 불러오는 중이라 재화바를 비워 둔다(0 → 값 카운트업 방지).
 * [hasMissionReward] 면 미션 아이콘에 작은 빨간 점(받을 보상이 있어요). 재촉하는 숫자·깜빡임은 넣지 않는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinoMainTopBar(
    gold: Long?,
    diamond: Long?,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasMissionReward: Boolean = false,
    onMissionClick: () -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = {
            if (gold != null && diamond != null) {
                CurrencyBar(gold = gold, diamond = diamond)
            }
        },
        actions = {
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
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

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

@Preview(showBackground = true)
@Composable
private fun DinoMainTopBarPreview() {
    DinoTheme {
        DinoMainTopBar(gold = 1_000, diamond = 50, onSettingsClick = {}, hasMissionReward = true)
    }
}

@Preview(showBackground = true)
@Composable
private fun DinoBackTopBarPreview() {
    DinoTheme {
        DinoBackTopBar(title = stringResource(R.string.screen_settings), onBackClick = {})
    }
}
