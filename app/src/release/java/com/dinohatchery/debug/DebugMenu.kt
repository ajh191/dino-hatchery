package com.dinohatchery.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

/**
 * 릴리스 빌드용 빈 디버그 메뉴 (결정 D-223). 디버그 빌드는 src/debug 의 같은 이름 파일을 쓴다.
 * 입구 버튼도 화면도 없다 → 릴리스 앱에는 디버그 메뉴 코드·문구가 들어가지 않는다.
 */
object DebugMenu {
    const val ENABLED: Boolean = false
}

@Suppress("UnusedReceiverParameter")
fun NavController.navigateToDebugMenu() = Unit

@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
fun NavGraphBuilder.debugMenuScreen(
    onBackClick: () -> Unit,
    onPlayRunner: (speciesId: String) -> Unit,
    onPlayMeteor: (speciesId: String) -> Unit,
) = Unit

@Suppress("UNUSED_PARAMETER")
@Composable
fun DebugMenuEntry(onClick: () -> Unit, modifier: Modifier = Modifier) = Unit
