package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.dino.DinoFaceImage
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.withUiSound
import com.dinohatchery.domain.model.AccountProfile

/** 테스트에서 상단 바 계정 프로필을 찾을 때 쓰는 태그. */
const val PROFILE_BUTTON_TAG = "profile_button"

/**
 * 상단 바 맨 왼쪽의 계정 프로필 (FN-SYS-005): 동그란 공룡 얼굴 + 이름. 누르면 [onClick].
 * - Google 계정 사진은 내려받지도 보여 주지도 않는다(명세 9절). 그림은 늘 기본 캐릭터(벨로키랍토르)의 도트 얼굴.
 * - 이름은 한 줄이고, 자리가 모자라거나 [NameMaxWidth] 보다 길면 끝을 "…" 로 줄인다. 터치 영역은 56dp 이상.
 * - 접근성: 줄어든 글자 대신 "계정: (전체 이름)" 을 읽는다. 게스트는 "계정: 게스트".
 */
@Composable
fun ProfileChip(
    profile: AccountProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name: String
    val spokenName: String
    when (profile) {
        AccountProfile.Guest -> {
            name = stringResource(R.string.profile_guest)
            spokenName = stringResource(R.string.profile_guest_spoken)
        }
        is AccountProfile.Google -> {
            name = profile.displayName ?: stringResource(R.string.profile_no_name)
            spokenName = name
        }
    }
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
        DinoFaceImage(
            speciesId = GameConfig.Character.DEFAULT_SPECIES_ID,
            modifier = Modifier
                .size(FaceSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                // 테두리를 얼굴 위에 그려야 해서 drawBehind(얼굴)보다 바깥에 둔다(border 는 안쪽 내용을 그린 뒤 그린다).
                .border(FaceBorder, MaterialTheme.colorScheme.outline, CircleShape),
        )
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

private val FaceSize = 44.dp
private val FaceBorder = 2.dp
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
            ProfileChip(profile = AccountProfile.Guest, onClick = {})
            ProfileChip(profile = AccountProfile.Google(stringResource(R.string.preview_display_name)), onClick = {})
            ProfileChip(profile = AccountProfile.Google(stringResource(R.string.preview_display_name_long)), onClick = {})
            ProfileChip(profile = AccountProfile.Google(displayName = null), onClick = {})
        }
    }
}
