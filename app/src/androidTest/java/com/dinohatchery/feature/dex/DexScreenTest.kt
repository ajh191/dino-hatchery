package com.dinohatchery.feature.dex

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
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
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.feature.dex.component.DEX_DETAIL_IMAGE_TAG
import com.dinohatchery.feature.dex.component.DEX_FILTER_EMPTY_TAG
import com.dinohatchery.feature.dex.component.DEX_FILTER_RESULT_TAG
import com.dinohatchery.feature.dex.component.DEX_PROGRESS_TAG
import com.dinohatchery.feature.dex.component.DexFilterGroup
import com.dinohatchery.feature.dex.component.dexCardTag
import com.dinohatchery.feature.dex.component.dexFilterChipTag
import com.dinohatchery.testutil.StartAsGuestRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 실제 앱(실제 DB)으로 도감 화면을 확인한다 (FN-DOCK-001·002).
 * 시작 공룡 벨로키랍토르는 항상 보유 중이므로 "보유" 쪽 검사에 쓰고, 미보유 공룡은 DB 를 보고 고른다.
 */
@RunWith(AndroidJUnit4::class)
class DexScreenTest {

    /** 시작 화면(0.0)을 건너뛰고 부화장에서 시작한다. */
    @get:Rule(order = 0)
    val startAsGuest = StartAsGuestRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(@StringRes id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private val catalog: List<DinosaurSpecies> by lazy {
        composeRule.activity.assets.open("dinosaurs.json").bufferedReader().use {
            DinosaurCatalogParser.parse(it.readText())
        }
    }

    private fun dexTab() = composeRule.onNode(hasText(str(R.string.tab_dex)) and isSelectable())

    private fun openDex() {
        dexTab().performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(DEX_PROGRESS_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openCard(speciesId: String) {
        composeRule.onNodeWithTag(DEX_GRID_TAG).performScrollToKey(speciesId)
        composeRule.onNodeWithTag(dexCardTag(speciesId)).performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(DEX_DETAIL_IMAGE_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun ownedSpeciesIds(): Set<String> {
        val db = Room.databaseBuilder(composeRule.activity, DinoDatabase::class.java, DinoDatabase.NAME).build()
        return try {
            runBlocking { catalog.filter { db.ownedDinosaurDao().get(it.id) != null }.map { it.id }.toSet() }
        } finally {
            db.close()
        }
    }

    @Test
    fun 수집_현황은_DB_의_보유_종_수와_같다() {
        openDex()
        val owned = ownedSpeciesIds().size

        // 화면 글자 "12 / 30마리 (40%)" 와 같은 숫자로 만든 설명을 읽는다(상자 안 글자는 TalkBack 용으로 합쳐져 있다).
        val description = composeRule.onNodeWithTag(DEX_PROGRESS_TAG).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)!!.single()
        val percent = owned * 100 / catalog.size
        assertEquals(
            str(R.string.cd_dex_progress, owned.toString(), catalog.size.toString(), percent.toString()),
            description,
        )
    }

    @Test
    fun 보유한_공룡은_이름이_보이고_못_만난_공룡은_실루엣_카드다() {
        openDex()
        val owned = ownedSpeciesIds()
        val locked = catalog.firstOrNull { it.id !in owned }

        composeRule.onNodeWithTag(DEX_GRID_TAG).performScrollToKey(STARTER)
        composeRule.onNodeWithTag(dexCardTag(STARTER))
            .assert(hasContentDescription(catalog.first { it.id == STARTER }.nameKo, substring = true))

        assumeTrue("모든 공룡을 모아서 미획득 카드 검사는 건너뜀", locked != null)
        val number = catalog.indexOf(locked!!) + 1
        composeRule.onNodeWithTag(DEX_GRID_TAG).performScrollToKey(locked.id)
        composeRule.onNodeWithTag(dexCardTag(locked.id))
            .assert(hasContentDescription(str(R.string.cd_dex_card_locked, number.toString())))
        // 미획득 카드에는 이름이 어디에도 없다.
        composeRule.onAllNodesWithText(locked.nameKo).assertCountEquals(0)
    }

    @Test
    fun 보유한_공룡_상세는_생태_정보를_모두_보여_주고_그림을_누를_수_있다() {
        openDex()
        openCard(STARTER)
        val raptor = catalog.first { it.id == STARTER }

        dexTab().assertDoesNotExist() // 상세는 하단 탭이 없는 전체 화면
        listOf(raptor.nameKo, raptor.nameEn, raptor.periodDetail, raptor.region, str(R.string.diet_carnivore))
            .forEach { composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        raptor.facts.forEach { composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed() }

        // 그림을 눌러도(바운스 + 울음소리, 소리 파일이 없으면 조용히 무시) 화면이 그대로다.
        composeRule.onNodeWithTag(DEX_DETAIL_IMAGE_TAG).performScrollTo().assertHasClickAction().performClick()
        composeRule.onNodeWithText(raptor.nameKo).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.cd_back)).performClick()
        dexTab().assertIsSelected()
    }

    @Test
    fun 미획득_공룡_상세는_시대만_힌트로_보여_준다() {
        openDex()
        val owned = ownedSpeciesIds()
        val locked = catalog.firstOrNull { it.id !in owned }
        assumeTrue("모든 공룡을 모아서 건너뜀", locked != null)

        openCard(locked!!.id)

        composeRule.onNodeWithText(locked.periodDetail).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.dex_locked_message)).performScrollTo().assertIsDisplayed()
        listOf(locked.nameKo, locked.nameEn, locked.region).forEach {
            composeRule.onAllNodesWithText(it).assertCountEquals(0)
        }
        assertTrue(locked.facts.none { composeRule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() })
        // 실루엣은 눌러도 울음소리가 나지 않는다(누를 수 없는 그림).
        composeRule.onNodeWithTag(DEX_DETAIL_IMAGE_TAG).assertHasNoClickAction()
    }

    // ─── FN-DOCK-003 칩 필터 ───

    private fun chip(group: DexFilterGroup, value: Enum<*>?) =
        composeRule.onNodeWithTag(dexFilterChipTag(group, value)).performScrollTo()

    @Test
    fun 칩을_여러_개_고르면_모두_만족하는_공룡만_보이고_결과_요약이_맞다() {
        openDex()
        chip(DexFilterGroup.PERIOD, null).assertIsSelected() // 기본값 = 전체
        chip(DexFilterGroup.DIET, null).assertIsSelected()
        chip(DexFilterGroup.GRADE, null).assertIsSelected()

        chip(DexFilterGroup.PERIOD, Period.CRETACEOUS).performClick()
        chip(DexFilterGroup.DIET, Diet.CARNIVORE).performClick()
        chip(DexFilterGroup.GRADE, EggGrade.LEGENDARY).performClick()

        chip(DexFilterGroup.PERIOD, Period.CRETACEOUS).assertIsSelected()
        chip(DexFilterGroup.PERIOD, null).assertIsNotSelected()
        val expected = catalog.filter {
            it.period == Period.CRETACEOUS && it.diet == Diet.CARNIVORE && it.grade == EggGrade.LEGENDARY
        }
        assertEquals(3, expected.size)
        expected.forEach { composeRule.onNodeWithTag(dexCardTag(it.id)).assertExists() }
        (catalog - expected.toSet()).forEach { composeRule.onNodeWithTag(dexCardTag(it.id)).assertDoesNotExist() }

        val owned = ownedSpeciesIds()
        val description = composeRule.onNodeWithTag(DEX_FILTER_RESULT_TAG).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)!!.single()
        assertEquals(
            str(R.string.cd_dex_filter_result, expected.size.toString(), expected.count { it.id in owned }.toString()),
            description,
        )
        // 상단 수집 현황은 필터와 상관없이 전체 기준 그대로다.
        val progress = composeRule.onNodeWithTag(DEX_PROGRESS_TAG).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)!!.single()
        assertTrue(progress.contains(catalog.size.toString()))
    }

    @Test
    fun 결과가_없으면_안내가_나오고_모두_보기로_전체로_돌아간다() {
        openDex()
        chip(DexFilterGroup.PERIOD, Period.TRIASSIC).performClick()
        chip(DexFilterGroup.GRADE, EggGrade.LEGENDARY).performClick()

        composeRule.onNodeWithTag(DEX_FILTER_EMPTY_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.dex_filter_empty_title)).assertIsDisplayed()
        catalog.forEach { composeRule.onNodeWithTag(dexCardTag(it.id)).assertDoesNotExist() }

        composeRule.onNodeWithText(str(R.string.action_show_all)).performClick()

        composeRule.onNodeWithTag(DEX_FILTER_EMPTY_TAG).assertDoesNotExist()
        chip(DexFilterGroup.PERIOD, null).assertIsSelected()
        chip(DexFilterGroup.GRADE, null).assertIsSelected()
        composeRule.onNodeWithTag(DEX_GRID_TAG).performScrollToKey(catalog.last().id)
        composeRule.onNodeWithTag(dexCardTag(catalog.last().id)).assertIsDisplayed()
    }

    @Test
    fun 고른_칩을_다시_누르면_그_칸은_전체로_돌아간다() {
        openDex()
        chip(DexFilterGroup.DIET, Diet.OMNIVORE).performClick()
        catalog.filter { it.diet == Diet.OMNIVORE }.forEach { composeRule.onNodeWithTag(dexCardTag(it.id)).assertExists() }

        chip(DexFilterGroup.DIET, Diet.OMNIVORE).performClick()

        chip(DexFilterGroup.DIET, null).assertIsSelected()
        composeRule.onNodeWithTag(DEX_GRID_TAG).performScrollToKey(catalog.last().id)
        composeRule.onNodeWithTag(dexCardTag(catalog.last().id)).assertIsDisplayed()
    }

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
        const val STARTER = GameConfig.NewUser.STARTER_SPECIES_ID
    }
}
