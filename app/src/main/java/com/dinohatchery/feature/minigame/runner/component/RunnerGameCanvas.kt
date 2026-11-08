package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.component.rememberDrawableIdByName
import com.dinohatchery.domain.logic.runner.RunnerWorldView

/** 테스트에서 게임 화면을 찾을 때 쓰는 태그. */
const val RUNNER_CANVAS_TAG = "runner_canvas"

/**
 * 3.2.2 플레이 화면 (Compose Canvas). 탭 = 점프, 아래로 스와이프 = 슬라이딩.
 *
 * 결정: 프레임마다 화면을 다시 구성(recomposition)하지 않는다. [frameTick] 을 그리기 단계에서만 읽어서
 * 프레임 시각이 바뀌면 그리기만 다시 한다 → 60fps 를 지키기 쉽다. 월드는 [worldProvider] 로 그때그때 읽는다.
 *
 * TalkBack: 화면을 두 번 탭하면 점프, 사용자 동작 메뉴에서 슬라이딩.
 */
@Composable
fun RunnerGameCanvas(
    worldProvider: () -> RunnerWorldView,
    alphaProvider: () -> Float,
    frameTick: () -> Long,
    characterImageRes: String?,
    onJump: () -> Unit,
    onSlide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val characterPainter = painterResource(
        rememberDrawableIdByName(characterImageRes.orEmpty(), fallback = R.drawable.ic_tab_dex),
    )
    val showCharacter = characterImageRes != null
    val jump by rememberUpdatedState(onJump)
    val slide by rememberUpdatedState(onSlide)
    val description = stringResource(R.string.cd_runner_game)
    val jumpLabel = stringResource(R.string.action_jump)
    val slideLabel = stringResource(R.string.action_slide)

    Spacer(
        modifier = modifier
            .testTag(RUNNER_CANVAS_TAG)
            .semantics {
                contentDescription = description
                onClick(label = jumpLabel) {
                    jump()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(slideLabel) {
                        slide()
                        true
                    },
                )
            }
            .pointerInput(Unit) { detectRunnerGestures(onJump = { jump() }, onSlide = { slide() }) }
            .drawWithCache {
                val sky = skyBrush(size.height)
                val path = Path()
                onDrawBehind {
                    frameTick() // 프레임 시각을 읽어 둔다 → 바뀌면 그리기만 다시 한다.
                    drawRunnerWorld(
                        world = worldProvider(),
                        alpha = alphaProvider(),
                        character = if (showCharacter) characterPainter else null,
                        sky = sky,
                        path = path,
                    )
                }
            },
    )
}
