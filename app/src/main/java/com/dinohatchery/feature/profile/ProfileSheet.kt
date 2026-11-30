package com.dinohatchery.feature.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.AffectionHeartBadge
import com.dinohatchery.core.designsystem.component.DinoProfileImage
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.accountProfileName
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.LocalUiSound
import com.dinohatchery.core.sound.PlayOnAppear
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.ProfileChoice
import com.dinohatchery.domain.model.ProfileRoster

/** 테스트에서 프로필 팝업의 부분을 찾을 때 쓰는 태그. */
object ProfileTags {
    const val MANAGE_ACCOUNT = "profile_manage_account"
    const val PROGRESS = "profile_progress"
    const val HINT = "profile_hint"
    const val GRID = "profile_grid"

    fun dino(speciesId: String) = "profile_dino_$speciesId"
}

/**
 * "프로필" 팝업(바텀시트, FN-SYS-006). 상단 바 프로필을 누르면 열린다.
 * 공룡을 고르면 바로 저장되어 상단 바가 바뀌고, 시트는 열린 채로 둔다.
 *
 * 결정(D-316): 공룡 목록을 불러온 뒤에 시트를 띄운다. 빈 시트를 먼저 띄우면 낮은 높이로 다 올라온 뒤 목록이 도착했을 때
 * Material3 가 새 높이로 애니메이션 없이 옮겨서(updateAnchors → trySnapTo), 앱을 켜고 처음 열 때 아래에서 올라오지 않는다.
 */
@Composable
fun ProfileSheet(
    onDismiss: () -> Unit,
    onManageAccount: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) {
        onDispose { viewModel.onEvent(ProfileUiEvent.Closed) }
    }
    ProfileSheet(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onDismiss = onDismiss,
        onManageAccount = onManageAccount,
    )
}

/** 상태만 받는 시트(UI 테스트용으로 나눔). 목록([ProfileUiState.roster])이 없으면 아무것도 띄우지 않는다(D-316). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    onDismiss: () -> Unit,
    onManageAccount: () -> Unit,
) {
    if (uiState.roster == null) return
    PlayOnAppear(PopupSound.OPEN)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        ProfileContent(uiState = uiState, onEvent = onEvent, onManageAccount = onManageAccount)
    }
}

/** 위쪽(지금 프로필·[계정 관리]·모은 공룡·안내)은 그대로 있고, 아래 얼굴 격자만 스크롤된다 → 고른 얼굴이 늘 보인다. */
@Composable
fun ProfileContent(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    onManageAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val roster = uiState.roster ?: return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        ProfileHeader(account = uiState.account, current = roster.current, onManageAccount = onManageAccount)
        Text(
            text = stringResource(
                R.string.profile_progress,
                formatAmount(roster.progress.discovered.toLong()),
                formatAmount(roster.progress.total.toLong()),
            ),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .semantics { heading() }
                .testTag(ProfileTags.PROGRESS),
        )
        // 결정(D-311): 스낵바는 시트 뒤에 가려지므로 늘 있는 안내 줄의 글을 잠깐 바꾼다(격자가 밀리지 않는다).
        Text(
            text = stringResource(if (uiState.showLockedHint) R.string.profile_locked_hint else R.string.profile_pick_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = if (uiState.showLockedHint) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag(ProfileTags.HINT),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(bottom = DinoDimens.SpaceL)
                .selectableGroup()
                .testTag(ProfileTags.GRID),
        ) {
            items(roster.choices, key = { it.species.id }) { choice ->
                DinoCell(choice = choice, onClick = { onEvent(ProfileUiEvent.DinoClicked(choice.species.id)) })
            }
        }
    }
}

