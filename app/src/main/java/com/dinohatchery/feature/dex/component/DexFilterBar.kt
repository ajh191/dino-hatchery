package com.dinohatchery.feature.dex.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.primaryButtonWidth
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.DexFilter
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period

/** 테스트에서 칩을 찾을 때 쓰는 태그. [value] 가 null 이면 그 칸의 [전체] 칩. */
fun dexFilterChipTag(group: DexFilterGroup, value: Enum<*>?): String =
    "dex_filter_${group.name.lowercase()}_${value?.name?.lowercase() ?: "all"}"

/** 필터 결과 "N마리 중에 M마리를 모았어요" 줄. */
const val DEX_FILTER_RESULT_TAG = "dex_filter_result"

/** 빈 결과 안내. */
const val DEX_FILTER_EMPTY_TAG = "dex_filter_empty"

/** 칩 줄 종류. */
enum class DexFilterGroup { PERIOD, DIET, GRADE }

/**
 * 2.1.2 도감 칩 필터 (FN-DOCK-003): [시대] [먹이] [등급] 세 줄. 줄마다 [전체] + 값 칩, 하나만 고른다.
 * 결정: 칩은 버튼과 같은 56dp 높이의 둥근 알약 모양(명세 8절 최소 터치 영역)이고, 좁은 화면에서는 다음 줄로 넘긴다.
 * 고른 칩은 진한 색(등급은 등급 색)으로 채워진다. TalkBack 은 "시대 트라이아스기, 선택됨" 처럼 읽는다.
 */
@Composable
fun DexFilterBar(
    filter: DexFilter,
    onPeriodClick: (Period?) -> Unit,
    onDietClick: (Diet?) -> Unit,
    onGradeClick: (EggGrade?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
        val periodLabel = stringResource(R.string.dex_filter_period)
        ChipRow(label = periodLabel) {
            AllChip(DexFilterGroup.PERIOD, periodLabel, selected = filter.period == null) { onPeriodClick(null) }
            Period.entries.forEach { period ->
                FilterChip(
                    tag = dexFilterChipTag(DexFilterGroup.PERIOD, period),
                    groupLabel = periodLabel,
                    text = stringResource(period.labelRes()),
                    selected = filter.period == period,
                    onClick = { onPeriodClick(period) },
                )
            }
        }
        val dietLabel = stringResource(R.string.dex_filter_diet)
        ChipRow(label = dietLabel) {
            AllChip(DexFilterGroup.DIET, dietLabel, selected = filter.diet == null) { onDietClick(null) }
            Diet.entries.forEach { diet ->
                FilterChip(
                    tag = dexFilterChipTag(DexFilterGroup.DIET, diet),
                    groupLabel = dietLabel,
                    text = stringResource(diet.labelRes()),
                    selected = filter.diet == diet,
                    onClick = { onDietClick(diet) },
                    iconRes = diet.iconRes(),
                )
            }
        }
        val gradeLabel = stringResource(R.string.dex_filter_grade)
        ChipRow(label = gradeLabel) {
            AllChip(DexFilterGroup.GRADE, gradeLabel, selected = filter.grade == null) { onGradeClick(null) }
            EggGrade.entries.forEach { grade ->
                FilterChip(
                    tag = dexFilterChipTag(DexFilterGroup.GRADE, grade),
                    groupLabel = gradeLabel,
                    text = stringResource(grade.labelRes()),
                    selected = filter.grade == grade,
                    onClick = { onGradeClick(grade) },
                    selectedColor = DinoColors.grade(grade),
                    dotColor = DinoColors.grade(grade),
                )
            }
        }
    }
}

/**
 * 왼쪽에 칸 이름, 오른쪽에 칩. 결정: 칩이 한 줄에 다 들어가지 않으면 다음 줄로 넘긴다(옆으로 밀기 대신)
 * → 작은 폰에서도 모든 칩이 늘 보인다(잘린 "백악기" 칩을 아이가 못 찾는 일이 없다).
 */
