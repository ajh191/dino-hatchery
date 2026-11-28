package com.dinohatchery.feature.minigame

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.feature.minigame.lobby.METEOR_PLAY_TAG
import com.dinohatchery.feature.minigame.meteor.component.METEOR_DURABILITY_TAG
import com.dinohatchery.feature.minigame.meteor.component.METEOR_TAG
import com.dinohatchery.feature.minigame.meteor.component.METEOR_TIMER_TAG
import com.dinohatchery.feature.minigame.result.METEOR_RESULT_BASE_TAG
import com.dinohatchery.feature.minigame.result.METEOR_RESULT_BONUS_TAG
import com.dinohatchery.testutil.StartAsGuestRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 실제 앱(실제 DB·실제 시간)으로 FN-GAME-002 완료 기준을 확인한다.
 * 결과 팝업에 보인 보상(골드·부화 망치)이 실제로 지갑·아이템 테이블에 들어왔는지 본다.
 * 운석 시간은 실제 시계(elapsedRealtime)로 흐르므로 판마다 십몇 초씩 걸린다.
 */
@RunWith(AndroidJUnit4::class)
class MeteorScreenTest {

    /** 시작 화면(0.0)을 건너뛰고 부화장에서 시작한다. */
    @get:Rule(order = 0)
    val startAsGuest = StartAsGuestRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(@StringRes id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun exists(@StringRes id: Int) =
        composeRule.onAllNodes(hasText(str(id))).fetchSemanticsNodes().isNotEmpty()

    private fun <T> withDb(block: suspend (DinoDatabase) -> T): T {
        val db = Room.databaseBuilder(composeRule.activity, DinoDatabase::class.java, DinoDatabase.NAME).build()
        return try {
            runBlocking { block(db) }
        } finally {
            db.close()
        }
    }

    private fun goldInDb(): Long = withDb { it.walletDao().get()!!.gold }
    private fun hammersInDb(): Int = withDb { it.itemInventoryDao().get(ItemType.HATCH_HAMMER)?.count ?: 0 }

    private fun description(tag: String): String =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)!!.single()

    private fun openMeteor() {
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).performClick()
        composeRule.onNodeWithTag(METEOR_PLAY_TAG).performScrollTo().performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(METEOR_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForResult() {
        composeRule.waitUntil(RESULT_TIMEOUT) { exists(R.string.action_retry) }
    }

    @Test
    fun 로비에서_시작하면_하단_탭_없이_15초와_단단함_120으로_준비된다() {
        openMeteor()

        composeRule.onNodeWithText(str(R.string.meteor_ready_start)).assertIsDisplayed()
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).assertDoesNotExist()
        assertEquals(str(R.string.cd_meteor_time_left, "15"), description(METEOR_TIMER_TAG))
        assertEquals(str(R.string.cd_meteor_durability, "120", "120"), description(METEOR_DURABILITY_TAG))

        // 시작 전 뒤로 가기 = 로비로.
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).assertIsSelected()
    }

    @Test
    fun 시간이_다_되면_결과_팝업의_골드_30이_정확히_지갑에_들어온다() {
        openMeteor()
        val goldBefore = goldInDb()
        val hammersBefore = hammersInDb()

        composeRule.onNodeWithTag(METEOR_TAG).performClick() // 첫 탭 = 시작, 그 뒤로는 손대지 않는다
        waitForResult()

        composeRule.onNodeWithText(str(R.string.meteor_result_fail_title)).assertIsDisplayed()
        assertEquals(str(R.string.currency_gold_amount, "30"), description(METEOR_RESULT_BASE_TAG))
        assertEquals(goldBefore + 30, goldInDb())
        assertEquals(hammersBefore, hammersInDb())
    }

    @Test
    fun 부수면_결과_팝업에_보인_보상이_정확히_지갑과_아이템에_들어온다() {
        openMeteor()
        val goldBefore = goldInDb()
        val hammersBefore = hammersInDb()
        // 게임 루프(프레임)를 멈추고 0.11초마다 한 번씩(1초 20회 제한 아래) 두드린다.
        // 프레임이 없어도 탭마다 흐른 시간이 반영된다(한 번에 0.1초까지) → 120번째 탭은 약 11.9초 → 성공.
        composeRule.mainClock.autoAdvance = false
        repeat(TAPS_TO_BREAK) {
            composeRule.onNodeWithTag(METEOR_TAG).performClick()
            Thread.sleep(TAP_GAP_MILLIS)
        }
        composeRule.mainClock.autoAdvance = true
        waitForResult()

        val bonus = composeRule.onAllNodes(hasTestTag(METEOR_RESULT_BONUS_TAG)).fetchSemanticsNodes().isNotEmpty()
        assertEquals(str(R.string.currency_gold_amount, "200"), description(METEOR_RESULT_BASE_TAG))
        assertEquals(goldBefore + 200, goldInDb())
        assertEquals(hammersBefore + if (bonus) 1 else 0, hammersInDb())
        val best = withDb { it.miniGameRecordDao().getBestScore(MiniGameType.METEOR) ?: 0L }
        assertTrue("가장 빨리 부순 시간이 저장돼야 해요: $best", best in 1..15_000)
    }

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
        const val RESULT_TIMEOUT = 25_000L
        const val TAPS_TO_BREAK = 120
        const val TAP_GAP_MILLIS = 110L
    }
}
