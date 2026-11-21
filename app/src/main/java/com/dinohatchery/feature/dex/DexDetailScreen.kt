package com.dinohatchery.feature.dex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoColors
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.GradeBadge
import com.dinohatchery.core.designsystem.component.PixelFrameDefaults
import com.dinohatchery.core.designsystem.descriptionRes
import com.dinohatchery.core.designsystem.dietText
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.lengthText
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.feature.dex.component.DexFactItem
import com.dinohatchery.feature.dex.component.DexInfoCard
import com.dinohatchery.feature.dex.component.DexAbilityCard
import com.dinohatchery.feature.dex.component.DexAbilityLockedCard
import com.dinohatchery.feature.dex.component.DexInfoRow
import com.dinohatchery.feature.dex.component.DinosaurStage

@Composable
fun DexDetailScreen(
    onBackClick: () -> Unit,
    viewModel: DexDetailViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DexDetailContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onImageTap = { viewModel.onEvent(DexDetailUiEvent.ImageTapped) },
        modifier = modifier,
    )
}

/** 2.2 공룡 상세 (전체 화면). 탭 밖 화면이라 자체 상단 바(뒤로 가기)를 가진다. */
@Composable
fun DexDetailContent(
    uiState: DexDetailUiState,
    onBackClick: () -> Unit,
    onImageTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { DinoBackTopBar(title = stringResource(R.string.screen_dex), onBackClick = onBackClick) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val contentModifier = Modifier
            .padding(padding)
            .consumeWindowInsets(padding)
            .fillMaxSize()
        when (uiState) {
            DexDetailUiState.Loading -> Box(contentModifier)
            DexDetailUiState.NotFound -> NotFoundMessage(contentModifier)
            is DexDetailUiState.Discovered -> DiscoveredDetail(uiState, onImageTap, contentModifier)
            is DexDetailUiState.Locked -> LockedDetail(uiState, contentModifier)
        }
    }
}

/** 2.2.1 + 2.2.2: 뛰는 그림(울음소리) → 번호·이름 → 등급·보유 수 → 생태 정보 → 재미있는 이야기 → 상상 색 안내. */
@Composable
private fun DiscoveredDetail(
    state: DexDetailUiState.Discovered,
    onImageTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val species = state.species
    DetailColumn(modifier) {
        DinosaurStage(
            speciesId = species.id,
            name = stringResource(R.string.cd_dinosaur_image, species.nameKo),
            frame = PixelFrameDefaults.grade(species.grade),
            background = DinoColors.gradeContainer(species.grade),
            isKorean = species.isKorean,
            onTap = onImageTap,
            modifier = Modifier.size(StageSize),
        )
        TapToRoarHint()
        NameBlock(number = state.number, name = species.nameKo, subName = species.nameEn)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            GradeBadge(grade = species.grade)
            OwnedCountChip(count = state.ownedCount)
        }
        DexInfoCard {
            DexInfoRow(
                iconRes = R.drawable.ic_info_period,
                label = stringResource(R.string.dex_label_period),
                value = species.periodDetail,
            )
            DexInfoRow(
                iconRes = species.diet.iconRes(),
                label = stringResource(R.string.dex_label_diet),
                value = dietText(species),
                description = stringResource(species.diet.descriptionRes()),
            )
            DexInfoRow(
                iconRes = R.drawable.ic_info_length,
                label = stringResource(R.string.dex_label_length),
                value = lengthText(species),
            )
            DexInfoRow(
                iconRes = R.drawable.ic_info_region,
                label = stringResource(R.string.dex_label_region),
                value = species.region,
            )
        }
        if (species.facts.isNotEmpty()) {
            DexInfoCard(title = stringResource(R.string.dex_facts_title), titleIconRes = R.drawable.ic_info_fact) {
                species.facts.forEach { DexFactItem(fact = it) }
            }
        }
        // 명세 12-2: 미니게임 능력 칸(능력 이름·설명·운석 보너스·왜 이런 능력일까?).
        state.ability?.let { DexAbilityCard(it) }
        ImaginedColorNotice()
    }
}

