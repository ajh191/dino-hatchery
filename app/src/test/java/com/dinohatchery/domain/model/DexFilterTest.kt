package com.dinohatchery.domain.model

import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 8단계 완료 기준: 도감 칩 필터(시대·식성·등급)가 AND 로 정확히 동작한다 (FN-DOCK-003).
 * 실제 dinosaurs.json 30종으로 확인한다.
 */
class DexFilterTest {

    private val catalog = TestCatalog.all
    private val dex = Dex.of(catalog, owned = listOf(OwnedDinosaur("velociraptor", count = 1, firstObtainedAt = 0L)))

    private fun ids(filter: DexFilter) = dex.filtered(filter).map { it.species.id }

    @Test
    fun `기본값은 전체라 30종을 도감 번호 순으로 모두 보여 준다`() {
        val filter = DexFilter()

        assertTrue(filter.isAll)
        assertEquals(catalog.map { it.id }, ids(filter))
        assertEquals((1..30).toList(), dex.filtered(filter).map { it.number })
    }

    @Test
    fun `시대 칩 하나만 고르면 그 시대 공룡만 나온다`() {
        assertEquals(listOf("eoraptor", "coelophysis", "plateosaurus", "herrerasaurus"), ids(DexFilter(period = Period.TRIASSIC)))
        assertEquals(9, ids(DexFilter(period = Period.JURASSIC)).size)
        assertEquals(17, ids(DexFilter(period = Period.CRETACEOUS)).size)
    }

    @Test
    fun `식성 칩은 diet 만 보고 괄호 설명은 쓰지 않는다`() {
        val herbivores = ids(DexFilter(diet = Diet.HERBIVORE))
        val carnivores = ids(DexFilter(diet = Diet.CARNIVORE))

        assertEquals(16, herbivores.size)
        assertEquals(11, carnivores.size)
        assertEquals(listOf("eoraptor", "oviraptor", "gallimimus"), ids(DexFilter(diet = Diet.OMNIVORE)))
        assertTrue("초식(추정) 테리지노사우루스는 초식", "therizinosaurus" in herbivores)
        assertTrue("육식(주로 물고기) 스피노사우루스는 육식", "spinosaurus" in carnivores)
    }

    @Test
    fun `등급 칩은 명세 분포 14 11 5 와 같다`() {
        assertEquals(14, ids(DexFilter(grade = EggGrade.COMMON)).size)
        assertEquals(11, ids(DexFilter(grade = EggGrade.RARE)).size)
        assertEquals(
            listOf("brachiosaurus", "tyrannosaurus", "spinosaurus", "giganotosaurus", "argentinosaurus"),
            ids(DexFilter(grade = EggGrade.LEGENDARY)),
        )
    }

    @Test
    fun `여러 칩을 고르면 모두 만족하는 공룡만 나온다(AND)`() {
        assertEquals(
            listOf("velociraptor", "deinonychus", "tyrannosaurus", "spinosaurus", "giganotosaurus"),
            ids(DexFilter(period = Period.CRETACEOUS, diet = Diet.CARNIVORE)),
        )
        assertEquals(
            listOf("tyrannosaurus", "spinosaurus", "giganotosaurus"),
            ids(DexFilter(period = Period.CRETACEOUS, diet = Diet.CARNIVORE, grade = EggGrade.LEGENDARY)),
        )
        assertEquals(
            listOf("dilophosaurus", "allosaurus"),
            ids(DexFilter(period = Period.JURASSIC, diet = Diet.CARNIVORE, grade = EggGrade.RARE)),
        )
        assertEquals(listOf("eoraptor"), ids(DexFilter(period = Period.TRIASSIC, diet = Diet.OMNIVORE)))
    }

    @Test
    fun `조건에 맞는 공룡이 없으면 빈 결과다`() {
        assertTrue(ids(DexFilter(period = Period.TRIASSIC, grade = EggGrade.LEGENDARY)).isEmpty())
        assertTrue(ids(DexFilter(period = Period.JURASSIC, diet = Diet.OMNIVORE)).isEmpty())
    }

    @Test
    fun `모든 칩 조합 64가지가 AND 규칙과 똑같고 도감 순서를 지킨다`() {
        val periods = listOf<Period?>(null) + Period.entries
        val diets = listOf<Diet?>(null) + Diet.entries
        val grades = listOf<EggGrade?>(null) + EggGrade.entries
        var combinations = 0
        for (p in periods) for (d in diets) for (g in grades) {
            val expected = catalog.filter { s ->
                (p == null || s.period == p) && (d == null || s.diet == d) && (g == null || s.grade == g)
            }.map { it.id }
            val result = dex.filtered(DexFilter(p, d, g))
            assertEquals("시대=$p 식성=$d 등급=$g", expected, result.map { it.species.id })
            assertEquals("도감 번호 순", result.map { it.number }.sorted(), result.map { it.number })
            combinations++
        }
        assertEquals(64, combinations)
    }

    @Test
    fun `한 칸의 값들로 나누면 겹치지도 빠지지도 않는다`() {
        assertEquals(30, Period.entries.sumOf { ids(DexFilter(period = it)).size })
        assertEquals(30, Diet.entries.sumOf { ids(DexFilter(diet = it)).size })
        assertEquals(30, EggGrade.entries.sumOf { ids(DexFilter(grade = it)).size })
    }

    @Test
    fun `아직 못 만난 공룡도 조건에 맞으면 결과에 들어가고 수집 현황은 결과 기준이다`() {
        val result = dex.filtered(DexFilter(period = Period.CRETACEOUS, grade = EggGrade.COMMON))

        assertEquals(7, result.size)
        assertEquals(CollectionProgress(discovered = 1, total = 7), result.progress()) // 벨로키랍토르만 보유
        assertTrue(result.count { !it.isDiscovered } == 6)
    }

    @Test
    fun `같은 칩을 다시 누르면 그 칸은 전체로 돌아가고 다른 칸은 그대로다`() {
        val filter = DexFilter().togglePeriod(Period.JURASSIC).toggleDiet(Diet.HERBIVORE)
        assertEquals(DexFilter(period = Period.JURASSIC, diet = Diet.HERBIVORE), filter)

        assertEquals(DexFilter(diet = Diet.HERBIVORE), filter.togglePeriod(Period.JURASSIC))
        assertEquals(DexFilter(period = Period.CRETACEOUS, diet = Diet.HERBIVORE), filter.togglePeriod(Period.CRETACEOUS))
        assertEquals(DexFilter(period = Period.JURASSIC), filter.toggleDiet(null)) // [전체] 칩
        assertEquals(DexFilter(period = Period.JURASSIC, diet = Diet.HERBIVORE, grade = EggGrade.RARE), filter.toggleGrade(EggGrade.RARE))
        assertEquals(DexFilter(), DexFilter().togglePeriod(null)) // 전체에서 [전체] 를 눌러도 전체
    }
}
