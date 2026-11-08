package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.component.rememberDrawableIdByName
import com.dinohatchery.domain.logic.runner.RunnerWorldView

/** 테스트에서 게임 화면을 찾을 때 쓰는 태그. */
const val RUNNER_CANVAS_TAG = "runner_canvas"

/**
 * 3.2.2 플레이 화면 (Compose Canvas). 그리기만 한다 — 조작은 [RunnerControls] 버튼으로 한다.
 *
 * 결정: 프레임마다 화면을 다시 구성(recomposition)하지 않는다. [frameTick] 을 그리기 단계에서만 읽어서
 * 프레임 시각이 바뀌면 그리기만 다시 한다 → 60fps 를 지키기 쉽다. 월드는 [worldProvider] 로 그때그때 읽는다.
 */
@Composable
fun RunnerGameCanvas(
    worldProvider: () -> RunnerWorldView,
    alphaProvider: () -> Float,
    frameTick: () -> Long,
    characterImageRes: String?,
    modifier: Modifier = Modifier,
) {
    val characterPainter = painterResource(
        rememberDrawableIdByName(characterImageRes.orEmpty(), fallback = R.drawable.ic_tab_dex),
    )
    val showCharacter = characterImageRes != null
    val description = stringResource(R.string.cd_runner_game)

    Spacer(
        modifier = modifier
            .testTag(RUNNER_CANVAS_TAG)
            .semantics { contentDescription = description }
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
