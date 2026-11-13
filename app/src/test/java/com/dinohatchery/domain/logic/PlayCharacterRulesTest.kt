package com.dinohatchery.domain.logic

import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-GAME-003: 보유 공룡만, 탐험 중이면 고를 수 없음, 기본값 벨로키랍토르. */
class PlayCharacterRulesTest {

    private val catalog = TestCatalog.all

    private fun owned(vararg ids: String) = ids.map { OwnedDinosaur(it, count = 1, firstObtainedAt = 0L) }

    private fun expedition(vararg ids: String, claimed: Boolean = false) =
        Expedition(expeditionId = 1, destinationId = "volcano", dinoIds = ids.toList(), startAt = 0, durationHours = 1, claimed = claimed)

    private fun current(
        owned: List<OwnedDinosaur>,
        selected: String?,
        expeditions: List<Expedition> = emptyList(),
    ): String? = PlayCharacterRules.roster(catalog, owned, expeditions, selected).current?.id

    @Test
    fun `고른 적이 없으면 기본 캐릭터 벨로키랍토르다`() {
        assertEquals("velociraptor", current(owned("velociraptor", "eoraptor"), selected = null))
    }

    @Test
    fun `고른 공룡을 보유하고 있으면 그 공룡이다`() {
        assertEquals("eoraptor", current(owned("velociraptor", "eoraptor"), selected = "eoraptor"))
    }

    @Test
    fun `보유하지 않은 공룡을 골라 두었으면 기본 캐릭터다`() {
        // 예: 로그아웃으로 기록이 지워졌지만 고른 값은 설정에 남은 경우.
        assertEquals("velociraptor", current(owned("velociraptor"), selected = "tyrannosaurus"))
    }

    @Test
    fun `고른 공룡이 탐험 중이면 기본 캐릭터가 대신하고 돌아오면 다시 고른 공룡이다`() {
        val owned = owned("velociraptor", "triceratops")

        assertEquals("velociraptor", current(owned, "triceratops", listOf(expedition("triceratops"))))
        assertEquals("triceratops", current(owned, "triceratops", listOf(expedition("triceratops", claimed = true))))
    }

    @Test
    fun `기본 캐릭터도 탐험 중이면 탐험 중이 아닌 첫 보유 공룡(도감 순)이다`() {
        val owned = owned("velociraptor", "triceratops", "stegosaurus")

        assertEquals("stegosaurus", current(owned, null, listOf(expedition("velociraptor"))))
    }

    @Test
    fun `모두 탐험 중이면 게임을 막지 않고 기본 캐릭터 그림으로 논다`() {
        val owned = owned("velociraptor", "triceratops")

        assertEquals("velociraptor", current(owned, "triceratops", listOf(expedition("velociraptor", "triceratops"))))
    }

    @Test
    fun `선택 목록은 보유 공룡만 도감 번호 순이고 보유 수 0 은 뺀다`() {
        val owned = owned("velociraptor", "eoraptor", "tyrannosaurus") +
            OwnedDinosaur("stegosaurus", count = 0, firstObtainedAt = 0L) +
            OwnedDinosaur("unknown_species", count = 1, firstObtainedAt = 0L)

        val roster = PlayCharacterRules.roster(catalog, owned, emptyList(), selectedId = null)

        assertEquals(listOf("eoraptor", "velociraptor", "tyrannosaurus"), roster.choices.map { it.species.id })
    }

    @Test
    fun `지금 캐릭터 하나만 선택 표시되고 탐험 중인 공룡은 고를 수 없다고 표시한다`() {
        val owned = owned("velociraptor", "eoraptor", "tyrannosaurus")

        val roster = PlayCharacterRules.roster(catalog, owned, listOf(expedition("tyrannosaurus")), selectedId = "eoraptor")

        assertEquals(listOf("eoraptor"), roster.choices.filter { it.isSelected }.map { it.species.id })
        val tRex = roster.choices.single { it.species.id == "tyrannosaurus" }
        assertTrue(tRex.isOnExpedition)
        assertTrue(!tRex.isSelectable)
        assertTrue(roster.choices.filter { it.species.id != "tyrannosaurus" }.all { it.isSelectable })
    }

    @Test
    fun `보상을 받은 탐험의 공룡은 탐험 중이 아니다`() {
        val away = PlayCharacterRules.awayIds(
            listOf(expedition("triceratops"), expedition("stegosaurus", claimed = true)),
        )

        assertEquals(setOf("triceratops"), away)
    }
}
