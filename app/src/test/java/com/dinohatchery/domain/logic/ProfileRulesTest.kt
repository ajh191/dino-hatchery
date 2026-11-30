package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SYS-006 프로필 공룡 규칙. */
class ProfileRulesTest {

    private val default = GameConfig.Profile.DEFAULT_SPECIES_ID

    private fun dex(vararg owned: String) =
        Dex.of(TestCatalog.all, owned.map { OwnedDinosaur(it, count = 1, firstObtainedAt = 0) })

    @Test
    fun `고른 적이 없으면 벨로키랍토르다`() {
        assertEquals("velociraptor", default)
        assertEquals(default, ProfileRules.resolve(null, setOf(default, "triceratops")))
    }

    @Test
    fun `보유한 공룡이면 그대로, 보유하지 않은 공룡이면 벨로키랍토르로 돌아간다`() {
        assertEquals("triceratops", ProfileRules.resolve("triceratops", setOf(default, "triceratops")))
        assertEquals(default, ProfileRules.resolve("triceratops", setOf(default)))
        assertEquals(default, ProfileRules.resolve("없는 공룡", setOf(default)))
    }

    @Test
    fun `보유했고 도감에 있는 공룡만 고를 수 있다`() {
        val dex = dex(default, "triceratops", "removed_species")
        assertTrue(ProfileRules.canSelect(dex, "triceratops"))
        assertFalse(ProfileRules.canSelect(dex, "tyrannosaurus"))
        assertFalse(ProfileRules.canSelect(dex, "removed_species"))
    }

    @Test
    fun `목록은 도감 순서로 30종 모두이고 지금 프로필·미획득·하트 5·모은 수를 알려 준다`() {
        val roster = ProfileRules.roster(
            dex = dex(default, "triceratops"),
            savedId = "triceratops",
            affections = mapOf(
                default to Affection(default, GameConfig.Affection.MAX_POINTS, GameConfig.Affection.MAX_LEVEL, GameConfig.Affection.MAX_LEVEL),
                "triceratops" to Affection.initial("triceratops"),
            ),
        )

        assertEquals(TestCatalog.all.map { it.id }, roster.choices.map { it.species.id })
        assertEquals("triceratops", roster.current?.id)
        assertEquals(listOf("triceratops"), roster.choices.filter { it.isCurrent }.map { it.species.id })
        assertEquals(setOf(default, "triceratops"), roster.choices.filter { it.isOwned }.map { it.species.id }.toSet())
        assertEquals(listOf(default), roster.choices.filter { it.isBestFriend }.map { it.species.id })
        assertEquals(2, roster.progress.discovered)
        assertEquals(30, roster.progress.total)
    }
}