@Composable
private fun ProfileHeader(account: AccountProfile?, current: DinosaurSpecies?, onManageAccount: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceL),
    ) {
        if (current != null) {
            val description = stringResource(R.string.cd_dinosaur_image, current.nameKo)
            DinoProfileImage(
                speciesId = current.id,
                grade = current.grade,
                size = HeaderImageSize,
                modifier = Modifier.semantics {
                    contentDescription = description
                    role = Role.Image
                },
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            if (account != null) {
                Text(
                    text = accountProfileName(account),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DinoSecondaryButton(
                text = stringResource(R.string.profile_manage_account),
                onClick = onManageAccount,
                iconRes = R.drawable.ic_account,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ProfileTags.MANAGE_ACCOUNT),
            )
        }
    }
}

/** 공룡 얼굴 한 칸. 보유 = 고를 수 있음(지금 프로필은 체크, 하트 5 는 하트), 미획득 = 실루엣 + 자물쇠(누르면 안내). */
@Composable
private fun DinoCell(choice: ProfileChoice, onClick: () -> Unit) {
    val uiSound = LocalUiSound.current
    val species = choice.species
    val description = if (choice.isOwned) {
        stringResource(R.string.cd_profile_pick, species.nameKo)
    } else {
        stringResource(R.string.cd_dino_unmet)
    }
    val action = if (choice.isOwned) {
        Modifier.selectable(selected = choice.isCurrent, role = Role.RadioButton) {
            uiSound.play(SoundKey.UI_TAP)
            onClick()
        }
    } else {
        Modifier.clickable(role = Role.Button) {
            uiSound.play(SoundKey.UI_SOFT_ERROR)
            onClick()
        }
    }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .then(action)
                .semantics { contentDescription = description }
                .testTag(ProfileTags.dino(species.id)),
        ) {
            DinoProfileImage(
                speciesId = species.id,
                grade = species.grade,
                size = CellImageSize,
                locked = !choice.isOwned,
            )
        }
        // 표시는 장식이다(고름·미획득은 칸이 읽어 준다). 동그라미에 잘리지 않게 위에 겹쳐 그린다.
        Box(modifier = Modifier.size(CellImageSize)) {
            when {
                choice.isCurrent -> CellBadge(
                    iconRes = R.drawable.ic_check,
                    background = MaterialTheme.colorScheme.primary,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
                !choice.isOwned -> CellBadge(
                    iconRes = R.drawable.ic_lock,
                    background = MaterialTheme.colorScheme.surface,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
            if (choice.isBestFriend) {
                AffectionHeartBadge(
                    level = GameConfig.Affection.MAX_LEVEL,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }
}

@Composable
private fun CellBadge(
    @DrawableRes iconRes: Int,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(BadgeSize)
            .clip(CircleShape)
            .background(background),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(BadgeIconSize),
        )
    }
}

/** 명세: 얼굴 격자 4열. */
private const val GRID_COLUMNS = 4
private val HeaderImageSize = 96.dp
private val CellImageSize = 64.dp
private val BadgeSize = 22.dp
private val BadgeIconSize = 16.dp

private fun previewSpecies(id: String, name: String, grade: EggGrade) = DinosaurSpecies(
    id = id,
    nameKo = name,
    nameEn = id,
    grade = grade,
    period = Period.CRETACEOUS,
    periodDetail = "",
    diet = Diet.CARNIVORE,
    lengthM = 2.0,
    region = "",
    isKorean = false,
    facts = emptyList(),
    imageRes = "",
    soundRes = "",
)

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Preview(name = "글자 1.5배", showBackground = true, widthDp = 360, heightDp = 640, fontScale = 1.5f)
@Composable
private fun ProfileContentPreview() {
    val owned = listOf(
        previewSpecies("velociraptor", "벨로키랍토르", EggGrade.COMMON),
        previewSpecies("triceratops", "트리케라톱스", EggGrade.RARE),
        previewSpecies("tyrannosaurus", "티라노사우루스", EggGrade.LEGENDARY),
    )
    val locked = listOf("spinosaurus", "stegosaurus", "oviraptor", "gallimimus", "diplodocus")
        .map { previewSpecies(it, it, EggGrade.COMMON) }
    val choices = owned.map {
        ProfileChoice(it, isOwned = true, isCurrent = it == owned[1], isBestFriend = it == owned[0])
    } + locked.map { ProfileChoice(it, isOwned = false, isCurrent = false, isBestFriend = false) }
    DinoTheme {
        ProfileContent(
            uiState = ProfileUiState(
                account = AccountProfile.Google(stringResource(R.string.preview_display_name_long)),
                roster = ProfileRoster(
                    current = owned[1],
                    choices = choices,
                    progress = CollectionProgress(discovered = owned.size, total = choices.size),
                ),
                showLockedHint = true,
            ),
            onEvent = {},
            onManageAccount = {},
        )
    }
}
