package com.dinohatchery.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** D-317: 프로필은 뒤로 가기 상단 바가 있는 전체 화면이다. */
@RunWith(AndroidJUnit4::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var uiState by mutableStateOf(ProfileUiState(account = AccountProfile.Guest))
    private var backClicks = 0
    private var manageClicks = 0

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
                    onEvent = {},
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
}
