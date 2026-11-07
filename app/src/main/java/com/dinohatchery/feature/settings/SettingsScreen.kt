package com.dinohatchery.feature.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.ScreenPlaceholder
import kotlinx.serialization.Serializable

/** 5.0 시스템 / 설정 (상단 우측 톱니 아이콘으로 진입, 하단 탭 없음). */
@Serializable
data object SettingsRoute

/** 톱니 아이콘 연타로 설정 화면이 여러 번 쌓이지 않게 singleTop 으로 연다. */
fun NavController.navigateToSettings() =
    navigate(SettingsRoute) { launchSingleTop = true }

fun NavGraphBuilder.settingsScreen(onBackClick: () -> Unit) {
    composable<SettingsRoute> { SettingsScreen(onBackClick = onBackClick) }
}

/** 탭 밖 화면이라 자체 상단 바(뒤로 가기)를 가진다. */
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            DinoBackTopBar(
                title = stringResource(R.string.screen_settings),
                onBackClick = onBackClick,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ScreenPlaceholder(
            title = stringResource(R.string.screen_settings),
            modifier = Modifier.padding(padding),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    DinoTheme { SettingsScreen(onBackClick = {}) }
}