/** 명세 11-1: 화면 맨 아래 작은 글씨 "공룡의 진짜 색은 대부분 아직 몰라요…". */
@Composable
private fun ImaginedColorNotice() {
    Text(
        text = stringResource(R.string.dex_color_notice),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DEX_COLOR_NOTICE_TAG),
    )
}

/** 미획득 공룡: 실루엣 + "???" + 시대 힌트만. 나머지는 "부화시키면 알 수 있어요!" (2.2 ※). */
@Composable
private fun LockedDetail(
    state: DexDetailUiState.Locked,
    modifier: Modifier = Modifier,
) {
    val number = formatAmount(state.number.toLong())
    DetailColumn(modifier) {
        DinosaurStage(
            speciesId = state.speciesId,
            name = null,
            frame = PixelFrameDefaults.plain(MaterialTheme.colorScheme.outline),
            background = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(StageSize),
        )
        val lockedDescription = stringResource(R.string.cd_dex_card_locked, number)
        NameBlock(
            number = state.number,
            name = stringResource(R.string.dex_unknown_name),
            // "???" 를 "물음표 물음표…" 로 읽지 않게 한다.
            modifier = Modifier.clearAndSetSemantics { contentDescription = lockedDescription },
        )
        DexInfoCard(title = stringResource(R.string.dex_hint_title), titleIconRes = R.drawable.ic_info_fact) {
            DexInfoRow(
                iconRes = R.drawable.ic_info_period,
                label = stringResource(R.string.dex_label_period),
                value = state.periodDetail,
            )
        }
        DexAbilityLockedCard()
        LockedMessage()
    }
}

@Composable
private fun DetailColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
        content = content,
    )
}

@Composable
private fun TapToRoarHint() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sound),
            contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(DinoDimens.IconSmall),
        )
        Text(
            text = stringResource(R.string.dex_tap_to_roar),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun NameBlock(
    number: Int,
    name: String,
    modifier: Modifier = Modifier,
    subName: String? = null,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.dex_number, formatAmount(number.toLong())),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        if (subName != null) {
            Text(
                text = subName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnedCountChip(count: Int) {
    Text(
        text = stringResource(R.string.dex_owned_count, formatAmount(count.toLong())),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceXS),
    )
}

@Composable
private fun LockedMessage() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tab_hatchery),
                contentDescription = null, // 옆 글자가 같은 내용을 읽어 준다
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(DinoDimens.IconLarge),
            )
            Text(
                text = stringResource(R.string.dex_locked_message),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun NotFoundMessage(modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(DinoDimens.SpaceXL), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.dex_not_found),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}

private val StageSize = 220.dp

/** 테스트에서 상세 화면 맨 아래 상상 색 안내를 찾을 때 쓰는 태그. */
const val DEX_COLOR_NOTICE_TAG = "dex_color_notice"

// ─── 미리보기 (가짜 UiState) ───

private val PreviewSpinosaurus = DinosaurSpecies(
    id = "spinosaurus",
    nameKo = "스피노사우루스",
    nameEn = "Spinosaurus",
    grade = EggGrade.LEGENDARY,
    period = Period.CRETACEOUS,
    periodDetail = "후기 백악기",
    diet = Diet.CARNIVORE,
    dietNote = "주로 물고기",
    lengthM = 14.0,
    region = "모로코, 이집트",
    isKorean = false,
    facts = listOf("등에 커다란 돛이 있어요.", "물가에서 물고기를 잡아먹었을 것으로 추정돼요."),
    imageRes = "dino_spinosaurus",
    soundRes = "roar_spinosaurus",
)

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun DexDetailDiscoveredPreview() {
    DinoTheme {
        DexDetailContent(
            uiState = DexDetailUiState.Discovered(number = 28, species = PreviewSpinosaurus, ownedCount = 2),
            onBackClick = {},
            onImageTap = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun DexDetailLockedPreview() {
    DinoTheme {
        DexDetailContent(
            uiState = DexDetailUiState.Locked(number = 27, speciesId = "tyrannosaurus", periodDetail = "후기 백악기"),
            onBackClick = {},
            onImageTap = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun DexDetailNotFoundPreview() {
    DinoTheme {
        DexDetailContent(uiState = DexDetailUiState.NotFound, onBackClick = {}, onImageTap = {})
    }
}
