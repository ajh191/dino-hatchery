package com.dinohatchery.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.BuildConfig
import com.dinohatchery.DinoHatcheryApp
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.component.PROFILE_BUTTON_TAG
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.feature.nickname.NicknameTags
import com.dinohatchery.feature.profile.ProfileTags
import com.dinohatchery.feature.settings.SettingsTags
import com.dinohatchery.feature.settings.account.AccountTags
import com.dinohatchery.feature.start.StartTags
import com.dinohatchery.testutil.StartAsGuestRule
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 1단계 완료 기준: 하단 탭 4개 전환 + 설정 아이콘으로 설정 화면 진입/복귀. */
@RunWith(AndroidJUnit4::class)
class DinoAppNavigationTest {

    /** 시작 화면(0.0)을 건너뛰고 부화장에서 시작한다. */
    @get:Rule(order = 0)
    val startAsGuest = StartAsGuestRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(@StringRes id: Int) = composeRule.activity.getString(id)

    /** 하단 탭만 찾는다(상점의 [상점] 세그먼트도 같은 글자의 선택 버튼이다). */
    private fun tab(@StringRes label: Int) =
        composeRule.onNode(hasText(str(label)) and isSelectable() and hasAnyAncestor(hasTestTag(BOTTOM_BAR_TAG)))

    private fun assertScreen(@StringRes title: Int) {
        composeRule.onAllNodesWithText(str(title))[0].assertIsDisplayed()
    }

    @Test
    fun 시작_탭은_부화장이다() {
        tab(R.string.tab_hatchery).assertIsSelected()
        assertScreen(R.string.screen_hatchery)
    }

    @Test
    fun 하단_탭_5개를_전환할_수_있다() {
        tab(R.string.tab_dex).performClick()
        tab(R.string.tab_dex).assertIsSelected()
        assertScreen(R.string.screen_dex)

        tab(R.string.tab_minigame).performClick()
        tab(R.string.tab_minigame).assertIsSelected()
        assertScreen(R.string.screen_minigame)

        // 결정(D-266): 탐험은 상점 안 세그먼트가 아니라 따로 탭.
        tab(R.string.tab_expedition).performClick()
        tab(R.string.tab_expedition).assertIsSelected()
        assertScreen(R.string.screen_expedition)

        tab(R.string.tab_shop).performClick()
        tab(R.string.tab_shop).assertIsSelected()
        assertScreen(R.string.screen_shop)

        tab(R.string.tab_hatchery).performClick()
        tab(R.string.tab_hatchery).assertIsSelected()
        assertScreen(R.string.screen_hatchery)
    }

    @Test
    fun 설정_아이콘으로_설정_화면에_들어갔다가_돌아온다() {
        tab(R.string.tab_dex).performClick()

        composeRule.onNodeWithContentDescription(str(R.string.cd_settings)).performClick()
        assertScreen(R.string.screen_settings)
        // 설정 화면에는 하단 탭이 없다.
        tab(R.string.tab_dex).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
        tab(R.string.tab_dex).assertIsSelected()
        assertScreen(R.string.screen_dex)
    }

