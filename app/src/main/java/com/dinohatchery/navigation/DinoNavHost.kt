package com.dinohatchery.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.dinohatchery.feature.dex.dexDetailScreen
import com.dinohatchery.feature.dex.dexScreen
import com.dinohatchery.feature.dex.navigateToDexDetail
import com.dinohatchery.feature.dex.reward.collectionRewardScreen
import com.dinohatchery.feature.dex.reward.navigateToCollectionRewards
import com.dinohatchery.feature.expedition.setup.expeditionSetupScreen
import com.dinohatchery.feature.expedition.setup.navigateToExpeditionSetup
import com.dinohatchery.feature.hatchery.HatcheryRoute
import com.dinohatchery.feature.hatchery.hatcheryScreen
import com.dinohatchery.feature.minigame.character.characterSelectScreen
import com.dinohatchery.feature.minigame.character.navigateToCharacterSelect
import com.dinohatchery.feature.minigame.lobby.miniGameScreen
import com.dinohatchery.feature.minigame.meteor.meteorScreen
import com.dinohatchery.feature.minigame.meteor.navigateToMeteor
import com.dinohatchery.feature.minigame.runner.navigateToRunner
import com.dinohatchery.feature.minigame.runner.runnerScreen
import com.dinohatchery.feature.settings.settingsScreen
import com.dinohatchery.feature.shop.ShopFocus
import com.dinohatchery.feature.shop.ShopRoute
import com.dinohatchery.feature.shop.shopScreen

/** 앱 전체 내비게이션 그래프. 시작 탭 = 부화장 (명세 4절). */
@Composable
fun DinoNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    // 결정: 상점 탭은 탭마다 상태를 저장·복원하므로(restoreState) 경로 인자로는 "어디를 보여 줄지" 가 전달되지 않는다.
    // 그래서 요청을 여기 화면 상태로 들고 있다가 상점 화면이 처리하면 지운다.
    val shopFocusRequest = remember { mutableStateOf<ShopFocus?>(null) }
    NavHost(
        navController = navController,
        startDestination = HatcheryRoute,
        modifier = modifier,
    ) {
        hatcheryScreen(
            // 결정: [도감에서 보기] 는 도감 탭으로 옮긴 뒤 그 위에 상세를 연다
            // → 상세에서 뒤로 가면 방금 컬러로 바뀐 도감 목록과 늘어난 수집률이 보인다.
            onOpenDexDetail = { speciesId ->
                navController.navigateToTopLevel(TopLevelDestination.DEX)
                navController.navigateToDexDetail(speciesId)
            },
            onOpenShop = { navController.navigateToTopLevel(TopLevelDestination.SHOP) },
            // FN-MAIN-004: 아이템 0개 → "상점에서 구매할까요?" → 상점의 가속 아이템 목록으로.
            onOpenShopItems = {
                shopFocusRequest.value = ShopFocus.BOOST_ITEMS
                navController.navigateToTopLevel(TopLevelDestination.SHOP)
            },
            onOpenMiniGame = { navController.navigateToTopLevel(TopLevelDestination.MINIGAME) },
        )
        dexScreen(
            onOpenDetail = navController::navigateToDexDetail,
            onOpenRewards = navController::navigateToCollectionRewards,
        )
        dexDetailScreen(onBackClick = { navController.navigateUp() })
        // 2.3 도감 보상: 받는 순간 저장되므로 뒤로 가기는 도감으로 돌아가기만 한다.
        collectionRewardScreen(onBackClick = { navController.navigateUp() })
        miniGameScreen(
            onOpenRunner = navController::navigateToRunner,
            onOpenMeteor = navController::navigateToMeteor,
            onOpenCharacterSelect = navController::navigateToCharacterSelect,
        )
        // 결과 팝업의 [로비로]·시작 전 뒤로 가기·[그만하기] → 로비(미니게임 탭)로 돌아간다.
        runnerScreen(onExit = { navController.navigateUp() })
        meteorScreen(onExit = { navController.navigateUp() })
        // 캐릭터 선택은 고르는 순간 저장되므로 [다 골랐어요]·뒤로 가기는 로비로 돌아가기만 한다.
        characterSelectScreen(onBackClick = { navController.navigateUp() })
        shopScreen(
            onGoMiniGame = { navController.navigateToTopLevel(TopLevelDestination.MINIGAME) },
            // [부화대에 올리기] 뒤에는 부화장 탭으로 간다 → 방금 올린 알을 바로 두드릴 수 있다.
            onGoHatchery = { navController.navigateToTopLevel(TopLevelDestination.HATCHERY) },
            focusRequest = { shopFocusRequest.value },
            onFocusHandled = { shopFocusRequest.value = null },
            onOpenExpeditionSetup = { destinationId ->
                navController.navigateToExpeditionSetup(destinationId) { popUpTo<ShopRoute>() }
            },
        )
        // 4.2.1 탐험 준비: 출발하거나 뒤로 가면 상점 탭의 [탐험] 세그먼트로 돌아간다.
        expeditionSetupScreen(onBackClick = { navController.navigateUp() })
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
