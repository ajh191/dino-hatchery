package com.dinohatchery.domain.model

import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DexTest {

    private val catalog = TestCatalog.all

    private fun owned(vararg ids: String) = ids.map { OwnedDinosaur(speciesId = it, count = 1, firstObtainedAt = 0L) }

    @Test
    fun `카탈로그 순서대로 1번부터 도감 번호를 매긴다`() {
        val dex = Dex.of(catalog, emptyList())

        assertEquals((1..catalog.size).toList(), dex.entries.map { it.number })
        assertEquals(catalog.map { it.id }, dex.entries.map { it.species.id })
        // 명세 7절 표 번호와 같다.
        assertEquals(14, dex.entry("velociraptor")?.number)
        assertEquals(27, dex.entry("tyrannosaurus")?.number)
    }

    @Test
    fun `보유한 공룡만 발견 상태이고 보유 수를 그대로 들고 있다`() {
        val dex = Dex.of(catalog, listOf(OwnedDinosaur("velociraptor", count = 3, firstObtainedAt = 0L)))

        val raptor = dex.entry("velociraptor")!!
        assertTrue(raptor.isDiscovered)
        assertEquals(3, raptor.ownedCount)
        assertEquals(listOf("velociraptor"), dex.entries.filter { it.isDiscovered }.map { it.species.id })
    }

    @Test
    fun `수집 현황은 발견한 종 수와 전체 종 수다`() {
        val dex = Dex.of(catalog, owned("velociraptor", "triceratops", "tyrannosaurus"))

        assertEquals(CollectionProgress(discovered = 3, total = 30), dex.progress)
        assertEquals(10, dex.progress.percent)
    }

    @Test
    fun `퍼센트는 버림해서 다 모았을 때만 100 이다`() {
        assertEquals(0, CollectionProgress(0, 30).percent)
        assertEquals(3, CollectionProgress(1, 30).percent)
        assertEquals(40, CollectionProgress(12, 30).percent)
        assertEquals(96, CollectionProgress(29, 30).percent)
        assertEquals(100, CollectionProgress(30, 30).percent)
    }

    @Test
    fun `전체가 0 종이면 0 퍼센트다`() {
        assertEquals(0, CollectionProgress(0, 0).percent)
        assertEquals(CollectionProgress(0, 0), Dex.of(emptyList(), owned("velociraptor")).progress)
    }

    @Test
    fun `카탈로그에 없는 보유 기록은 도감과 수집률에 넣지 않는다`() {
        val dex = Dex.of(catalog, owned("not_a_dinosaur", "velociraptor"))

        assertEquals(CollectionProgress(discovered = 1, total = 30), dex.progress)
        assertNull(dex.entry("not_a_dinosaur"))
    }

    @Test
    fun `보유 수가 0 이하인 기록은 미획득으로 본다`() {
        val dex = Dex.of(catalog, listOf(OwnedDinosaur("eoraptor", count = 0, firstObtainedAt = 0L)))

        assertFalse(dex.entry("eoraptor")!!.isDiscovered)
        assertEquals(0, dex.progress.discovered)
    }
}
