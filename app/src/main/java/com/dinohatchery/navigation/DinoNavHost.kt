package com.dinohatchery.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.dinohatchery.feature.dex.dexScreen
import com.dinohatchery.feature.hatchery.HatcheryRoute
import com.dinohatchery.feature.hatchery.hatcheryScreen
import com.dinohatchery.feature.minigame.miniGameScreen
import com.dinohatchery.feature.settings.settingsScreen
import com.dinohatchery.feature.shop.shopScreen

/** 앱 전체 내비게이션 그래프. 시작 탭 = 부화장 (명세 4절). */
@Composable
fun DinoNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = HatcheryRoute,
        modifier = modifier,
    ) {
        hatcheryScreen(
            // 결정: 도감 상세 화면이 생기기 전까지 [도감에서 보기] 는 도감 탭으로 이동한다.
            onOpenDex = { navController.navigateToTopLevel(TopLevelDestination.DEX) },
            onOpenShop = { navController.navigateToTopLevel(TopLevelDestination.SHOP) },
        )
        dexScreen()
        miniGameScreen()
        shopScreen()
        // navigateUp 은 시작 화면에서 더 뒤로 가지 않아 뒤로 가기 연타에도 안전하다.
        settingsScreen(onBackClick = { navController.navigateUp() })
    }
}

/**
 * 하단 탭 이동: 탭마다 백스택 상태를 저장/복원하고, 같은 탭 중복 쌓임을 막는다.
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
