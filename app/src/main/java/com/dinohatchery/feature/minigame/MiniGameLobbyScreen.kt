package com.dinohatchery.feature.minigame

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

/** 3.0 미니게임 센터 로비 (하단 탭 3). 러닝·운석·결과 화면은 이후 이 패키지에 추가. */
@Serializable
data object MiniGameRoute

fun NavGraphBuilder.miniGameScreen() {
    composable<MiniGameRoute> { MiniGameLobbyScreen() }
}

@Composable
fun MiniGameLobbyScreen(modifier: Modifier = Modifier) {
    ScreenPlaceholder(title = stringResource(R.string.screen_minigame), modifier = modifier)
}

@Preview(showBackground = true)
@Composable
private fun MiniGameLobbyScreenPreview() {
    DinoTheme { MiniGameLobbyScreen() }
}
