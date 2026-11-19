package com.dinohatchery.feature.minigame.runner.component

import android.content.Context
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.dino.DinoSpriteCache
import com.dinohatchery.domain.logic.runner.RunnerPose
import com.dinohatchery.domain.logic.runner.RunnerViewport
import com.dinohatchery.domain.logic.runner.RunnerWorldView
import com.dinohatchery.feature.minigame.runner.toDinoPose

/** 테스트에서 게임 화면을 찾을 때 쓰는 태그. */
const val RUNNER_CANVAS_TAG = "runner_canvas"

/**
 * 3.2.2 플레이 화면 (Compose Canvas). 그리기만 한다 — 조작은 [RunnerControls] 버튼으로 한다.
 *
 * 결정: 프레임마다 화면을 다시 구성(recomposition)하지 않는다. [frameTick] 을 그리기 단계에서만 읽어서
 * 프레임 시각이 바뀌면 그리기만 다시 한다 → 60fps 를 지키기 쉽다. 월드는 [worldProvider] 로 그때그때 읽는다.
 *
 * 공룡은 도트 스프라이트(RUN_A/RUN_B/JUMP/SLIDE)를 정수 배율로 그린다([RunnerViewport], 결정 D-209).
 * 화면 폭이 정해지면 [onWidthChanged] 로 알려 엔진이 화면 밖에서 장애물을 내보내게 한다.
 */
@Composable
fun RunnerGameCanvas(
    worldProvider: () -> RunnerWorldView,
    alphaProvider: () -> Float,
    frameTick: () -> Long,
    characterSpeciesId: String?,
    onWidthChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val frames = remember(characterSpeciesId) {
        characterSpeciesId?.let { loadRunnerFrames(context.applicationContext, it) }
    }
    val description = stringResource(R.string.cd_runner_game)

    Spacer(
        modifier = modifier
            .testTag(RUNNER_CANVAS_TAG)
            .semantics { contentDescription = description }
            .onSizeChanged { onWidthChanged(it.width) }
            .drawWithCache {
                val viewport = RunnerViewport.forWidth(size.width.toInt())
                val sky = skyBrush(size.height)
                val path = Path()
                onDrawBehind {
                    frameTick() // 프레임 시각을 읽어 둔다 → 바뀌면 그리기만 다시 한다.
                    drawRunnerWorld(
                        world = worldProvider(),
                        alpha = alphaProvider(),
                        viewport = viewport,
                        frames = frames,
                        sky = sky,
                        path = path,
                    )
                }
            },
    )
}

/** 러닝 프레임 4장(앱 전체 캐시에서). 하나라도 없으면 null → 공룡을 그리지 않는다. */
private fun loadRunnerFrames(context: Context, speciesId: String): Map<RunnerPose, ImageBitmap>? = buildMap {
    for (pose in RunnerPose.entries) {
        put(pose, DinoSpriteCache.frame(context, speciesId, pose.toDinoPose()) ?: return null)
    }
}
