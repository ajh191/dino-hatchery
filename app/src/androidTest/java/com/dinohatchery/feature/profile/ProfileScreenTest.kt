package com.dinohatchery.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.domain.logic.ProfileRules
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.feature.nickname.NicknameTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** D-317: 프로필은 뒤로 가기 상단 바가 있는 전체 화면이다. D-318: Google 사용자는 여기서 닉네임을 정한다. */
@RunWith(AndroidJUnit4::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var uiState by mutableStateOf(ProfileUiState(account = AccountProfile.Guest))
    private var backClicks = 0
    private var manageClicks = 0
    private val events = mutableListOf<ProfileUiEvent>()

    private fun str(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun loadedState(): ProfileUiState {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val catalog = assets.open("dinosaurs.json").bufferedReader().use { DinosaurCatalogParser.parse(it.readText()) }
        val owned = listOf(OwnedDinosaur(GameConfig.Profile.DEFAULT_SPECIES_ID, count = 1, firstObtainedAt = 0))
        return uiState.copy(roster = ProfileRules.roster(Dex.of(catalog, owned), savedId = null, affections = emptyMap()))
    }

    private fun setScreen() {
        composeRule.setContent {
            DinoTheme {
                ProfileScreenContent(
                    uiState = uiState,
                    onEvent = { events += it },
                    onBackClick = { backClicks++ },
                    onManageAccount = { manageClicks++ },
                )
            }
        }
    }

    @Test
    fun 목록을_불러오기_전에는_상단_바만_있고_불러오면_격자가_보인다() {
        setScreen()
        composeRule.onNodeWithText(str(R.string.screen_profile)).assertIsDisplayed()
        composeRule.onNodeWithTag(ProfileTags.GRID).assertDoesNotExist()

        uiState = loadedState()
        composeRule.onNodeWithTag(ProfileTags.GRID).assertIsDisplayed()
        composeRule.onNodeWithTag(ProfileTags.MANAGE_ACCOUNT).assertIsDisplayed()
    }

    @Test
    fun 뒤로_가기와_계정_관리를_누르면_알린다() {
        uiState = loadedState()
        setScreen()

        composeRule.onNodeWithTag(ProfileTags.MANAGE_ACCOUNT).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()

        assertEquals(1, manageClicks)
        assertEquals(1, backClicks)
    }

    @Test
    fun 게스트는_닉네임_버튼이_없다() {
        uiState = loadedState()
        setScreen()
        composeRule.onNodeWithTag(ProfileTags.EDIT_NICKNAME).assertDoesNotExist()
    }

    @Test
    fun Google_사용자는_닉네임_버튼을_눌러_팝업에서_정한다() {
        uiState = loadedState().copy(account = AccountProfile.Google("공룡 박사"), canEditNickname = true)
        setScreen()

        composeRule.onNodeWithTag(ProfileTags.EDIT_NICKNAME)
            .assertTextEquals(str(R.string.action_set_nickname))
            .performClick()
        assertEquals(listOf<ProfileUiEvent>(ProfileUiEvent.EditNicknameClicked), events)

        uiState = uiState.copy(nicknameEdit = NicknameEdit(current = null))
        composeRule.onNodeWithTag(NicknameTags.INPUT).performTextInput("티라노대장")
        composeRule.onNodeWithText(str(R.string.nickname_confirm)).performScrollTo().performClick()
        assertEquals(ProfileUiEvent.NicknameConfirmed("티라노대장"), events.last())

        // 닉네임이 있으면 [닉네임 바꾸기].
        uiState = uiState.copy(nickname = "티라노대장", nicknameEdit = null)
        composeRule.onNodeWithTag(NicknameTags.INPUT).assertDoesNotExist()
        composeRule.onNodeWithTag(ProfileTags.EDIT_NICKNAME).assertTextEquals(str(R.string.action_change_nickname))
    }
}
