package com.dinohatchery.feature.hatchery

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.component.PROFILE_BUTTON_TAG
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.feature.dex.DEX_GRID_TAG
import com.dinohatchery.feature.dex.component.DEX_DETAIL_IMAGE_TAG
import com.dinohatchery.feature.dex.component.DEX_PROGRESS_TAG
import com.dinohatchery.feature.dex.component.dexCardTag
import com.dinohatchery.feature.hatchery.component.HATCH_USE_AS_PROFILE_TAG
import com.dinohatchery.feature.hatchery.component.REMAINING_TAPS_TAG
import com.dinohatchery.feature.hatchery.component.TAPPABLE_EGG_TAG
import com.dinohatchery.feature.profile.ProfileTags
import com.dinohatchery.testutil.StartAsGuestRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 실제 앱(실제 DB·실제 시계)으로 2단계 완료 기준을 확인한다.
 * 앱 데이터에 따라 결과가 달라지므로 `adb shell pm clear com.dinohatchery` 후 실행하는 것을 권장한다.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class HatcheryScreenTest {

    /** 시작 화면(0.0)을 건너뛰고 부화장에서 시작한다. */
    @get:Rule(order = 0)
    val startAsGuest = StartAsGuestRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(@StringRes id: Int) = composeRule.activity.getString(id)

    /** 부화대에 알이 있게 만든다. 비어 있으면 보유 알 하나를 올린다. 알이 하나도 없으면 테스트를 건너뛴다. */
    private fun ensureEggOnIncubator() {
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(TAPPABLE_EGG_TAG)).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasText(str(R.string.incubator_empty_title))).fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodes(hasTestTag(TAPPABLE_EGG_TAG)).fetchSemanticsNodes().isNotEmpty()) return

        val hasEggs = composeRule.onAllNodesWithText(str(R.string.action_next_egg)).fetchSemanticsNodes().isNotEmpty()
        assumeTrue("보유 알이 없어 건너뜀", hasEggs)
        composeRule.onNode(hasText(str(R.string.action_next_egg))).performClick()
        composeRule.onAllNodesWithText(str(R.string.action_place_egg))[0].performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(TAPPABLE_EGG_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** "남은 탭 1,234 / 10,000" → 1234 */
    private fun remainingTaps(): Int {
        val text = composeRule.onNodeWithTag(REMAINING_TAPS_TAG).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text)!!.joinToString { it.text }
        return text.substringBefore('/').filter(Char::isDigit).toInt()
    }

    /**
     * FN-MAIN-001 탭 제한(D-284: 최근 1초 20번). 멀티터치는 손가락마다 1번으로 세고 같은 제한을 받는다.
     * 안드로이드는 손가락을 한 번에 16개까지만 받아서, 15개로 [TOUCH_ROUNDS]번 눌러 제한을 넘긴다.
     */
    @Test
    fun 손가락_15개로_두_번_눌러도_1초_제한만큼만_차감된다() {
        val limit = GameConfig.TapLimit.MAX_TAPS_PER_WINDOW
        val touches = SIMULTANEOUS_TOUCHES * TOUCH_ROUNDS
        assertTrue("누르는 횟수($touches)가 제한($limit)보다 많아야 해요", touches > limit)
        ensureEggOnIncubator()
        val before = remainingTaps()
        assumeTrue("남은 탭이 $touches 미만이라 건너뜀", before >= touches)

        val startedAt = SystemClock.elapsedRealtime()
        composeRule.onNodeWithTag(TAPPABLE_EGG_TAG).performTouchInput {
            repeat(TOUCH_ROUNDS) {
                repeat(SIMULTANEOUS_TOUCHES) { pointer -> down(pointer, center) }
                repeat(SIMULTANEOUS_TOUCHES) { pointer -> up(pointer) }
            }
        }
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        composeRule.waitForIdle()

        // 기기가 느려 1초를 넘겼으면 앞의 탭이 창에서 빠져 더 받아들여질 수 있다 → 제한을 확인할 수 없다.
        assumeTrue("누르는 데 ${elapsed}ms 걸려 건너뜀", elapsed < GameConfig.TapLimit.WINDOW_MILLIS)
        assertEquals(before - limit * GameConfig.Egg.TAPS_PER_TOUCH, remainingTaps())
    }

    /**
     * 부화대의 일반 알을 끝까지 두드려 결과 팝업을 띄우고, 팝업에 보이는 공룡을 돌려준다.
     * 일반 알이 아니면(100탭 초과) 테스트를 건너뛴다.
     */
    private fun hatchCommonEgg(): DinosaurSpecies {
        ensureEggOnIncubator()
        val remaining = remainingTaps()
        assumeTrue("일반 알(100탭 이하)일 때만 실행", remaining <= COMMON_TAPS)

        // 초당 20번 제한보다 느리게 두드린다.
        repeat(remaining) {
            composeRule.onNodeWithTag(TAPPABLE_EGG_TAG).performClick()
            Thread.sleep(TAP_INTERVAL_MILLIS)
        }
        composeRule.waitUntil(HATCH_TIMEOUT) {
            composeRule.onAllNodesWithText(str(R.string.hatch_result_title)).fetchSemanticsNodes().isNotEmpty()
        }

        // 팝업에 보이는 공룡 이름으로 종을 찾는다.
        val catalog = composeRule.activity.assets.open("dinosaurs.json").bufferedReader().use {
            DinosaurCatalogParser.parse(it.readText())
        }
        return catalog.first { species ->
            composeRule.onAllNodesWithText(species.nameKo).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun 일반_알을_끝까지_두드리면_결과_팝업이_뜨고_도감에_등록된다() {
        val shown = hatchCommonEgg()

        // 앱 DB 에 등록됐는지 확인한다.
        val db = Room.databaseBuilder(composeRule.activity, DinoDatabase::class.java, DinoDatabase.NAME).build()
        try {
            val owned = runBlocking { db.ownedDinosaurDao().get(shown.id) }
            assertTrue("${shown.id} 가 도감에 없어요", owned != null && owned.count >= 1)
        } finally {
            db.close()
        }

        composeRule.onNode(hasText(str(R.string.action_ok))).performClick()
        composeRule.onAllNodes(hasText(str(R.string.incubator_empty_title))).fetchSemanticsNodes().let {
            assertTrue("부화 후 부화대가 비어야 해요", it.isNotEmpty())
        }
    }

    @Test
    fun 부화_결과에서_도감에서_보기를_누르면_그_공룡_상세가_열리고_뒤로_가면_도감_목록이다() {
        val hatched = hatchCommonEgg()

        composeRule.onNode(hasText(str(R.string.action_view_in_dex))).performClick()

        // 상세: 이름(한/영)과 공룡 그림이 보이고, 하단 탭은 없다.
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(DEX_DETAIL_IMAGE_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(hatched.nameKo).assertIsDisplayed()
        composeRule.onNodeWithText(hatched.nameEn).assertIsDisplayed()
        composeRule.onNodeWithTag(DEX_DETAIL_IMAGE_TAG).assertHasClickAction()
        dexTab().assertDoesNotExist()

        // 뒤로 가면 도감 목록: 도감 탭이 선택돼 있고 방금 태어난 공룡 카드는 이름이 보이는 컬러 카드다.
        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
        dexTab().assertIsSelected()
        composeRule.onNodeWithTag(DEX_PROGRESS_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(DEX_GRID_TAG).performScrollToKey(hatched.id)
        composeRule.onNodeWithTag(dexCardTag(hatched.id))
            .assert(hasContentDescription(hatched.nameKo, substring = true))
    }

    /** FN-SYS-006 완료 기준: 새로 부화 → [프로필로 쓰기] → 프로필 화면에서 고른 상태 → 앱(화면)을 다시 만들어도 그대로. */
    @Test
    fun 새로_부화한_공룡을_프로필로_쓰면_프로필_화면에_고른_상태로_보이고_다시_켜도_유지된다() {
        val hatched = hatchCommonEgg()
        val useAsProfile = composeRule.onAllNodes(hasTestTag(HATCH_USE_AS_PROFILE_TAG))
        assumeTrue("이미 있던 공룡이라 건너뜀", useAsProfile.fetchSemanticsNodes().isNotEmpty())

        composeRule.onNodeWithTag(HATCH_USE_AS_PROFILE_TAG).performScrollTo().performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodesWithText(str(R.string.hatch_profile_done)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText(str(R.string.action_ok))).performScrollTo().performClick()
        assertProfileIs(hatched)

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        // 프로필 화면은 다시 만들어도 열려 있다(내비게이션 백스택이 복원된다).
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(ProfileTags.GRID)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(ProfileTags.GRID).performScrollToKey(hatched.id)
        composeRule.onNodeWithTag(ProfileTags.dino(hatched.id)).assertIsSelected()
    }

    private fun assertProfileIs(species: DinosaurSpecies) {
        composeRule.onNodeWithTag(PROFILE_BUTTON_TAG).performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(ProfileTags.GRID)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(ProfileTags.GRID).performScrollToKey(species.id)
        composeRule.onNodeWithTag(ProfileTags.dino(species.id)).assertIsSelected()
    }

    private fun dexTab() = composeRule.onNode(hasText(str(R.string.tab_dex)) and isSelectable())

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
        const val HATCH_TIMEOUT = 10_000L
        const val SIMULTANEOUS_TOUCHES = 15
        const val TOUCH_ROUNDS = 2
        const val COMMON_TAPS = 100
        const val TAP_INTERVAL_MILLIS = 110L
    }
}
