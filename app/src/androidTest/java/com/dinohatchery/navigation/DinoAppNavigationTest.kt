package com.dinohatchery.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.testutil.StartAsGuestRule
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
}
