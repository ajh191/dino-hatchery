package com.dinohatchery.feature.dex.component

import androidx.compose.foundation.background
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
import com.dinohatchery.core.designsystem.component.AffectionHeartBadge
import com.dinohatchery.core.designsystem.component.KoreanRibbon
import com.dinohatchery.core.designsystem.component.PixelFrameDefaults
import com.dinohatchery.core.designsystem.component.PixelNotchShape
import com.dinohatchery.core.designsystem.component.pixelFrame
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.feature.dex.DexCardUi

/** 테스트에서 공룡 카드를 찾을 때 쓰는 태그. */
fun dexCardTag(speciesId: String): String = "dex_card_$speciesId"

/**
 * 2.1.3 도감 카드 (FN-DOCK-001, 명세 11-1).
 * - 부화시킨 공룡: 숨 쉬는 도트 그림(IDLE_A ↔ IDLE_B) + 이름, 등급 도트 테두리·바탕. 우리나라 공룡은 위쪽에 리본.
 * - 아직 못 만난 공룡: 같은 그림에 #2B2B2B 실루엣 + "???", 등급을 알 수 없게 무채색 테두리.
 * - 16-5: 부화시킨 공룡은 그림 오른쪽 아래에 작은 하트 + 단계 숫자(하트 5 는 분홍 바탕). 카드 설명 끝에 "하트 3개".
 */
@Composable
fun DexCard(
    card: DexCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val discovered = card as? DexCardUi.Discovered
    val number = formatAmount(card.number.toLong())
    val cardDescription = if (discovered != null) {
        stringResource(
            R.string.cd_dex_card_discovered,
            number,
            discovered.name,
            stringResource(discovered.grade.labelRes()),
        )
    } else {
        stringResource(R.string.cd_dex_card_locked, number)
    }
    val withRibbon = if (discovered?.isKorean == true) {
        stringResource(R.string.cd_with_korean_ribbon, cardDescription)
    } else {
        cardDescription
    }
    val description = if (discovered != null) {
        "$withRibbon. " + stringResource(R.string.cd_dex_card_hearts, formatAmount(discovered.affectionLevel.toLong()))
    } else {
        withRibbon
    }
    val frame = discovered?.let { PixelFrameDefaults.grade(it.grade) }
        ?: PixelFrameDefaults.plain(MaterialTheme.colorScheme.outline)
    val imageBackground = discovered?.let { DinoColors.gradeContainer(it.grade) }
        ?: MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .testTag(dexCardTag(card.speciesId))
            .pixelFrame(frame, background = MaterialTheme.colorScheme.surface)
            .clickable(
                onClickLabel = stringResource(R.string.action_view_detail),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(PixelFrameDefaults.CardPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        // 카드 설명(번호·이름·등급·리본)이 대신 읽어 준다 → 그림·리본은 따로 읽지 않는다.
        Box(modifier = Modifier.clearAndSetSemantics {}) {
            DinoImage(
                speciesId = card.speciesId,
                animate = discovered != null,
                silhouette = discovered == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(PixelNotchShape(PixelFrameDefaults.Pixel))
                    .background(imageBackground),
            )
            if (discovered?.isKorean == true) {
                KoreanRibbon(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = DinoDimens.SpaceXS),
                )
            }
            if (discovered != null) {
                AffectionHeartBadge(
                    level = discovered.affectionLevel,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(DinoDimens.SpaceXS),
                )
            }
        }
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

@Preview(showBackground = true, widthDp = 480)
@Composable
private fun DexCardPreview() {
    DinoTheme {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            val cardModifier = Modifier.width(104.dp)
            DexCard(
                card = DexCardUi.Discovered("velociraptor", 14, "벨로키랍토르", EggGrade.COMMON),
                onClick = {},
                modifier = cardModifier,
            )
            DexCard(
                card = DexCardUi.Discovered("koreaceratops", 26, "코리아케라톱스", EggGrade.RARE, isKorean = true),
                onClick = {},
                modifier = cardModifier,
            )
            DexCard(
                card = DexCardUi.Discovered("tyrannosaurus", 27, "티라노사우루스", EggGrade.LEGENDARY),
                onClick = {},
                modifier = cardModifier,
            )
            DexCard(
                card = DexCardUi.Locked("spinosaurus", 28),
                onClick = {},
                modifier = cardModifier,
            )
        }
    }
}
