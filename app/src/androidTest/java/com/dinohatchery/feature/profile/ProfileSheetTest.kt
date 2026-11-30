package com.dinohatchery.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.domain.logic.ProfileRules
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.OwnedDinosaur
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** D-316: 앱을 켜고 처음 열어도(공룡 목록이 늦게 와도) 프로필 팝업이 아래에서 올라온다. */
@RunWith(AndroidJUnit4::class)
class ProfileSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var uiState by mutableStateOf(ProfileUiState(account = AccountProfile.Guest))

    private fun loadedState(): ProfileUiState {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val catalog = assets.open("dinosaurs.json").bufferedReader().use { DinosaurCatalogParser.parse(it.readText()) }
        val owned = listOf(OwnedDinosaur(GameConfig.Profile.DEFAULT_SPECIES_ID, count = 1, firstObtainedAt = 0))
        return uiState.copy(roster = ProfileRules.roster(Dex.of(catalog, owned), savedId = null, affections = emptyMap()))
    }

    private fun progressTop(): Dp = composeRule.onNodeWithTag(ProfileTags.PROGRESS).getUnclippedBoundsInRoot().top

    @Test
    fun 목록이_늦게_와도_빈_시트를_띄우지_않고_도착하면_아래에서_올라온다() {
        composeRule.setContent {
            DinoTheme { ProfileSheet(uiState = uiState, onEvent = {}, onDismiss = {}, onManageAccount = {}) }
        }
        // 빈 시트가 먼저 떠서 다 올라와 버리면 목록이 왔을 때 애니메이션 없이 나타난다 → 목록 전에는 아무것도 띄우지 않는다.
        composeRule.mainClock.advanceTimeBy(LATE_MILLIS)
        composeRule.onNode(isDialog()).assertDoesNotExist()

        // 애니메이션을 한 프레임씩 본다.
        composeRule.mainClock.autoAdvance = false
        uiState = loadedState()
        val tops = mutableListOf<Dp>()
        repeat(FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            runCatching { progressTop() }.onSuccess { tops += it }
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val settled = progressTop()

        // 처음에는 다 올라온 자리보다 훨씬 아래에 있고, 중간 자리를 거쳐 올라온다.
        val message = "tops=$tops settled=$settled"
        assertTrue(message, tops.first() - settled > MIN_TRAVEL)
        val between = tops.filter { it < tops.first() - STEP && it > settled + STEP }.distinct()
        assertTrue(message, between.size >= MIN_STEPS)
    }

    private companion object {
        const val LATE_MILLIS = 2_000L
        const val FRAMES = 40
        const val MIN_STEPS = 3
        val MIN_TRAVEL = 300.dp
        val STEP = 8.dp
    }
}
