package com.dinohatchery.feature.dex.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinosaurImage
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.feature.dex.DexCardUi

/** 테스트에서 공룡 카드를 찾을 때 쓰는 태그. */
fun dexCardTag(speciesId: String): String = "dex_card_$speciesId"

/**
 * 2.1.3 도감 카드 (FN-DOCK-001).
 * - 부화시킨 공룡: 원본 그림 + 이름, 등급 색 테두리·바탕.
 * - 아직 못 만난 공룡: 같은 그림에 검은색 ColorFilter(실루엣) + "???", 등급을 알 수 없게 무채색.
 */
@Composable
fun DexCard(
    card: DexCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val discovered = card as? DexCardUi.Discovered
    val number = formatAmount(card.number.toLong())
    val description = if (discovered != null) {
        stringResource(
            R.string.cd_dex_card_discovered,
            number,
            discovered.name,
            stringResource(discovered.grade.labelRes()),
        )
    } else {
        stringResource(R.string.cd_dex_card_locked, number)
    }
    val shape = MaterialTheme.shapes.medium
    val borderColor = discovered?.let { DinoColors.grade(it.grade) } ?: MaterialTheme.colorScheme.outline
    val imageBackground = discovered?.let { DinoColors.gradeContainer(it.grade) }
        ?: MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .testTag(dexCardTag(card.speciesId))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(CardBorderWidth, borderColor, shape)
            .clickable(
                onClickLabel = stringResource(R.string.action_view_detail),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(DinoDimens.SpaceS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        DinosaurImage(
            imageRes = card.imageRes,
            contentDescription = null, // 카드 설명(번호·이름·등급)이 대신 읽어 준다
            silhouette = discovered == null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.small)
                .background(imageBackground)
                .padding(DinoDimens.SpaceXS),
        )
        CardName(
            text = discovered?.name ?: stringResource(R.string.dex_unknown_name),
            color = if (discovered != null) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            // "???" 를 "물음표 물음표…" 로 읽지 않도록 카드 설명만 읽게 한다.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/**
 * 공룡 이름. 3열 카드는 좁아서(작은 폰에서 글자 6개 남짓) 긴 이름은 두 줄로 고르게 나누고,
 * 그래도 넘치면 글자를 조금씩 줄인다. 모든 카드 높이가 같도록 두 줄 높이를 항상 차지한다.
 */
@Composable
private fun CardName(text: String, color: Color, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelLarge.copy(
        textAlign = TextAlign.Center,
        lineBreak = CardNameLineBreak,
    )
    val boxHeight = with(LocalDensity.current) { (style.lineHeight * NAME_MAX_LINES).toDp() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(boxHeight),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = style,
            color = { color },
            maxLines = NAME_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = NameMinFontSize,
                maxFontSize = style.fontSize,
                stepSize = NameFontStep,
            ),
        )
    }
}

/** 두 줄로 나눌 때 "파키케팔로사우/루스" 가 아니라 "파키케팔/로사우루스" 처럼 고르게 나눈다. */
private val CardNameLineBreak = LineBreak(
    strategy = LineBreak.Strategy.Balanced,
    strictness = LineBreak.Strictness.Normal,
    wordBreak = LineBreak.WordBreak.Default,
)
private const val NAME_MAX_LINES = 2
private val NameMinFontSize = 12.sp
private val NameFontStep = 1.sp
private val CardBorderWidth = 2.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DexCardPreview() {
    DinoTheme {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            val cardModifier = Modifier.width(104.dp)
            DexCard(
                card = DexCardUi.Discovered("velociraptor", 14, "dino_velociraptor", "벨로키랍토르", EggGrade.COMMON),
                onClick = {},
                modifier = cardModifier,
            )
            DexCard(
                card = DexCardUi.Discovered(
                    "pachycephalosaurus",
                    19,
                    "dino_pachycephalosaurus",
                    "파키케팔로사우루스",
                    EggGrade.LEGENDARY,
                ),
                onClick = {},
                modifier = cardModifier,
            )
            DexCard(
                card = DexCardUi.Locked("tyrannosaurus", 27, "dino_tyrannosaurus"),
                onClick = {},
                modifier = cardModifier,
            )
        }
    }
}
