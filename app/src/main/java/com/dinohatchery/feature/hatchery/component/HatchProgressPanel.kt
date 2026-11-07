package com.dinohatchery.feature.hatchery.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress

/** 테스트에서 남은 탭 문구를 찾을 때 쓰는 태그. */
const val REMAINING_TAPS_TAG = "hatch_remaining_taps"

/** 1.1.2: "남은 탭 45 / 100" + 등급 색 진행 게이지. */
@Composable
fun HatchProgressPanel(
    grade: EggGrade,
    progress: HatchProgress,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        Text(
            text = stringResource(
                R.string.hatch_remaining_taps,
                formatAmount(progress.remainingTaps.toLong()),
                formatAmount(progress.totalTaps.toLong()),
            ),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag(REMAINING_TAPS_TAG),
        )
        HatchGauge(fraction = progress.fraction, grade = grade, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun HatchGauge(fraction: Float, grade: EggGrade, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(GAUGE_ANIM_MILLIS),
        label = "hatchGauge",
    )
    val description = stringResource(R.string.cd_hatch_gauge)
    Box(
        modifier = modifier
            .height(GaugeHeight)
            .clip(CircleShape)
            .background(DinoColors.gradeContainer(grade))
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(DinoColors.grade(grade)),
        )
    }
}

private val GaugeHeight = 20.dp
private const val GAUGE_ANIM_MILLIS = 150

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun HatchProgressPanelPreview() {
    DinoTheme {
        HatchProgressPanel(
            grade = EggGrade.RARE,
            progress = HatchProgress(totalTaps = 500, remainingTaps = 180),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
