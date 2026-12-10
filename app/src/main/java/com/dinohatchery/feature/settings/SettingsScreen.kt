package com.dinohatchery.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dinohatchery.BuildConfig
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.sound.LocalUiSound
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.debug.SoundTestEntry
import com.dinohatchery.domain.model.GameSettings
import com.dinohatchery.feature.settings.account.AccountEffect
import com.dinohatchery.debug.DebugMenu
import com.dinohatchery.debug.DebugMenuEntry
import com.dinohatchery.feature.settings.account.AccountSection
import com.dinohatchery.feature.settings.account.AccountUi
import com.dinohatchery.feature.settings.account.AccountUiEvent
import com.dinohatchery.feature.settings.account.AccountUiState
import com.dinohatchery.feature.settings.account.AccountViewModel
import com.dinohatchery.feature.start.component.rememberGoogleSignInLauncher
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * 5.0 시스템 / 설정 (상단 우측 톱니 아이콘이나 프로필 화면의 [계정 관리] 로 진입, 하단 탭 없음).
 * @param showAccount true 면 5.2 계정 관리가 바로 보이게 연다(프로필 화면의 [계정 관리], FN-SYS-006).
 */
@Serializable
data class SettingsRoute(val showAccount: Boolean = false)

/** 톱니 아이콘 연타로 설정 화면이 여러 번 쌓이지 않게 singleTop 으로 연다. */
fun NavController.navigateToSettings() =
    navigate(SettingsRoute()) { launchSingleTop = true }

/** 설정을 5.2 계정 관리 자리에서 연다(프로필 화면의 [계정 관리], FN-SYS-006). */
fun NavController.navigateToAccountSettings() =
    navigate(SettingsRoute(showAccount = true)) { launchSingleTop = true }

fun NavGraphBuilder.settingsScreen(
    onBackClick: () -> Unit,
    onOpenDebugMenu: () -> Unit = {},
    onOpenSoundTest: () -> Unit = {},
) {
    composable<SettingsRoute> { entry ->
        SettingsScreen(
            onBackClick = onBackClick,
            showAccount = entry.toRoute<SettingsRoute>().showAccount,
            onOpenDebugMenu = onOpenDebugMenu,
            onOpenSoundTest = onOpenSoundTest,
        )
    }
}

/** 테스트에서 설정 스위치를 찾을 때 쓰는 태그. */
object SettingsTags {
    const val BGM = "settings_bgm"
    const val SFX = "settings_sfx"
    const val VIBRATION = "settings_vibration"
    const val NOTIFICATION = "settings_notification"
    const val ACCOUNT_TITLE = "settings_account_title"
}

