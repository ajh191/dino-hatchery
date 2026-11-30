package com.dinohatchery.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.ProfileDino
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** FN-SYS-005: 상단 바 순서와, 좁은 화면·큰 재화·큰 글자에서도 겹치지 않는지 실제 좌표로 확인한다. */
@RunWith(AndroidJUnit4::class)
class DinoMainTopBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private data class Case(val widthDp: Int, val fontScale: Float, val profile: AccountProfile)

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val longName = "공룡을 아주아주 좋아하는 친구 Dinosaur Lover"

    private var case by mutableStateOf(Case(360, 1f, AccountProfile.Guest))
    private var profileClicks = 0

    private fun setTopBar() {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, case.fontScale)) {
                DinoTheme {
                    Box(modifier = Modifier.requiredWidth(case.widthDp.dp)) {
                        DinoMainTopBar(
                            profile = case.profile,
                            profileDino = ProfileDino.DEFAULT,
                            gold = GOLD,
                            diamond = DIAMOND,
                            onProfileClick = { profileClicks++ },
                            onSettingsClick = {},
                            hasMissionReward = true,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun 프로필_재화바_미션_설정_순서이고_서로_겹치지_않는다() {
        setTopBar()
        for (width in listOf(320, 360, 411)) {
            for (fontScale in listOf(1f, 1.3f, 2f)) {
                for (profile in listOf(
                    AccountProfile.Guest,
                    AccountProfile.Google(displayName = null),
                    AccountProfile.Google(longName),
                )) {
                    case = Case(width, fontScale, profile)
                    composeRule.waitForIdle()

                    val profileBounds = composeRule.onNodeWithTag(PROFILE_BUTTON_TAG).getUnclippedBoundsInRoot()
                    val currency = composeRule.onNodeWithTag(CURRENCY_BAR_TAG).getUnclippedBoundsInRoot()
                    val gold = composeRule.onNodeWithContentDescription(
                        context.getString(R.string.currency_gold_amount, formatAmount(GOLD)),
                    ).getUnclippedBoundsInRoot()
                    val mission = composeRule.onNodeWithTag(MISSION_BUTTON_TAG).getUnclippedBoundsInRoot()
                    val settings = composeRule.onNodeWithContentDescription(context.getString(R.string.cd_settings))
                        .getUnclippedBoundsInRoot()

                    val message = "$case profile=$profileBounds currency=$currency gold=$gold mission=$mission"
                    assertTrue(message, profileBounds.right <= currency.left)
                    assertTrue(message, gold.right <= currency.right + Tolerance)
                    assertTrue(message, currency.right <= mission.left)
                    assertTrue(message, mission.right <= settings.left + Tolerance)
                    // 이름이 아무리 길거나 글자가 커도 프로필은 손가락으로 누를 수 있는 크기(56dp)다.
                    composeRule.onNodeWithTag(PROFILE_BUTTON_TAG)
                        .assertWidthIsAtLeast(DinoDimens.MinTouchTarget)
                        .assertHeightIsAtLeast(DinoDimens.MinTouchTarget)
                    // 긴 이름도 "…" 만 남지 않게 얼굴 + 이름 최소 폭을 남겨 둔다.
                    if (profile == AccountProfile.Google(longName)) {
                        val width = profileBounds.right - profileBounds.left
                        assertTrue(message, width >= ProfileChipMinWidth - Tolerance)
                    }
                }
            }
        }
    }

    @Test
    fun 계정을_읽어_주고_누르면_onProfileClick_이_불린다() {
        setTopBar()
        composeRule.onNodeWithContentDescription("계정: 게스트").assertHasClickAction().performClick()
        assertEquals(1, profileClicks)

        // 계정이 바뀌면 바로 바뀐다. 화면에서 줄어든 이름도 끝까지 읽어 준다.
        case = case.copy(profile = AccountProfile.Google(longName))
        composeRule.onNodeWithContentDescription("계정: $longName").assertExists()

        case = case.copy(profile = AccountProfile.Google(displayName = null))
        composeRule.onNodeWithContentDescription("계정: 공룡 친구").assertExists()

        case = case.copy(profile = AccountProfile.Guest)
        composeRule.onNodeWithContentDescription("계정: 게스트").assertExists()
    }

    private companion object {
        const val GOLD = 9_999_999L
        const val DIAMOND = 99_999L

        /** dp ↔ px 반올림 오차. */
        val Tolerance = 1.dp
    }
}
