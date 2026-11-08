package com.dinohatchery.feature.dex.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme

/** 상세 정보 묶음 카드 (흰 바탕 둥근 상자). [title] 이 있으면 맨 위에 아이콘 + 제목을 단다. */
@Composable
fun DexInfoCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    @DrawableRes titleIconRes: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            if (title != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                ) {
                    if (titleIconRes != null) {
                        Icon(
                            painter = painterResource(titleIconRes),
                            contentDescription = null, // 제목이 같은 내용을 읽어 준다
                            tint = Color.Unspecified,
                            modifier = Modifier.size(DinoDimens.Icon),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
            content()
        }
    }
}

/**
 * 생태 정보 한 줄: 색 아이콘 + 항목 이름("먹이") + 값("초식") + 쉬운 설명(선택).
 * TalkBack 이 "먹이, 초식, 풀과 나뭇잎을 먹어요" 처럼 한 번에 읽도록 묶는다.
 */
@Composable
fun DexInfoRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Box(
            modifier = Modifier
                .size(InfoIconBox)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
                tint = Color.Unspecified,
                modifier = Modifier.size(InfoIconSize),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.titleMedium)
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 재미있는 상식 한 개: 동그란 점 + 문장. 점은 글자가 아니라 그림이라 strings.xml 이 필요 없다. */
@Composable
fun DexFactItem(fact: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Box(
            modifier = Modifier
                .padding(top = BulletTopPadding)
                .size(BulletSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Text(text = fact, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

private val InfoIconBox = 48.dp
private val InfoIconSize = 28.dp
private val BulletSize = 8.dp

/** bodyLarge 첫 줄 가운데에 점이 오도록 (줄 높이 26sp − 점 8dp) / 2. */
private val BulletTopPadding = 9.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexInfoCardPreview() {
    DinoTheme {
        // 값(후기 백악기 등)은 가짜 공룡 데이터, 항목 이름은 실제 문자열 리소스.
        DexInfoCard(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            title = stringResource(R.string.dex_facts_title),
            titleIconRes = R.drawable.ic_info_fact,
        ) {
            DexInfoRow(R.drawable.ic_info_period, stringResource(R.string.dex_label_period), "후기 백악기")
            DexInfoRow(
                iconRes = R.drawable.ic_diet_omnivore,
                label = stringResource(R.string.dex_label_diet),
                value = stringResource(R.string.diet_omnivore),
                description = stringResource(R.string.diet_omnivore_desc),
            )
            DexInfoRow(R.drawable.ic_info_length, stringResource(R.string.dex_label_length), "약 9~10m")
            DexInfoRow(R.drawable.ic_info_region, stringResource(R.string.dex_label_region), "몽골")
            DexFactItem(fact = "긴 발톱이 있어요.")
        }
    }
}
