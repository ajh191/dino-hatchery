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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme

/** 테스트에서 결제·환불 안내를 찾을 때 쓰는 태그. */
const val APP_INFO_BILLING_TAG = "app_info_billing"

/**
 * 5.3 앱 정보: 버전, 개인정보처리방침, 결제·환불 안내 (명세 9절, FN-SHOP-004).
 *
 * 결정(D-240): 아이가 누르면 밖(브라우저·이메일 앱)으로 나가는 링크는 두지 않는다(가족 정책). 문의 주소·약관 주소는
 * 어른이 읽고 옮겨 적을 수 있게 글자로만 보여 준다. 실제 값은 출시 전에 strings.xml 의 app_info_*_value 에 넣는다.
 */
@Composable
fun AppInfoSection(versionName: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM)) {
        InfoCard(title = stringResource(R.string.app_info_version, versionName))
        InfoCard(
            title = stringResource(R.string.app_info_privacy_title),
            lines = listOf(
                stringResource(R.string.app_info_privacy_body),
                stringResource(R.string.app_info_privacy_link, stringResource(R.string.app_info_privacy_value)),
            ),
        )
        InfoCard(
            title = stringResource(R.string.app_info_billing_title),
            lines = listOf(
                stringResource(R.string.app_info_billing_body),
                stringResource(R.string.app_info_contact, stringResource(R.string.app_info_contact_value)),
                stringResource(R.string.app_info_terms, stringResource(R.string.app_info_terms_value)),
            ),
            modifier = Modifier.testTag(APP_INFO_BILLING_TAG),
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
