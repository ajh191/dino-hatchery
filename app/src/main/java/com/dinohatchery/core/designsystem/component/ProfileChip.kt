package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ProfileDino

/** 테스트에서 상단 바 계정 프로필을 찾을 때 쓰는 태그. */
const val PROFILE_BUTTON_TAG = "profile_button"

/**
 * 상단 바 맨 왼쪽의 계정 프로필 (FN-SYS-005): 동그란 공룡 얼굴 + 이름. 누르면 [onClick](프로필 화면, FN-SYS-006).
 * - Google 계정 사진은 내려받지도 보여 주지도 않는다(명세 9절). 그림은 아이가 고른 공룡([dino])의 도트 얼굴.
 * - 이름은 한 줄이고, 자리가 모자라거나 [NameMaxWidth] 보다 길면 끝을 "…" 로 줄인다. 터치 영역은 56dp 이상.
 * - 접근성: 줄어든 글자 대신 "계정: (전체 이름)" 을 읽는다. 게스트는 "계정: 게스트".
 */
@Composable
fun ProfileChip(
    profile: AccountProfile,
    dino: ProfileDino,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = accountProfileName(profile)
    val spokenName = if (profile == AccountProfile.Guest) stringResource(R.string.profile_guest_spoken) else name
    val description = stringResource(R.string.cd_profile, spokenName)
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                onClickLabel = stringResource(R.string.cd_profile_open),
                role = Role.Button,
                onClick = withUiSound(SoundKey.UI_TAP, onClick),
            )
            .semantics { contentDescription = description }
            .testTag(PROFILE_BUTTON_TAG)
            .defaultMinSize(minWidth = DinoDimens.MinTouchTarget, minHeight = DinoDimens.MinTouchTarget)
            .padding(end = DinoDimens.SpaceXS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FaceNameGap),
    ) {
        DinoProfileImage(speciesId = dino.speciesId, grade = dino.grade, size = FaceSize)
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = NameMaxWidth)
                .clearAndSetSemantics {}, // 버튼의 "계정: …" 이 대신 읽힌다
        )
    }
}

/** 화면에 보일 계정 이름: 게스트 = "Guest", Google = 표시 이름(없으면 "공룡 친구"). 상단 바와 프로필 화면이 함께 쓴다. */
@Composable
fun accountProfileName(profile: AccountProfile): String = when (profile) {
    AccountProfile.Guest -> stringResource(R.string.profile_guest)
    is AccountProfile.Google -> profile.displayName ?: stringResource(R.string.profile_no_name)
}

private val FaceSize = 44.dp
private val FaceNameGap = 6.dp

/** 자리가 모자라도 이름에 남겨 두는 폭. 보통 글자 크기에서 "Guest" 가 다 들어간다 → "…" 만 남지 않는다. */
private val NameMinWidth = 48.dp

/** 상단 바가 프로필에 꼭 남겨 두는 폭(얼굴 + 이름 [NameMinWidth]). 터치 영역 56dp 보다 넓다. */
internal val ProfileChipMinWidth = FaceSize + FaceNameGap + NameMinWidth + DinoDimens.SpaceXS

/** 넓은 화면에서도 이름이 이보다 길어지지 않는다. 좁은 화면에서는 재화바를 뺀 나머지 폭만 쓴다. */
private val NameMaxWidth = 120.dp

@Preview(showBackground = true)
@Composable
private fun ProfileChipPreview() {
    DinoTheme {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            ProfileChip(AccountProfile.Guest, ProfileDino.DEFAULT, onClick = {})
            ProfileChip(
                profile = AccountProfile.Google(stringResource(R.string.preview_display_name)),
                dino = ProfileDino("triceratops", EggGrade.RARE),
                onClick = {},
            )
            ProfileChip(
                profile = AccountProfile.Google(stringResource(R.string.preview_display_name_long)),
                dino = ProfileDino("tyrannosaurus", EggGrade.LEGENDARY),
                onClick = {},
            )
            ProfileChip(AccountProfile.Google(displayName = null), ProfileDino.DEFAULT, onClick = {})
        }
    }
}
