package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.CollectionCondition
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-DOCK-004: 7개 컬렉션의 진행도·달성·수령 상태. 실제 dinosaurs.json 으로 계산한다. */
class CollectionRulesTest {

    private val catalog = TestCatalog.all

    private fun owned(vararg ids: String) = ids.map { OwnedDinosaur(it, count = 1, firstObtainedAt = 0) }

    private fun progress(condition: CollectionCondition, vararg ids: String) =
        CollectionRules.progress(condition, catalog, ids.toSet())

    @Test
    fun `시대 전부 모으기의 목표는 그 시대 공룡 수다`() {
        assertEquals(0 to 4, progress(CollectionCondition.AllOfPeriod(Period.TRIASSIC)))
        assertEquals(0 to 9, progress(CollectionCondition.AllOfPeriod(Period.JURASSIC)))
        assertEquals(0 to 17, progress(CollectionCondition.AllOfPeriod(Period.CRETACEOUS)))
        assertEquals(2 to 4, progress(CollectionCondition.AllOfPeriod(Period.TRIASSIC), "eoraptor", "coelophysis", "velociraptor"))
    }

    @Test
    fun `한국 공룡은 코리아노사우루스와 코리아케라톱스 두 마리다`() {
        assertEquals(1 to 2, progress(CollectionCondition.AllKorean, "koreanosaurus", "velociraptor"))
        assertEquals(2 to 2, progress(CollectionCondition.AllKorean, "koreanosaurus", "koreaceratops"))
    }

    @Test
    fun `전설 등급 전부는 5마리다`() {
        assertEquals(1 to 5, progress(CollectionCondition.AllOfGrade(EggGrade.LEGENDARY), "tyrannosaurus"))
    }

    @Test
    fun `식성 N마리는 N 에서 멈추고 diet 만 본다`() {
        val herbivores = listOf("plateosaurus", "stegosaurus", "kentrosaurus", "diplodocus", "mamenchisaurus", "iguanodon")
        assertEquals(5 to 5, progress(CollectionCondition.CountOfDiet(Diet.HERBIVORE, 5), *herbivores.toTypedArray()))
        // 테리지노사우루스 "초식(추정)" 은 초식, 스피노사우루스 "육식(주로 물고기)" 는 육식으로 센다(D-024).
        assertEquals(1 to 5, progress(CollectionCondition.CountOfDiet(Diet.HERBIVORE, 5), "therizinosaurus"))
        assertEquals(1 to 5, progress(CollectionCondition.CountOfDiet(Diet.CARNIVORE, 5), "spinosaurus"))
        // 잡식은 초식·육식 어느 쪽에도 들어가지 않는다.
        assertEquals(0 to 5, progress(CollectionCondition.CountOfDiet(Diet.HERBIVORE, 5), "eoraptor", "oviraptor"))
    }

    @Test
    fun `카탈로그에 없거나 보유 수 0 인 기록은 모은 공룡이 아니다`() {
        val ids = CollectionRules.ownedSpeciesIds(
            catalog,
            listOf(
                OwnedDinosaur("eoraptor", 1, 0),
                OwnedDinosaur("coelophysis", 0, 0),
                OwnedDinosaur("removed_species", 3, 0),
            ),
        )
        assertEquals(setOf("eoraptor"), ids)
    }

    @Test
    fun `상태는 GameConfig 순서이고 다 모으면 받을 수 있고 받으면 다시 받을 수 없다`() {
        val statuses = CollectionRules.statuses(
            defs = GameConfig.Collections.ALL,
            catalog = catalog,
            owned = owned("eoraptor", "coelophysis", "plateosaurus", "herrerasaurus", "koreanosaurus", "koreaceratops"),
            claimedIds = setOf("korean_dinosaurs"),
        )
        assertEquals(GameConfig.Collections.ALL.map { it.id }, statuses.map { it.def.id })

        val triassic = statuses.single { it.def.id == "triassic_explorer" }
        assertTrue(triassic.isComplete)
        assertTrue(triassic.canClaim)
        assertEquals(Reward.Diamond(30), triassic.def.reward)

        val korean = statuses.single { it.def.id == "korean_dinosaurs" }
        assertTrue(korean.isComplete)
        assertTrue(korean.claimed)
        assertFalse(korean.canClaim)

        val legendary = statuses.single { it.def.id == "legendary_collector" }
        assertEquals(0 to 5, legendary.current to legendary.target)
        assertFalse(legendary.canClaim)
    }

    @Test
    fun `목표가 0 인 컬렉션은 공짜로 받지 않는다`() {
        val noKorean = catalog.filterNot { it.isKorean }
        val (current, target) = CollectionRules.progress(CollectionCondition.AllKorean, noKorean, emptySet())
        val status = com.dinohatchery.domain.model.CollectionStatus(GameConfig.Collections.ALL.last(), current, target, claimed = false)
        assertEquals(0 to 0, current to target)
        assertFalse(status.isComplete)
        assertFalse(status.canClaim)
    }

    @Test
    fun `실제 카탈로그로 7개 컬렉션을 모두 달성할 수 있다`() {
        val everyone = owned(*catalog.map { it.id }.toTypedArray())
        val statuses = CollectionRules.statuses(GameConfig.Collections.ALL, catalog, everyone, emptySet())
        assertEquals(7, statuses.size)
        statuses.forEach { assertTrue("${it.def.id} 달성 불가", it.canClaim) }
    }
}
