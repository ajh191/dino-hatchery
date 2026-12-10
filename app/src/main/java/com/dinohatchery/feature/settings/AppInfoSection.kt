package com.dinohatchery.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.BuildConfig
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme

/**
 * 5.3 앱 정보: 버전, 개인정보처리방침.
 *
 * 결정(D-240): 아이가 누르면 밖(브라우저·이메일 앱)으로 나가는 링크는 두지 않는다(가족 정책). 방침 주소는
 * 어른이 읽고 옮겨 적을 수 있게 글자로만 보여 준다. 실제 값은 출시 전에 strings.xml 의 app_info_privacy_value 에 넣는다.
 */
@Composable
fun AppInfoSection(versionName: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM)) {
        InfoCard(title = stringResource(R.string.app_info_version, versionName))
        InfoCard(
            title = stringResource(R.string.app_info_privacy_title),
            lines = listOf(
                // 게스트 빌드(D-320)에는 로그인·닉네임이 없으니 그 이야기를 빼고 안내한다.
                stringResource(if (BuildConfig.CLOUD_SAVE) R.string.app_info_privacy_body else R.string.app_info_privacy_body_guest),
                stringResource(R.string.app_info_privacy_link, stringResource(R.string.app_info_privacy_value)),
            ),
        )
    }
}

@Composable
private fun InfoCard(title: String, modifier: Modifier = Modifier, lines: List<String> = emptyList()) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CardBorder, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { line ->
                Text(text = line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private val CardBorder = 2.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AppInfoSectionPreview() {
    DinoTheme {
        AppInfoSection(versionName = "1.0", modifier = Modifier.padding(DinoDimens.SpaceL))
    }
}
