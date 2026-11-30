package com.dinohatchery.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoMainTopBar
import com.dinohatchery.core.designsystem.dino.DinoSpriteCache
import com.dinohatchery.core.sound.LocalUiSound
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.SoundScene
import com.dinohatchery.feature.affection.AffectionCelebrationHost
import com.dinohatchery.core.sound.UiSoundPlayer
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.ProfileDino
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.feature.minigame.meteor.MeteorRoute
import com.dinohatchery.feature.minigame.runner.RunnerRoute
import com.dinohatchery.feature.mission.navigateToMissions
import com.dinohatchery.feature.nickname.NicknamePromptHost
import com.dinohatchery.feature.profile.ProfileSheet
import com.dinohatchery.feature.quiz.QuizRoute
import com.dinohatchery.feature.settings.navigateToAccountSettings
import com.dinohatchery.feature.settings.navigateToSettings
import com.dinohatchery.feature.start.StartRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 앱 루트. ViewModel 을 연결하고 상태 없는 [DinoAppContent] 에 넘긴다.
 * 계정 상태를 읽기 전(아주 짧은 순간)에는 배경만 그린다 → 메인이 잠깐 보였다가 시작 화면으로 바뀌는 깜빡임이 없다.
 */
@Composable
fun DinoApp(viewModel: DinoAppViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()
    val start = startDestination
    if (start == null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
        return
    }
    // 프로필 팝업의 얼굴 그림을 첫 화면을 띄운 뒤 백그라운드에서 만들어 둔다(D-316).
    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(appContext) {
        withContext(Dispatchers.Default) { DinoSpriteCache.preloadFaces(appContext) }
    }
    // 공통 UI 소리(버튼·탭·팝업·스위치): 디자인 시스템 컴포넌트가 이 플레이어로 낸다(결정 D-260).
    val uiSound = remember(viewModel) { UiSoundPlayer(viewModel::playUiSound) }
    CompositionLocalProvider(LocalUiSound provides uiSound) {
        DinoAppContent(
            uiState = uiState,
            startDestination = start,
            onSceneChanged = viewModel::onSceneChanged,
            // 16-3 하트 단계 상승 축하 팝업: 앱 어디서 올라도 여기서 띄운다. 미니게임 중에는 나올 때까지 기다린다(D-295).
            overlay = { scene -> AffectionCelebrationHost(held = scene.isPlayingGame) },
            profileSheet = { onDismiss, onManageAccount ->
                ProfileSheet(onDismiss = onDismiss, onManageAccount = onManageAccount)
            },
            nicknamePrompt = { NicknamePromptHost() },
        )
    }
}

/**
 * 공통 Scaffold: 상단 계정 프로필 + 재화바 + 미션·설정 아이콘, 하단 탭 4개 (명세 4절).
 * 결정: 상단/하단 바는 하단 탭 화면에서만 보이고, 설정처럼 탭 밖 화면은 자체 상단 바를 가진다.
 */
