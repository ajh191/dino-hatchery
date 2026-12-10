package com.dinohatchery.feature.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.AffectionHeartBadge
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.DinoProfileImage
import com.dinohatchery.core.designsystem.component.DinoSecondaryButton
import com.dinohatchery.core.designsystem.component.accountProfileName
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.LocalUiSound
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.ProfileChoice
import com.dinohatchery.domain.model.ProfileRoster
import com.dinohatchery.feature.nickname.NicknameDialog
import kotlinx.serialization.Serializable

/**
 * "프로필" 화면(FN-SYS-006). 상단 바 프로필을 누르면 열린다.
 * 결정(D-317): 바텀시트 팝업이 아니라 탭 밖 전체 화면이다(하단 탭 없음, 뒤로 가기 상단 바, D-008).
 */
@Serializable
data object ProfileRoute

/** 상단 바 프로필을 연타해도 화면이 두 겹 쌓이지 않는다. */
fun NavController.navigateToProfile() {
    navigate(ProfileRoute) { launchSingleTop = true }
}

/**
 * @param onManageAccount [계정 관리] → 설정 5.2. 프로필 화면 위에 쌓여서, 설정에서 뒤로 가면 프로필로 돌아온다.
 *   null 이면 [계정 관리] 를 그리지 않는다(게스트 빌드에는 계정 관리가 없다, D-320).
 */
fun NavGraphBuilder.profileScreen(onBackClick: () -> Unit, onManageAccount: (() -> Unit)?) {
    composable<ProfileRoute> { ProfileScreen(onBackClick = onBackClick, onManageAccount = onManageAccount) }
}

/** 테스트에서 프로필 화면의 부분을 찾을 때 쓰는 태그. */
object ProfileTags {
    const val MANAGE_ACCOUNT = "profile_manage_account"
    const val EDIT_NICKNAME = "profile_edit_nickname"
    const val PROGRESS = "profile_progress"
    const val HINT = "profile_hint"
    const val GRID = "profile_grid"

    fun dino(speciesId: String) = "profile_dino_$speciesId"
}

/** 공룡을 고르면 바로 저장되어 상단 바가 바뀌고, 화면은 그대로 둔다. 뒤로 가기는 저장 없이 돌아가기만 한다. */
@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    onManageAccount: (() -> Unit)?,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // [계정 관리] 로 설정에 갔다가 돌아왔을 때 "알을 부화시키면…" 안내가 남아 있지 않게 한다.
    DisposableEffect(viewModel) {
        onDispose { viewModel.onEvent(ProfileUiEvent.Closed) }
    }
    ProfileScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onManageAccount = onManageAccount,
    )
}

/** 상태만 받는 화면(UI 테스트·미리보기용으로 나눔). 목록([ProfileUiState.roster])을 불러오기 전에는 상단 바만 그린다. */
@Composable
fun ProfileScreenContent(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    onBackClick: () -> Unit,
    onManageAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DinoBackTopBar(title = stringResource(R.string.screen_profile), onBackClick = onBackClick) },
    ) { padding ->
        ProfileContent(
            uiState = uiState,
            onEvent = onEvent,
            onManageAccount = onManageAccount,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(top = DinoDimens.SpaceS),
        )
    }
    uiState.nicknameEdit?.let { edit ->
        NicknameDialog(
            current = edit.current,
            saveFailed = edit.saveFailed,
            dismissText = stringResource(R.string.action_cancel),
            onConfirm = { onEvent(ProfileUiEvent.NicknameConfirmed(it)) },
            onDismiss = { onEvent(ProfileUiEvent.NicknameDismissed) },
        )
    }
}

/** 위쪽(지금 프로필·[계정 관리]·모은 공룡·안내)은 그대로 있고, 아래 얼굴 격자만 스크롤된다 → 고른 얼굴이 늘 보인다. */
@Composable
fun ProfileContent(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    onManageAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val roster = uiState.roster ?: return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DinoDimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        ProfileHeader(
            uiState = uiState,
            current = roster.current,
            onEditNickname = { onEvent(ProfileUiEvent.EditNicknameClicked) },
            onManageAccount = onManageAccount,
        )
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
            contentPadding = PaddingValues(bottom = DinoDimens.SpaceL),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .selectableGroup()
                .testTag(ProfileTags.GRID),
        ) {
            items(roster.choices, key = { it.species.id }) { choice ->
                DinoCell(choice = choice, onClick = { onEvent(ProfileUiEvent.DinoClicked(choice.species.id)) })
            }
        }
    }
}

/**
 * 지금 프로필 얼굴 옆에 이름 + [계정 관리]. Google 로그인이면 그 아래에 [닉네임 정하기/바꾸기] 를 화면 폭으로 둔다(D-318).
 * 닉네임 버튼까지 얼굴 옆에 두면 글자 1.5배에서 "닉네임 정하/기" 처럼 낱말 중간에서 줄이 바뀐다.
 */
@Composable
private fun ProfileHeader(
    uiState: ProfileUiState,
    current: DinosaurSpecies?,
    onEditNickname: () -> Unit,
    onManageAccount: (() -> Unit)?,
) {
    val account = uiState.account
    Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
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
                if (onManageAccount != null) {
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
        if (uiState.canEditNickname) {
            DinoSecondaryButton(
                text = stringResource(
                    if (uiState.nickname == null) R.string.action_set_nickname else R.string.action_change_nickname,
                ),
                onClick = onEditNickname,
                iconRes = R.drawable.ic_edit,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ProfileTags.EDIT_NICKNAME),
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
private fun ProfileScreenPreview() {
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
        ProfileScreenContent(
            uiState = ProfileUiState(
                account = AccountProfile.Google(stringResource(R.string.preview_display_name_long)),
                roster = ProfileRoster(
                    current = owned[1],
                    choices = choices,
                    progress = CollectionProgress(discovered = owned.size, total = choices.size),
                ),
                showLockedHint = true,
                canEditNickname = true,
            ),
            onEvent = {},
            onBackClick = {},
            onManageAccount = {},
        )
    }
}
