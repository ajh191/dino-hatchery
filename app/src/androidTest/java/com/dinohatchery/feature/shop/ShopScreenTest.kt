package com.dinohatchery.feature.shop

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.feature.shop.component.priceButtonTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** FN-SHOP-001 화면: 알 상자 3종 가격 버튼, 확률 공개, 구매 완료·재화 부족 팝업의 버튼. 가짜 UiState 로 그린다. */
@RunWith(AndroidJUnit4::class)
class ShopScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun str(@StringRes id: Int, vararg args: Any) = context.getString(id, *args)

    private val events = mutableListOf<ShopUiEvent>()
    private var goMiniGameCount = 0
    private var uiState by mutableStateOf(ShopUiState(wallet = Wallet(gold = 1_000, diamond = 50)))

    private fun setContent() {
        composeRule.setContent {
            DinoTheme {
                ShopContent(
                    uiState = uiState,
                    segment = ShopSegment.SHOP,
                    onSegmentSelected = {},
                    onEvent = { events += it },
                    onGoMiniGame = { goMiniGameCount++ },
                )
            }
        }
    }

    private fun scrollTo(tag: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
    }

    @Test
    fun 알_상자_3종의_가격_버튼을_누르면_고른_재화로_사기_이벤트가_간다() {
        setContent()

        val buttons = listOf(
            EggGrade.COMMON to Currency.GOLD,
            EggGrade.RARE to Currency.GOLD,
            EggGrade.RARE to Currency.DIAMOND,
            EggGrade.LEGENDARY to Currency.DIAMOND,
        )
        buttons.forEach { (grade, currency) ->
            val tag = priceButtonTag(grade, currency)
            scrollTo(tag)
            composeRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
        }

        assertEquals(buttons.map { (g, c) -> ShopUiEvent.BuyClicked(g, c) }, events)
    }

    @Test
    fun 확률_공개_목록은_모든_공룡과_같은_확률을_보여_준다() {
        uiState = uiState.copy(
            oddsSheetGrade = EggGrade.LEGENDARY,
            odds = mapOf(
                EggGrade.LEGENDARY to HatchOddsUi(
                    grade = EggGrade.LEGENDARY,
                    chancePercentEach = 20.0,
                    species = listOf("티라노사우루스", "스피노사우루스", "기가노토사우루스", "아르헨티노사우루스", "브라키오사우루스")
                        .mapIndexed { i, name -> OddsSpeciesUi("id$i", name, "dino_tyrannosaurus", owned = i == 0) },
                    duplicateRefund = Reward.Diamond(20),
                ),
            ),
        )
        setContent()

        composeRule.onNodeWithText(str(R.string.odds_title, str(R.string.egg_grade_legendary))).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.odds_summary, "5", "20")).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.odds_refund_diamond, "20")).assertIsDisplayed()
        // 행은 한 문장(이름 + 확률 + 모음 여부)으로 합쳐 읽힌다.
        composeRule.onNode(hasContentDescription(str(R.string.cd_odds_row_owned, "티라노사우루스", "20"))).assertExists()
        listOf("스피노사우루스", "기가노토사우루스", "아르헨티노사우루스", "브라키오사우루스").forEach { name ->
            composeRule.onNode(hasContentDescription(str(R.string.cd_odds_row_new, name, "20"))).assertExists()
        }
    }

    @Test
    fun 부화대가_비어_있으면_구매_완료_팝업에_부화대에_올리기가_보인다() {
        val egg = Egg(eggId = 9, grade = EggGrade.RARE, colorVariant = 1, source = EggSource.SHOP, acquiredAt = 0)
        uiState = uiState.copy(dialog = ShopDialog.Purchased(egg), isIncubatorEmpty = true)
        setContent()

        composeRule.onNodeWithText(str(R.string.shop_purchased_title, str(R.string.egg_grade_rare))).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_place_on_incubator)).performClick()
        assertEquals(listOf<ShopUiEvent>(ShopUiEvent.PlaceOnIncubator), events)
    }

    @Test
    fun 부화대에_알이_있으면_바로가기_없이_확인만_있다() {
        val egg = Egg(eggId = 9, grade = EggGrade.COMMON, colorVariant = 0, source = EggSource.SHOP, acquiredAt = 0)
        uiState = uiState.copy(dialog = ShopDialog.Purchased(egg), isIncubatorEmpty = false)
        setContent()

        composeRule.onNodeWithText(str(R.string.shop_purchased_busy_message)).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText(str(R.string.action_place_on_incubator)).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText(str(R.string.action_ok)).performClick()
        assertEquals(listOf<ShopUiEvent>(ShopUiEvent.DismissDialog), events)
    }

    @Test
    fun 골드가_모자라면_미니게임_하러_가기를_누를_수_있다() {
        uiState = uiState.copy(dialog = ShopDialog.NotEnough(CurrencyAmount(Currency.GOLD, 3_000), shortfall = 2_000))
        setContent()

        composeRule.onNodeWithText(str(R.string.shop_not_enough_gold_title)).assertIsDisplayed()
        composeRule.onNode(hasText(str(R.string.shop_not_enough_gold_message, "2,000"))).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_go_minigame)).performClick()
        assertEquals(1, goMiniGameCount)
    }
}
