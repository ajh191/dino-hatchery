package com.dinohatchery.feature.dex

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

/** 2.0 공룡 도감 (하단 탭 2). */
@Serializable
data object DexRoute

fun NavGraphBuilder.dexScreen() {
    composable<DexRoute> { DexScreen() }
}

@Composable
fun DexScreen(modifier: Modifier = Modifier) {
    ScreenPlaceholder(title = stringResource(R.string.screen_dex), modifier = modifier)
}

@Preview(showBackground = true)
@Composable
private fun DexScreenPreview() {
    DinoTheme { DexScreen() }
}
