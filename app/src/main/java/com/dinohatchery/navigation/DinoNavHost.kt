package com.dinohatchery.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.dinohatchery.BuildConfig
import com.dinohatchery.debug.debugMenuScreen
import com.dinohatchery.debug.navigateToDebugMenu
import com.dinohatchery.debug.navigateToSoundTest
import com.dinohatchery.debug.soundTestScreen
import com.dinohatchery.feature.dex.dexDetailScreen
import com.dinohatchery.feature.dex.dexScreen
import com.dinohatchery.feature.dex.navigateToDexDetail
import com.dinohatchery.feature.dex.reward.collectionRewardScreen
import com.dinohatchery.feature.dex.reward.navigateToCollectionRewards
import com.dinohatchery.feature.expedition.ExpeditionRoute
import com.dinohatchery.feature.expedition.expeditionScreen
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
import com.dinohatchery.feature.mission.missionScreen
import com.dinohatchery.feature.mission.navigateToMissions
import com.dinohatchery.feature.profile.profileScreen
import com.dinohatchery.feature.quiz.navigateToQuiz
import com.dinohatchery.feature.quiz.quizScreen
import com.dinohatchery.feature.settings.navigateToAccountSettings
import com.dinohatchery.feature.settings.settingsScreen
import com.dinohatchery.feature.shop.ShopFocus
import com.dinohatchery.feature.shop.shopScreen
import com.dinohatchery.feature.start.StartRoute
import com.dinohatchery.feature.start.startScreen

/**
 * 앱 전체 내비게이션 그래프. 첫 실행·로그아웃 뒤에는 시작 화면(0.0), 그 밖에는 부화장 탭(명세 4절)에서 시작한다.
 * 메인에 들어가면 시작 화면은 백스택에서 지운다 → 부화장이 늘 메인 백스택의 맨 아래다.
 */