@Composable
private fun ChipRow(label: String, chips: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .width(RowLabelWidth)
                .heightIn(min = DinoDimens.MinTouchTarget)
                // 칩마다 "시대 트라이아스기" 처럼 칸 이름을 함께 읽으므로 따로 읽지 않는다.
                .clearAndSetSemantics {},
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            modifier = Modifier
                .weight(1f)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            chips()
        }
    }
}

@Composable
private fun AllChip(group: DexFilterGroup, groupLabel: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        tag = dexFilterChipTag(group, null),
        groupLabel = groupLabel,
        text = stringResource(R.string.dex_filter_all),
        selected = selected,
        onClick = onClick,
    )
}

/**
 * 고를 수 있는 칩 하나.
 * @param iconRes 앞에 붙는 색 있는 픽토그램(먹이).
 * @param dotColor 앞에 붙는 색 동그라미(등급). 고르면 바탕이 같은 색이 되어 흰 동그라미로 바뀐다.
 */
@Composable
private fun FilterChip(
    tag: String,
    groupLabel: String,
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    @DrawableRes iconRes: Int? = null,
    dotColor: Color? = null,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
) {
    val description = stringResource(R.string.cd_dex_filter_chip, groupLabel, text)
    val background = if (selected) selectedColor else MaterialTheme.colorScheme.surface
    val border = if (selected) {
        BorderStroke(ChipBorder, selectedColor)
    } else {
        BorderStroke(ChipBorder, MaterialTheme.colorScheme.outline)
    }
    Row(
        modifier = Modifier
            .testTag(tag)
            .heightIn(min = DinoDimens.MinTouchTarget)
            .clip(CircleShape)
            .background(background)
            .border(border, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = DinoDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null, // 칩 글자가 같은 내용을 읽어 준다
                tint = Color.Unspecified,
                modifier = Modifier.size(DinoDimens.IconSmall),
            )
        }
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(GradeDot)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else dotColor),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** 고른 조건이 있을 때 결과 요약: "4마리 중에 2마리를 모았어요". */
@Composable
fun DexFilterResultLine(progress: CollectionProgress, modifier: Modifier = Modifier) {
    val total = formatAmount(progress.total.toLong())
    val discovered = formatAmount(progress.discovered.toLong())
    val description = stringResource(R.string.cd_dex_filter_result, total, discovered)
    Text(
        text = stringResource(R.string.dex_filter_result, total, discovered),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier
            .testTag(DEX_FILTER_RESULT_TAG)
            .clearAndSetSemantics { contentDescription = description },
    )
}

/** 결과 0건 안내 + [모두 보기](모든 칸을 전체로). */
@Composable
fun DexFilterEmpty(onShowAll: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(DEX_FILTER_EMPTY_TAG)
            .padding(vertical = DinoDimens.SpaceXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        Box(
            modifier = Modifier
                .size(EmptyIconBox)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tab_dex),
                contentDescription = null, // 아래 글자가 같은 내용을 읽어 준다
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(DinoDimens.IconLarge),
            )
        }
        Text(
            text = stringResource(R.string.dex_filter_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.dex_filter_empty_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        DinoSecondaryButton(
            text = stringResource(R.string.action_show_all),
            onClick = onShowAll,
            iconRes = R.drawable.ic_tab_dex,
            modifier = Modifier.primaryButtonWidth(),
        )
    }
}

private val RowLabelWidth = 44.dp
private val ChipBorder = 2.dp
private val GradeDot = 10.dp
private val EmptyIconBox = 64.dp

// ─── 미리보기 (가짜 필터) ───

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexFilterBarAllPreview() {
    DinoTheme {
        DexFilterBar(
            filter = DexFilter(),
            onPeriodClick = {},
            onDietClick = {},
            onGradeClick = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexFilterBarSelectedPreview() {
    DinoTheme {
        Column(Modifier.padding(DinoDimens.SpaceL), verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
            DexFilterBar(
                filter = DexFilter(period = Period.CRETACEOUS, diet = Diet.CARNIVORE, grade = EggGrade.LEGENDARY),
                onPeriodClick = {},
                onDietClick = {},
                onGradeClick = {},
            )
            DexFilterResultLine(CollectionProgress(discovered = 1, total = 3))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexFilterEmptyPreview() {
    DinoTheme { DexFilterEmpty(onShowAll = {}) }
}
