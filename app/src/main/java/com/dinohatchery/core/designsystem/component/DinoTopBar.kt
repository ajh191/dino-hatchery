package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme

/**
 * 메인 탭 공통 상단 바: 좌측 재화바, 우측 설정(톱니) 아이콘 (명세 4절).
 * [gold]/[diamond] 가 null 이면 아직 불러오는 중이라 재화바를 비워 둔다(0 → 값 카운트업 방지).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinoMainTopBar(
    gold: Long?,
    diamond: Long?,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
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
                onClick = onSettingsClick,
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
                onClick = onBackClick,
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
        DinoMainTopBar(gold = 1_000, diamond = 50, onSettingsClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun DinoBackTopBarPreview() {
    DinoTheme {
        DinoBackTopBar(title = stringResource(R.string.screen_settings), onBackClick = {})
    }
}
