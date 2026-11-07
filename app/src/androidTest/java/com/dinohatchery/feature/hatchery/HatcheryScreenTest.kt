package com.dinohatchery.feature.hatchery

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.feature.hatchery.component.REMAINING_TAPS_TAG
import com.dinohatchery.feature.hatchery.component.TAPPABLE_EGG_TAG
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

    @get:Rule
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

    @Test
    fun 손가락_15개가_동시에_닿아도_10번만_차감된다() {
        ensureEggOnIncubator()
        val before = remainingTaps()
        assumeTrue("남은 탭이 15 미만이라 건너뜀", before >= SIMULTANEOUS_TOUCHES)

        composeRule.onNodeWithTag(TAPPABLE_EGG_TAG).performTouchInput {
            repeat(SIMULTANEOUS_TOUCHES) { pointer -> down(pointer, center) }
            repeat(SIMULTANEOUS_TOUCHES) { pointer -> up(pointer) }
        }
        composeRule.waitForIdle()

        assertEquals(before - 10, remainingTaps())
    }

    @Test
    fun 일반_알을_끝까지_두드리면_결과_팝업이_뜨고_도감에_등록된다() {
        ensureEggOnIncubator()
        val remaining = remainingTaps()
        assumeTrue("일반 알(100탭 이하)일 때만 실행", remaining <= COMMON_TAPS)

        // 초당 10번 제한보다 조금 느리게 두드린다.
        repeat(remaining) {
            composeRule.onNodeWithTag(TAPPABLE_EGG_TAG).performClick()
            Thread.sleep(TAP_INTERVAL_MILLIS)
        }
        composeRule.waitUntil(HATCH_TIMEOUT) {
            composeRule.onAllNodesWithText(str(R.string.hatch_result_title)).fetchSemanticsNodes().isNotEmpty()
        }

        // 팝업에 보이는 공룡 이름으로 종을 찾고, 앱 DB 에 등록됐는지 확인한다.
        val catalog = composeRule.activity.assets.open("dinosaurs.json").bufferedReader().use {
            DinosaurCatalogParser.parse(it.readText())
        }
        val shown = catalog.first { species ->
            composeRule.onAllNodesWithText(species.nameKo).fetchSemanticsNodes().isNotEmpty()
        }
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

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
        const val HATCH_TIMEOUT = 10_000L
        const val SIMULTANEOUS_TOUCHES = 15
        const val COMMON_TAPS = 100
        const val TAP_INTERVAL_MILLIS = 110L
    }
}