@Composable
fun DinoNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: AppStart = AppStart.MAIN,
) {
    // 결정: 상점 탭은 탭마다 상태를 저장·복원하므로(restoreState) 경로 인자로는 "어디를 보여 줄지" 가 전달되지 않는다.
    // 그래서 요청을 여기 화면 상태로 들고 있다가 상점 화면이 처리하면 지운다.
    val shopFocusRequest = remember { mutableStateOf<ShopFocus?>(null) }
    NavHost(
        navController = navController,
        startDestination = when (startDestination) {
            AppStart.START -> StartRoute
            AppStart.MAIN -> HatcheryRoute
        },
        modifier = modifier,
    ) {
        // 0.0 시작 화면: 게스트로 시작하거나 로그인(+ 병합)이 끝나면 메인(부화장)으로.
        startScreen(onEnterMain = navController::navigateToMainFromStart)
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
            onOpenQuiz = navController::navigateToQuiz,
        )
        // 2.1.4 오늘의 퀴즈(FN-ECON-001): 답하는 순간 저장되므로 뒤로 가기는 돌아가기만 한다.
        quizScreen(onBackClick = { navController.navigateUp() })
        // 6.0 일일 미션(FN-ECON-002): 상단 바 미션 아이콘. [오늘의 퀴즈 풀러 가기] → 퀴즈(뒤로 가면 미션으로).
        missionScreen(
            onBackClick = { navController.navigateUp() },
            onOpenQuiz = navController::navigateToQuiz,
        )
        dexDetailScreen(
            onBackClick = { navController.navigateUp() },
            // 16-5: 간식 고르기 팝업의 [상점에서 사기] → 상점 간식 목록을 바로 보여 준다.
            onGoShopSnacks = {
                shopFocusRequest.value = ShopFocus.SNACKS
                navController.navigateToTopLevel(TopLevelDestination.SHOP)
            },
        )
        // 2.3 도감 보상: 받는 순간 저장되므로 뒤로 가기는 도감으로 돌아가기만 한다.
        collectionRewardScreen(onBackClick = { navController.navigateUp() })
        miniGameScreen(
            onOpenRunner = { navController.navigateToRunner() },
            onOpenMeteor = { navController.navigateToMeteor() },
            onOpenCharacterSelect = navController::navigateToCharacterSelect,
        )
        // 결과 팝업의 [로비로]·시작 전 뒤로 가기·[그만하기] → 로비(미니게임 탭)로 돌아간다.
        runnerScreen(onExit = { navController.navigateUp() })
        meteorScreen(onExit = { navController.navigateUp() })
        // 캐릭터 선택은 고르는 순간 저장되므로 [다 골랐어요]·뒤로 가기는 로비로 돌아가기만 한다.
        characterSelectScreen(onBackClick = { navController.navigateUp() })
        shopScreen(
            onGoMiniGame = { navController.navigateToTopLevel(TopLevelDestination.MINIGAME) },
            // FN-SHOP-004: 다이아가 모자라면 무료로 다이아를 받는 미션으로(결제 유도 없음).
            onGoMissions = navController::navigateToMissions,
            // [부화대에 올리기] 뒤에는 부화장 탭으로 간다 → 방금 올린 알을 바로 두드릴 수 있다.
            onGoHatchery = { navController.navigateToTopLevel(TopLevelDestination.HATCHERY) },
            focusRequest = { shopFocusRequest.value },
            onFocusHandled = { shopFocusRequest.value = null },
        )
        // 4.2 탐험 탭(결정 D-266). [탐험 보내기] → 탐험 준비(탐험 탭 백스택 위에 쌓는다).
        expeditionScreen(
            onOpenSetup = { destinationId ->
                navController.navigateToExpeditionSetup(destinationId) { popUpTo<ExpeditionRoute>() }
            },
        )
        // 4.2.1 탐험 준비: 출발하거나 뒤로 가면 탐험 탭으로 돌아간다.
        expeditionSetupScreen(onBackClick = { navController.navigateUp() })
        // FN-SYS-006 프로필(상단 바 프로필, D-317): 고르는 순간 저장되므로 뒤로 가기는 돌아가기만 한다.
        // [계정 관리] → 설정 5.2(프로필 위에 쌓인다 → 설정에서 뒤로 가면 프로필). 게스트 빌드에는 계정 관리가 없다(D-320).
        profileScreen(
            onBackClick = { navController.navigateUp() },
            onManageAccount = if (BuildConfig.CLOUD_SAVE) navController::navigateToAccountSettings else null,
        )
        // navigateUp 은 시작 화면에서 더 뒤로 가지 않아 뒤로 가기 연타에도 안전하다.
        settingsScreen(
            onBackClick = { navController.navigateUp() },
            onOpenDebugMenu = navController::navigateToDebugMenu,
            onOpenSoundTest = navController::navigateToSoundTest,
        )
        // 디버그 빌드에만 있는 사운드 테스트(명세 14-7).
        soundTestScreen(onBackClick = { navController.navigateUp() })
        // 디버그 빌드에만 있는 디버그 메뉴(결정 D-223): 공룡을 골라 그 공룡으로 러닝 게임을 연다.
        debugMenuScreen(
            onBackClick = { navController.navigateUp() },
            onPlayRunner = { speciesId -> navController.navigateToRunner(debugSpeciesId = speciesId) },
            onPlayMeteor = { speciesId -> navController.navigateToMeteor(debugSpeciesId = speciesId) },
        )
    }
}

/**
 * 하단 탭 이동: 탭마다 백스택 상태를 저장/복원하고, 같은 탭 중복 쌓임을 막는다.
 * 결정(D-177): 그래프의 시작 화면이 시작 화면(0.0)일 수 있어서 graph.findStartDestination() 대신 메인 백스택의 맨 아래인 부화장까지 꺼낸다.
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo<HatcheryRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** 시작 화면 → 메인(부화장). 시작 화면은 지운다 → 부화장에서 뒤로 가기 = 앱 나가기. */
fun NavHostController.navigateToMainFromStart() {
    navigate(HatcheryRoute) {
        popUpTo<StartRoute> { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * 로그아웃 → 시작 화면. 메인 백스택을 모두 지우고(화면 ViewModel 정리), 탭마다 저장해 둔 상태도 지운다
 * → 다시 들어가면 지운 기록의 화면(예: 도감 상세)이 되살아나지 않는다.
 */
fun NavHostController.navigateToStart() {
    navigate(StartRoute) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
    TopLevelDestination.entries.forEach { clearBackStack(it.route) }
}