    /** D-320: 게스트 빌드(v1)에는 프로필의 [계정 관리] 도, 설정 5.2 계정 관리도 없다. */
    @Test
    fun 게스트_빌드에는_계정_관리가_보이지_않는다() {
        assumeTrue("클라우드 빌드에는 계정 관리가 있다", !BuildConfig.CLOUD_SAVE)
        openProfile()
        composeRule.onNodeWithTag(ProfileTags.MANAGE_ACCOUNT).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.cd_settings)).performClick()
        assertScreen(R.string.screen_settings)
        composeRule.onNodeWithTag(SettingsTags.ACCOUNT_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.app_info_privacy_body_guest)).performScrollTo().assertIsDisplayed()
    }

    /** 상단 바 프로필 → "프로필" 화면(D-317: 탭 밖 전체 화면 → 하단 탭이 없다). */
    private fun openProfile() {
        composeRule.onNodeWithTag(PROFILE_BUTTON_TAG).performClick()
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithTag(ProfileTags.GRID).fetchSemanticsNodes().isNotEmpty()
        }
        assertScreen(R.string.screen_profile)
        composeRule.onNodeWithTag(BOTTOM_BAR_TAG).assertDoesNotExist()
    }

    /**
     * FN-SYS-006: 프로필 화면의 [계정 관리] 를 누르면 설정이 열리고 5.2 계정 관리가 바로 보인다.
     * 설정에서 뒤로 가면 프로필 화면, 한 번 더 뒤로 가면 원래 탭이다.
     */
    @Test
    fun 프로필_화면의_계정_관리를_누르면_계정_칸이_바로_보이고_뒤로_가면_프로필_그다음_원래_탭이다() {
        assumeTrue("게스트 빌드에는 계정 관리가 없다(D-320)", BuildConfig.CLOUD_SAVE)
        tab(R.string.tab_dex).performClick()

        composeRule.onNodeWithContentDescription("계정: 게스트").assertIsDisplayed()
        openProfile()
        composeRule.onNodeWithTag(ProfileTags.MANAGE_ACCOUNT).performClick()
        assertScreen(R.string.screen_settings)
        composeRule.onNodeWithTag(SettingsTags.ACCOUNT_TITLE).assertIsDisplayed()
        composeRule.onNodeWithTag(AccountTags.LINK_GOOGLE).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
        assertScreen(R.string.screen_profile)
        composeRule.onNodeWithTag(ProfileTags.GRID).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
        tab(R.string.tab_dex).assertIsSelected()
        composeRule.onNodeWithTag(PROFILE_BUTTON_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(ProfileTags.GRID).assertDoesNotExist()
    }

    /** FN-SYS-006: 보유한 공룡만 고를 수 있고, 미획득은 안내만 나온다. 화면은 그대로 있다. */
    @Test
    fun 프로필_화면에서_보유한_공룡은_고를_수_있고_미획득은_안내가_나온다() {
        openProfile()
        composeRule.onNodeWithTag(ProfileTags.HINT).assertTextEquals(str(R.string.profile_pick_hint))

        composeRule.onNodeWithTag(ProfileTags.GRID).performScrollToKey("velociraptor")
        composeRule.onNodeWithTag(ProfileTags.dino("velociraptor"))
            .assertContentDescriptionEquals("벨로키랍토르, 프로필로 고르기")
            .performClick()
            .assertIsSelected()

        val locked = composeRule.onAllNodesWithContentDescription(str(R.string.cd_dino_unmet))
        assumeTrue("미획득 공룡이 없어 건너뜀", locked.fetchSemanticsNodes().isNotEmpty())
        locked[0].performClick()
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(str(R.string.profile_locked_hint)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(ProfileTags.dino("velociraptor")).assertIsSelected()
        composeRule.onNodeWithTag(ProfileTags.GRID).assertIsDisplayed()
    }

    /**
     * FN-SYS-005 완료 기준: 게스트 → (설정에서) 계정 연결 → 돌아오면 Google 이름 → 로그아웃 → 다시 게스트.
     * Google 로그인 창은 자동으로 누를 수 없어서, 로그인·로그아웃이 끝날 때 앱이 하는 계정 저장(DataStore)만 똑같이 한다.
     * Firebase 에 로그인된 uid 와 달라서 클라우드에는 아무것도 올리지 않는다(SyncManager.upload).
     */
    @Test
    fun 상단_바_프로필은_계정_연결과_로그아웃을_바로_따라간다() {
        assumeTrue("게스트 빌드에는 계정 연결·로그아웃이 없다(D-320)", BuildConfig.CLOUD_SAVE)
        val auth =(composeRule.activity.application as DinoHatcheryApp).authRepository
        try {
            composeRule.onNodeWithContentDescription("계정: 게스트").assertIsDisplayed()

            openProfile()
            composeRule.onNodeWithTag(ProfileTags.MANAGE_ACCOUNT).performClick()
            composeRule.onNodeWithTag(AccountTags.LINK_GOOGLE).assertIsDisplayed()
            runBlocking { auth.saveGoogle(CloudUser(uid = "ui-test-uid", displayName = "공룡 박사"), cloudSavedAt = null) }
            composeRule.waitUntil(TIMEOUT_MILLIS) {
                composeRule.onAllNodesWithTag(AccountTags.SIGN_OUT).fetchSemanticsNodes().isNotEmpty()
            }
            // 설정 → 프로필 화면(이름이 바로 바뀐다) → 원래 탭.
            composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
            assertScreen(R.string.screen_profile)
            composeRule.onNodeWithText("공룡 박사").assertIsDisplayed()
            composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
            composeRule.onNodeWithContentDescription("계정: 공룡 박사").assertIsDisplayed()

            // D-314: 메인으로 돌아오면 닉네임을 묻는다. 잘못 쓰면 이유를 알려 주고, 정하면 상단 바에 닉네임이 보인다.
            composeRule.waitUntil(TIMEOUT_MILLIS) {
                composeRule.onAllNodesWithTag(NicknameTags.INPUT).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(NicknameTags.INPUT).performTextInput("a@b.com")
            composeRule.onNodeWithText(str(R.string.nickname_confirm)).performScrollTo().performClick()
            composeRule.onNodeWithText(str(R.string.nickname_bad_character)).assertExists()
            composeRule.onNodeWithTag(NicknameTags.INPUT).performTextReplacement("티라노대장")
            composeRule.onNodeWithText(str(R.string.nickname_confirm)).performScrollTo().performClick()
            composeRule.waitUntil(TIMEOUT_MILLIS) {
                composeRule.onAllNodesWithContentDescription("계정: 티라노대장").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(NicknameTags.INPUT).assertDoesNotExist()

            // 로그아웃 → 시작 화면(상단 바 없음) → 게스트로 시작.
            runBlocking { auth.clearAccount() }
            composeRule.waitUntil(TIMEOUT_MILLIS) {
                composeRule.onAllNodesWithTag(StartTags.GUEST).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(PROFILE_BUTTON_TAG).assertDoesNotExist()
            composeRule.onNodeWithTag(StartTags.GUEST).performClick()
            composeRule.waitUntil(TIMEOUT_MILLIS) {
                composeRule.onAllNodesWithTag(PROFILE_BUTTON_TAG).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("계정: 게스트").assertIsDisplayed()
        } finally {
            // 중간에 실패해도 가짜 계정이 남지 않게 한다.
            runBlocking { auth.saveGuest() }
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
