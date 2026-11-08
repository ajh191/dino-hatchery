package com.dinohatchery.feature.dex.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.CollectionProgress

/** 테스트에서 수집 현황 상자를 찾을 때 쓰는 태그. 숫자는 이 상자의 contentDescription 에 들어 있다. */
const val DEX_PROGRESS_TAG = "dex_progress"

/** 2.1.1 수집 현황: "12 / 30마리 (40%)" + 게이지. 도감 목록 위에 고정돼 스크롤해도 항상 보인다. */
@Composable
fun CollectionProgressHeader(
    progress: CollectionProgress,
    modifier: Modifier = Modifier,
) {
    val discovered = formatAmount(progress.discovered.toLong())
    val total = formatAmount(progress.total.toLong())
    val percent = formatAmount(progress.percent.toLong())
    val description = stringResource(R.string.cd_dex_progress, discovered, total, percent)
    val fraction = if (progress.total <= 0) 0f else progress.discovered.toFloat() / progress.total

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(DEX_PROGRESS_TAG)
            // TalkBack 은 "공룡 30마리 중에 12마리를 모았어요…" 한 문장만 읽는다(안쪽 글자·태그는 지워진다).
            .clearAndSetSemantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Box(
                modifier = Modifier
                    .size(HeaderIconBox)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tab_dex),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(DinoDimens.Icon),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
            ) {
                Text(
                    text = stringResource(R.string.dex_progress_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.dex_progress, discovered, total, percent),
                    style = MaterialTheme.typography.titleLarge,
                )
                CollectionGauge(fraction = fraction, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** 새로 모으면 게이지가 부드럽게 늘어난다. */
@Composable
private fun CollectionGauge(fraction: Float, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(GAUGE_ANIM_MILLIS),
        label = "collectionGauge",
    )
    Box(
        modifier = modifier
            .height(GaugeHeight)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
        }
    }
}

private val HeaderIconBox = 48.dp
private val GaugeHeight = 12.dp
private const val GAUGE_ANIM_MILLIS = 600

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CollectionProgressHeaderPreview() {
    DinoTheme {
        CollectionProgressHeader(
            progress = CollectionProgress(discovered = 12, total = 30),
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}
