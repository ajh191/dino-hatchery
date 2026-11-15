package com.dinohatchery.feature.minigame

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.MainActivity
import com.dinohatchery.R
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.repository.RoomOwnedDinosaurRepository
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.feature.minigame.character.CHARACTER_GRID_TAG
import com.dinohatchery.feature.minigame.character.characterCardTag
import com.dinohatchery.feature.minigame.lobby.PLAY_CHARACTER_CARD_TAG
import com.dinohatchery.testutil.StartAsGuestRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 실제 앱(실제 DB·DataStore)으로 FN-GAME-003 을 확인한다: 보유 공룡만 보이고, 탐험 중인 공룡은 고를 수 없고,
 * 고른 공룡이 로비의 "함께 뛸 친구" 가 된다.
 * 결정: 앱 Room 과 다른 연결로 쓰므로, 공룡·탐험 행은 로비를 열기 전에 넣는다(앱이 처음 읽을 때 보인다).
 */
@RunWith(AndroidJUnit4::class)
class CharacterSelectScreenTest {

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

    private fun <T> withDb(block: suspend (DinoDatabase) -> T): T {
        val db = Room.databaseBuilder(composeRule.activity, DinoDatabase::class.java, DinoDatabase.NAME).build()
        return try {
            runBlocking { block(db) }
        } finally {
            db.close()
        }
    }

    private fun own(speciesId: String) = withDb { RoomOwnedDinosaurRepository(it.ownedDinosaurDao()).addOne(speciesId, now = 0L) }

    private fun ownedIds(): Set<String> =
        withDb { db -> catalog.filter { db.ownedDinosaurDao().get(it.id) != null }.map { it.id }.toSet() }

    private fun openCharacterSelect() {
        composeRule.onNode(hasText(str(R.string.tab_minigame)) and isSelectable()).performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(PLAY_CHARACTER_CARD_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(PLAY_CHARACTER_CARD_TAG).performClick()
        composeRule.waitUntil(LOAD_TIMEOUT) {
            composeRule.onAllNodes(hasTestTag(CHARACTER_GRID_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun card(speciesId: String) = composeRule.onNodeWithTag(CHARACTER_GRID_TAG).performScrollToKey(speciesId)
        .let { composeRule.onNodeWithTag(characterCardTag(speciesId)) }

    @Test
    fun 보유한_공룡만_보이고_고르면_로비의_함께_뛸_친구가_바뀐다() {
        own(PICK)
        openCharacterSelect()
        val owned = ownedIds()

        owned.forEach { card(it).assertIsDisplayed() }
        val notOwned = catalog.firstOrNull { it.id !in owned }
        if (notOwned != null) {
            val scrolled = runCatching { composeRule.onNodeWithTag(CHARACTER_GRID_TAG).performScrollToKey(notOwned.id) }
            assertTrue("보유하지 않은 공룡은 목록에 없어야 해요", scrolled.isFailure)
        }

        card(PICK).performClick()
        // 고르면 DataStore 에 저장된 뒤 Flow 로 돌아와 표시된다. Compose 는 DataStore 쓰기를 기다리지 않으므로 기다린다.
        composeRule.waitUntil(LOAD_TIMEOUT) {
            runCatching { card(PICK).assertIsSelected() }.isSuccess
        }
        card(PICK).assertIsSelected()

        composeRule.onNodeWithText(str(R.string.action_done_select)).performClick()
        val lobbyCard = composeRule.onNodeWithTag(PLAY_CHARACTER_CARD_TAG).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)!!.single()
        assertEquals(str(R.string.cd_play_character, catalog.first { it.id == PICK }.nameKo), lobbyCard)
    }

    @Test
    fun 탐험_중인_공룡은_회색_카드이고_고를_수_없다() {
        own(AWAY)
        val expeditionId = withDb {
            it.expeditionDao().insert(
                ExpeditionEntity(destinationId = "volcano", dinoIds = listOf(AWAY), startAt = 0L, durationHours = 1, claimed = false),
            )
        }
        try {
            openCharacterSelect()

            card(AWAY).assertIsNotEnabled().assertIsNotSelected()
            val description = composeRule.onNodeWithTag(characterCardTag(AWAY)).fetchSemanticsNode()
                .config.getOrNull(SemanticsProperties.ContentDescription)!!.single()
            assertEquals(str(R.string.cd_character_card_away, catalog.first { it.id == AWAY }.nameKo), description)

            card(AWAY).performClick()
            card(AWAY).assertIsNotSelected()
        } finally {
            withDb { it.expeditionDao().markClaimed(expeditionId) } // 탐험을 끝내 다른 테스트에 남기지 않는다
        }
    }

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
        const val PICK = "triceratops"
        const val AWAY = "stegosaurus"
    }
}