/**
 * 5.1 환경 설정 (FN-SYS-002) + 5.2 계정 관리 (FN-SYS-003·004) + 5.3 앱 정보. 탭 밖 화면이라 자체 상단 바(뒤로 가기)를 가진다.
 * 로그아웃이 끝나면 계정 상태를 보고 앱(DinoApp)이 시작 화면으로 옮긴다.
 */
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
    showAccount: Boolean = false,
    onOpenDebugMenu: () -> Unit = {},
    onOpenSoundTest: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val accountUiState by accountViewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(SettingsUiEvent.PermissionResult)
    }
    val currentLauncher by rememberUpdatedState(permissionLauncher)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.permissionRequests.collect {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    currentLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
    // 5.2 [Google 계정 연결하기]: 로그인 창은 Activity 위에 떠야 해서 화면이 띄우고 결과만 넘긴다.
    val launchGoogleSignIn = rememberGoogleSignInLauncher { accountViewModel.onEvent(AccountUiEvent.GoogleResult(it)) }
    val currentLaunchGoogleSignIn by rememberUpdatedState(launchGoogleSignIn)
    LaunchedEffect(accountViewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            accountViewModel.effects.collect { effect ->
                when (effect) {
                    AccountEffect.LaunchGoogleSignIn -> currentLaunchGoogleSignIn()
                }
            }
        }
    }
    // 기기 설정에서 알림을 켜고 돌아왔으면 안내를 지운다.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(SettingsUiEvent.ScreenResumed)
    }

    SettingsContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        modifier = modifier,
        accountUiState = accountUiState,
        onAccountEvent = accountViewModel::onEvent,
        showAccount = showAccount,
        onOpenDebugMenu = onOpenDebugMenu,
        onOpenSoundTest = onOpenSoundTest,
        accountEnabled = BuildConfig.CLOUD_SAVE,
    )
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    accountUiState: AccountUiState = AccountUiState(),
    onAccountEvent: (AccountUiEvent) -> Unit = {},
    showAccount: Boolean = false,
    onOpenDebugMenu: () -> Unit = {},
    onOpenSoundTest: () -> Unit = {},
    /** false 면 5.2 계정 관리를 그리지 않는다(게스트 빌드, D-320). */
    accountEnabled: Boolean = true,
) {
    // [showAccount] 로 열면 계정 칸이 놓인 뒤 그 자리로 한 번만 옮긴다(불러오기가 끝나야 위치를 안다).
    // 옮겼는지 저장해 두므로 디버그 화면에 다녀와도 아이가 옮겨 둔 자리를 다시 바꾸지 않는다.
    val scrollState = rememberScrollState()
    var accountScrollPending by rememberSaveable { mutableStateOf(showAccount) }
    var accountTop by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(accountTop) {
        val top = accountTop
        if (accountScrollPending && top != null) {
            scrollState.scrollTo(top)
            accountScrollPending = false
        }
    }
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
        val settings = uiState.settings ?: return@Scaffold // 불러오기 전에는 비워 둔다(D-014 와 같은 이유).
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            SectionTitle(stringResource(R.string.settings_section_sound))
            SettingCard(
                iconRes = R.drawable.ic_music,
                title = stringResource(R.string.settings_bgm),
                checked = settings.bgmEnabled,
                onCheckedChange = { onEvent(SettingsUiEvent.BgmEnabledChanged(it)) },
                tag = SettingsTags.BGM,
            ) {
                VolumeSlider(
                    label = stringResource(R.string.settings_bgm),
                    value = uiState.bgmVolume,
                    enabled = settings.bgmEnabled,
                    onValueChange = { onEvent(SettingsUiEvent.BgmVolumeChanged(it)) },
                    onValueChangeFinished = { onEvent(SettingsUiEvent.BgmVolumeChangeFinished) },
                )
            }
            SettingCard(
                iconRes = R.drawable.ic_sound,
                title = stringResource(R.string.settings_sfx),
                checked = settings.sfxEnabled,
                onCheckedChange = { onEvent(SettingsUiEvent.SfxEnabledChanged(it)) },
                tag = SettingsTags.SFX,
            ) {
                VolumeSlider(
                    label = stringResource(R.string.settings_sfx),
                    value = uiState.sfxVolume,
                    enabled = settings.sfxEnabled,
                    onValueChange = { onEvent(SettingsUiEvent.SfxVolumeChanged(it)) },
                    onValueChangeFinished = { onEvent(SettingsUiEvent.SfxVolumeChangeFinished) },
                )
            }

            SectionTitle(
                text = stringResource(R.string.settings_section_etc),
                modifier = Modifier.padding(top = DinoDimens.SpaceS),
            )
            SettingCard(
                iconRes = R.drawable.ic_vibration,
                title = stringResource(R.string.settings_vibration),
                description = stringResource(R.string.settings_vibration_desc),
                checked = settings.vibrationEnabled,
                onCheckedChange = { onEvent(SettingsUiEvent.VibrationEnabledChanged(it)) },
                tag = SettingsTags.VIBRATION,
            )
            SettingCard(
                iconRes = R.drawable.ic_bell,
                title = stringResource(R.string.settings_notification),
                description = stringResource(R.string.settings_notification_desc),
                checked = settings.notificationEnabled,
                onCheckedChange = { onEvent(SettingsUiEvent.NotificationEnabledChanged(it)) },
                tag = SettingsTags.NOTIFICATION,
            ) {
                if (uiState.notificationBlocked) {
                    Text(
                        text = stringResource(R.string.settings_notification_blocked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            if (accountEnabled && accountUiState.account != null) {
                SectionTitle(
                    text = stringResource(R.string.settings_section_account),
                    modifier = Modifier
                        .onGloballyPositioned { accountTop = it.positionInParent().y.roundToInt() }
                        .padding(top = DinoDimens.SpaceS)
                        .testTag(SettingsTags.ACCOUNT_TITLE),
                )
                AccountSection(uiState = accountUiState, onEvent = onAccountEvent)
            }
            // 5.3 앱 정보: 버전 · 개인정보처리방침.
            SectionTitle(
                text = stringResource(R.string.settings_section_app_info),
                modifier = Modifier.padding(top = DinoDimens.SpaceS),
            )
            AppInfoSection(versionName = BuildConfig.VERSION_NAME)
            // 디버그 빌드에만 보인다(결정 D-223). 릴리스 빌드의 DebugMenuEntry 는 아무것도 그리지 않는다.
            if (DebugMenu.ENABLED) {
                DebugMenuEntry(onClick = onOpenDebugMenu, modifier = Modifier.padding(top = DinoDimens.SpaceL))
                // 명세 14-7: 디버그 빌드 전용 사운드 테스트(모든 소리 키·공룡 울음·BGM 전환).
                SoundTestEntry(onClick = onOpenSoundTest, modifier = Modifier.padding(top = DinoDimens.SpaceS))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * 아이콘 + 이름(+ 설명) + "켜짐/꺼짐" + 스위치. 줄 전체를 눌러도 바뀐다(작은 스위치를 정확히 누르지 않아도 됨).
 * [extra] 는 스위치 줄 아래에 붙는 내용(음량 슬라이더, 안내 문구).
 */
@Composable
private fun SettingCard(
    @DrawableRes iconRes: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
    description: String? = null,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val uiSound = LocalUiSound.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = DinoDimens.MinTouchTarget)
                    .testTag(tag)
                    .toggleable(value = checked, role = Role.Switch) {
                        uiSound.play(SoundKey.UI_TOGGLE)
                        onCheckedChange(it)
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    if (description != null) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // 스위치 모양만으로는 켜졌는지 헷갈릴 수 있어 글자로도 알려 준다. 스위치 상태는 TalkBack 이 읽는다.
                Text(
                    text = stringResource(if (checked) R.string.settings_state_on else R.string.settings_state_off),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Switch(checked = checked, onCheckedChange = null)
            }
            extra?.invoke(this)
        }
    }
}

/** 음량 0~100% (10% 단위). 꺼져 있으면 흐리게 보이고 움직일 수 없다. */
@Composable
private fun VolumeSlider(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val description = stringResource(R.string.cd_volume, label)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Text(
            text = stringResource(R.string.settings_volume),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            enabled = enabled,
            steps = VOLUME_STEPS,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = description },
        )
    }
}

/** 0 과 1 사이 눈금 9개 → 10% 단위. */
private const val VOLUME_STEPS = 9

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SettingsContentPreview() {
    DinoTheme {
        SettingsContent(
            uiState = SettingsUiState(settings = GameSettings()),
            onEvent = {},
            onBackClick = {},
            accountUiState = AccountUiState(account = AccountUi.Guest),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SettingsContentOffPreview() {
    DinoTheme {
        SettingsContent(
            uiState = SettingsUiState(
                settings = GameSettings(bgmEnabled = false, sfxVolume = 0.3f, vibrationEnabled = false),
                notificationBlocked = true,
            ),
            onEvent = {},
            onBackClick = {},
        )
    }
}