@Composable
fun DinoAppContent(
    uiState: DinoAppUiState,
    startDestination: AppStart = AppStart.MAIN,
    navController: NavHostController = rememberNavController(),
    /** 화면이 바뀔 때 그 화면의 소리 장면(배경 음악 + 미리 불러 둘 효과음)을 알려 준다. */
    onSceneChanged: (SoundScene) -> Unit = {},
    /** 모든 화면 위에 그릴 것(축하 팝업 등). 지금 소리 장면을 받는다(미니게임 중인지). */
    overlay: @Composable (SoundScene) -> Unit = {},
    /** 상단 바 프로필을 누르면 여는 "프로필" 팝업(FN-SYS-006): (닫기, [계정 관리] → 설정 5.2). */
    profileSheet: @Composable (onDismiss: () -> Unit, onManageAccount: () -> Unit) -> Unit = { _, _ -> },
    /** Google 로그인 뒤 한 번 묻는 "닉네임을 정해 볼까요?" (D-314). 메인(하단 탭) 화면에서만 그린다. */
    nicknamePrompt: @Composable () -> Unit = {},
) {
    var isProfileOpen by rememberSaveable { mutableStateOf(false) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTab = currentDestination?.topLevelDestination()
    val uiSound = LocalUiSound.current
    // 첫 프레임(백스택 준비 전)에도 바가 깜빡이지 않도록 null 이면 첫 화면이 탭 화면인지로 정한다.
    val showAppBars = if (currentDestination == null) startDestination == AppStart.MAIN else currentTab != null
    // 첫 프레임(백스택 준비 전)에는 첫 화면으로 정한다 → 시작 화면이면 메인 곡이 잠깐 나왔다 끊기지 않는다.
    val scene = currentDestination?.soundScene()
        ?: if (startDestination == AppStart.START) SoundScene.START else SoundScene.MAIN
    val currentOnSceneChanged by rememberUpdatedState(onSceneChanged)
    LaunchedEffect(scene) { currentOnSceneChanged(scene) }
    // FN-SYS-003 로그아웃: 계정이 지워지면(시작 화면 미완료) 어느 화면에 있든 시작 화면으로 간다.
    // 결정(D-177): 설정 화면이 보낸 일회성 이벤트가 아니라 계정 상태를 보고 옮긴다 → 로그아웃 도중 설정을 떠나도 빠짐없이 옮긴다.
    LaunchedEffect(uiState.startScreenDone) {
        val onStart = navController.currentDestination?.hasRoute(StartRoute::class)
        if (uiState.startScreenDone == false && onStart == false) navController.navigateToStart()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showAppBars) {
                DinoMainTopBar(
                    profile = uiState.profile,
                    profileDino = uiState.profileDino,
                    gold = uiState.wallet?.gold,
                    diamond = uiState.wallet?.diamond,
                    onProfileClick = { isProfileOpen = true },
                    onSettingsClick = navController::navigateToSettings,
                    hasMissionReward = uiState.hasMissionReward,
                    onMissionClick = navController::navigateToMissions,
                )
            }
        },
        bottomBar = {
            if (showAppBars) {
                DinoBottomBar(
                    currentTab = currentTab ?: TopLevelDestination.HATCHERY,
                    onTabSelected = { tab ->
                        if (tab != currentTab) uiSound.play(SoundKey.UI_TAB)
                        navController.navigateToTopLevel(tab)
                    },
                )
            }
        },
    ) { padding ->
        DinoNavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        )
    }
    // 상단 바가 있는 탭 화면에서만 연다.
    if (isProfileOpen && showAppBars) {
        profileSheet(
            { isProfileOpen = false },
            {
                isProfileOpen = false
                navController.navigateToAccountSettings()
            },
        )
    }
    if (currentTab != null) nicknamePrompt()
    overlay(scene)
}

/** 테스트에서 하단 탭을 찾을 때 쓰는 태그. 상점의 [상점] 세그먼트처럼 같은 글자의 선택 버튼과 구분한다. */
const val BOTTOM_BAR_TAG = "bottom_bar"

@Composable
private fun DinoBottomBar(
    currentTab: TopLevelDestination,
    onTabSelected: (TopLevelDestination) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag(BOTTOM_BAR_TAG),
    ) {
        TopLevelDestination.entries.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = tab == currentTab,
                onClick = { onTabSelected(tab) },
                // 아이콘 + 짧은 텍스트 병기. 라벨이 읽히므로 아이콘은 장식용.
                icon = {
                    Icon(
                        painter = painterResource(tab.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(DinoDimens.Icon),
                    )
                },
                label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

/**
 * 명세 14-2: 러닝·운석·퀴즈는 전용 곡, 나머지 화면은 메인 곡(같은 곡끼리는 끊지 않고 이어서).
 * 결정(D-283): 시작 화면(로그인)은 배경 음악 없음.
 */
private fun NavDestination.soundScene(): SoundScene = when {
    hasRoute(StartRoute::class) -> SoundScene.START
    hasRoute(RunnerRoute::class) -> SoundScene.RUNNER
    hasRoute(MeteorRoute::class) -> SoundScene.METEOR
    hasRoute(QuizRoute::class) -> SoundScene.QUIZ
    else -> SoundScene.MAIN
}

private fun NavDestination.topLevelDestination(): TopLevelDestination? =
    TopLevelDestination.entries.firstOrNull { tab ->
        hierarchy.any { it.hasRoute(tab.routeClass) }
    }

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun DinoAppContentPreview() {
    DinoTheme {
        DinoAppContent(
            uiState = DinoAppUiState(
                profile = AccountProfile.Guest,
                profileDino = ProfileDino.DEFAULT,
                wallet = Wallet(gold = 1_000, diamond = 50),
            ),
        )
    }
}
