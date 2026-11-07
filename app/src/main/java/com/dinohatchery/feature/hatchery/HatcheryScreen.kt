package com.dinohatchery.feature.hatchery

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.ScreenPlaceholder
import kotlinx.serialization.Serializable

/** 1.0 메인 알 부화장 (하단 탭 1, 앱 시작 기본 탭). */
@Serializable
data object HatcheryRoute

fun NavGraphBuilder.hatcheryScreen() {
    composable<HatcheryRoute> { HatcheryScreen() }
}

@Composable
fun HatcheryScreen(modifier: Modifier = Modifier) {
    ScreenPlaceholder(title = stringResource(R.string.screen_hatchery), modifier = modifier)
}

@Preview(showBackground = true)
@Composable
private fun HatcheryScreenPreview() {
    DinoTheme { HatcheryScreen() }
}
