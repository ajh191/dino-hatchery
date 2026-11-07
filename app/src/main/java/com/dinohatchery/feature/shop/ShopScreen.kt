package com.dinohatchery.feature.shop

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

/**
 * 4.0 상점 / 탐험 (하단 탭 4).
 * 결정: [상점][탐험] 세그먼트는 이 화면 내부 상태로 전환한다(탐험 UI 는 feature/expedition 에 둔다).
 */
@Serializable
data object ShopRoute

fun NavGraphBuilder.shopScreen() {
    composable<ShopRoute> { ShopScreen() }
}

@Composable
fun ShopScreen(modifier: Modifier = Modifier) {
    ScreenPlaceholder(title = stringResource(R.string.screen_shop), modifier = modifier)
}

@Preview(showBackground = true)
@Composable
private fun ShopScreenPreview() {
    DinoTheme { ShopScreen() }
}
