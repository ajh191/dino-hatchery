package com.dinohatchery.feature.minigame

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onRoot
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
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.feature.minigame.lobby.RUNNER_PLAY_TAG
import com.dinohatchery.feature.minigame.result.RUNNER_RESULT_TOTAL_TAG
import com.dinohatchery.feature.minigame.runner.component.RUNNER_CANVAS_TAG
import com.dinohatchery.feature.minigame.runner.component.RUNNER_JUMP_BUTTON_TAG
import com.dinohatchery.feature.minigame.runner.component.RUNNER_PAUSE_TAG
import com.dinohatchery.feature.minigame.runner.component.RUNNER_SLIDE_BUTTON_TAG
import com.dinohatchery.testutil.StartAsGuestRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 실제 앱(실제 DB·실제 프레임)으로 5단계 완료 기준을 확인한다.
 * 로비 → 공룡 러닝 → (아무것도 안 하면 첫 장애물에 부딪힘) → 결과 팝업의 골드 = 실제로 지갑에 들어온 골드.
 */
@RunWith(AndroidJUnit4::class)
class RunnerScreenTest {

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

    private fun openRunner() {
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).performClick()
        composeRule.onNodeWithTag(RUNNER_PLAY_TAG).performScrollTo().performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(RUNNER_CANVAS_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForResult() {
        composeRule.waitUntil(RUN_TIMEOUT) { exists(R.string.action_retry) }
    }

    /** 결과 팝업의 합계 칸 설명 "골드 47개" → 47. */
    private fun shownTotalGold(): Long {
        val description = composeRule.onNodeWithTag(RUNNER_RESULT_TOTAL_TAG).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)!!.single()
        return description.filter(Char::isDigit).toLong()
    }

    @Test
    fun 로비에서_시작하면_하단_탭_없는_게임_화면이_열린다() {
        openRunner()

        composeRule.onNodeWithText(str(R.string.runner_ready_start)).assertIsDisplayed()
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).assertDoesNotExist()
    }

    @Test
    fun 왼쪽에는_점프_버튼_오른쪽에는_슬라이딩_버튼이_있다() {
        openRunner()
        val screen = composeRule.onRoot().getBoundsInRoot()
        val jump = composeRule.onNodeWithTag(RUNNER_JUMP_BUTTON_TAG).assertIsDisplayed().getBoundsInRoot()
        val slide = composeRule.onNodeWithTag(RUNNER_SLIDE_BUTTON_TAG).assertIsDisplayed().getBoundsInRoot()
        val middle = (screen.left + screen.right) / 2

        assertTrue("점프 버튼은 왼쪽 절반", jump.right <= middle)
        assertTrue("슬라이딩 버튼은 오른쪽 절반", slide.left >= middle)
        assertTrue("버튼은 화면 아래쪽", jump.top > (screen.top + screen.bottom) / 2)
        composeRule.onNodeWithTag(RUNNER_JUMP_BUTTON_TAG).assertTextEquals(str(R.string.action_jump))
        composeRule.onNodeWithTag(RUNNER_SLIDE_BUTTON_TAG).assertTextEquals(str(R.string.action_slide))
    }

    @Test
    fun 슬라이딩_버튼을_눌러도_시작한다() {
        openRunner()
        composeRule.mainClock.autoAdvance = false // 달리기 시작 후 부딪힐 때까지 시계가 흐르지 않게

        composeRule.onNodeWithTag(RUNNER_SLIDE_BUTTON_TAG).performClick()
        composeRule.mainClock.advanceTimeBy(FRAME_MILLIS * 2)

        composeRule.onNodeWithText(str(R.string.runner_ready_start)).assertDoesNotExist()
        composeRule.onNodeWithTag(RUNNER_PAUSE_TAG).assertIsDisplayed() // 달리는 중에만 보인다
    }

    @Test
    fun 부딪혀서_끝나면_결과_팝업의_골드가_정확히_지갑에_들어온다() {
        openRunner()
        val goldBefore = goldInDb()

        composeRule.onNodeWithTag(RUNNER_JUMP_BUTTON_TAG).performClick() // 시작(아무 버튼이나)
        waitForResult()

        val shown = shownTotalGold()
        assertEquals("팝업에 보인 골드만큼 지갑이 늘어야 해요", goldBefore + shown, goldInDb())
        val best = withDb { it.miniGameRecordDao().getBestScore(MiniGameType.RUNNER) ?: 0L }
        assertTrue("최고 기록이 저장돼야 해요", best > 0)
    }

    @Test
    fun 일시정지에서_그만하기를_누르면_결과가_나오고_다시하기와_로비로가_된다() {
        openRunner()
        // 게임 루프는 매 프레임 다음 프레임을 요청해서 "한가해질 때까지" 기다리면 시계가 계속 흘러 부딪힐 때까지 달린다.
        // 달리는 동안에는 시계를 직접 움직인다.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(RUNNER_JUMP_BUTTON_TAG).performClick() // 시작(아무 버튼이나)
        composeRule.mainClock.advanceTimeBy(RUN_BEFORE_PAUSE_MILLIS) // 첫 장애물(약 3초) 전

        composeRule.onNodeWithTag(RUNNER_PAUSE_TAG).performClick()
        composeRule.mainClock.autoAdvance = true // 멈췄으니 다시 자동으로
        composeRule.onNodeWithText(str(R.string.runner_paused_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_quit)).performClick()
        waitForResult()

        composeRule.onNodeWithText(str(R.string.action_retry)).performClick()
        composeRule.onNodeWithText(str(R.string.runner_ready_start)).assertIsDisplayed()

        // 시작 전 뒤로 가기 = 로비로.
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).assertIsSelected()
        composeRule.onNodeWithText(str(R.string.minigame_runner_title)).assertIsDisplayed()
    }

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
        const val RUN_TIMEOUT = 15_000L
        const val RUN_BEFORE_PAUSE_MILLIS = 1_000L
        const val FRAME_MILLIS = 16L
    }
}
