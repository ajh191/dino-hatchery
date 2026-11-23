package com.dinohatchery.feature.start

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.component.EggImage
import com.dinohatchery.core.designsystem.component.primaryButtonWidth
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.feature.start.component.ChooseSaveDialog
import com.dinohatchery.feature.start.component.SaveSummaryUi
import com.dinohatchery.feature.start.component.SignInFailedDialog
import com.dinohatchery.feature.start.component.rememberGoogleSignInLauncher
import kotlinx.serialization.Serializable

/** 0.0 시작 화면. 첫 실행이거나 로그아웃한 뒤에만 보인다(하단 탭·재화바 없음). */
@Serializable
data object StartRoute

fun NavGraphBuilder.startScreen(onEnterMain: () -> Unit) {
    composable<StartRoute> { StartScreen(onEnterMain = onEnterMain) }
}

/** 테스트에서 시작 화면 버튼을 찾을 때 쓰는 태그. */
object StartTags {
    const val GOOGLE = "start_google"
    const val GUEST = "start_guest"
}

@Composable
fun StartScreen(
    onEnterMain: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StartViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val launchGoogleSignIn = rememberGoogleSignInLauncher { viewModel.onEvent(StartUiEvent.GoogleResult(it)) }
    val currentLaunch by rememberUpdatedState(launchGoogleSignIn)
    val currentOnEnterMain by rememberUpdatedState(onEnterMain)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    StartEffect.LaunchGoogleSignIn -> currentLaunch()
                    StartEffect.NavigateToMain -> currentOnEnterMain()
                }
            }
        }
    }
    StartContent(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
}

/**
 * 결정(D-175): 명세 순서대로 [Google로 로그인] 위, [게스트로 시작하기] 아래. 게스트가 기본(명세 9절)이라 게스트를 채운 주요 버튼으로,
 * Google 은 테두리 버튼으로 둔다. 각 버튼 밑에 기록이 어디에 저장되는지 한 줄로 알려 준다.
 * Google 공식 로고 대신 일반 계정 아이콘을 쓴다(브랜드 에셋은 docs/ASSETS.md 에서 교체).
 */
@Composable
fun StartContent(
    uiState: StartUiState,
    onEvent: (StartUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DinoDimens.SpaceXL, vertical = DinoDimens.SpaceXXL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        ) {
            EggImage(
                grade = EggGrade.LEGENDARY,
                colorVariant = 0,
                modifier = Modifier
                    .padding(top = DinoDimens.SpaceXL)
                    .size(width = EggWidth, height = EggHeight),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.start_subtitle),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(DinoDimens.SpaceL))

            GoogleSignInButton(
                enabled = uiState.buttonsEnabled,
                onClick = { onEvent(StartUiEvent.GoogleClicked) },
                modifier = Modifier
                    .primaryButtonWidth()
                    .testTag(StartTags.GOOGLE),
            )
            ButtonCaption(stringResource(R.string.start_google_desc))

            DinoPrimaryButton(
                text = stringResource(R.string.action_start_guest),
                onClick = { onEvent(StartUiEvent.GuestClicked) },
                enabled = uiState.buttonsEnabled,
                iconRes = R.drawable.ic_tab_hatchery,
                modifier = Modifier
                    .padding(top = DinoDimens.SpaceS)
                    .primaryButtonWidth()
                    .testTag(StartTags.GUEST),
            )
            ButtonCaption(stringResource(R.string.start_guest_desc))

            if (uiState.isSigningIn) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(DinoDimens.Icon), strokeWidth = ProgressStroke)
                    Text(text = stringResource(R.string.start_signing_in), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }

    when (val dialog = uiState.dialog) {
        StartDialog.SignInFailed -> SignInFailedDialog(
            onPlayAsGuest = { onEvent(StartUiEvent.GuestClicked) },
            onClose = { onEvent(StartUiEvent.DismissDialog) },
        )
        is StartDialog.ChooseSave -> ChooseSaveDialog(
            device = dialog.device,
            cloud = dialog.cloud,
            onChoose = { onEvent(StartUiEvent.SaveChosen(it)) },
            onCancel = { onEvent(StartUiEvent.SaveChoiceCancelled) },
        )
        null -> Unit
    }
}

/** [Google로 로그인]: 흰 바탕 + 테두리, 계정 아이콘 + 글자. 높이 56dp 이상. */
@Composable
private fun GoogleSignInButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = withUiSound(SoundKey.UI_TAP, onClick),
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(ButtonBorder, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = DinoDimens.MinTouchTarget),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_account),
            contentDescription = null, // 글자가 같은 뜻
            modifier = Modifier.size(DinoDimens.Icon),
        )
        Spacer(Modifier.width(DinoDimens.SpaceS))
        Text(text = stringResource(R.string.action_sign_in_google), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ButtonCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** EggImage 가 가장 보기 좋은 가로:세로 4:5 (부화장·상점·부화 연출과 같은 비율). */
private val EggWidth = 152.dp
private val EggHeight = 190.dp
private val ButtonBorder = 2.dp
private val ProgressStroke = 3.dp

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun StartContentPreview() {
    DinoTheme {
        StartContent(uiState = StartUiState(), onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun StartContentSigningInPreview() {
    DinoTheme {
        StartContent(uiState = StartUiState(isSigningIn = true), onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun StartContentChooseSavePreview() {
    val time = DisplayTime(year = 2026, month = 11, day = 14, isPm = true, hour = 3, minute = 20, showYear = false)
    DinoTheme {
        StartContent(
            uiState = StartUiState(
                dialog = StartDialog.ChooseSave(
                    device = SaveSummaryUi(dinosaurCount = 3, gold = 1_250, lastPlayed = time),
                    cloud = SaveSummaryUi(dinosaurCount = 12, gold = 48_300, lastPlayed = time.copy(day = 2)),
                ),
            ),
            onEvent = {},
        )
    }
}
