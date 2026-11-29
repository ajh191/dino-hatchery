package com.dinohatchery.data.asset

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.dino.DinoSprites
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class DinosaurCatalogParserTest {

    companion object {
        private lateinit var catalog: List<DinosaurSpecies>

        /** Gradle·Android Studio 모두 모듈 폴더(app/)에서 테스트를 돌리지만, 루트에서 돌려도 찾도록 둘 다 본다. */
        private fun moduleFile(path: String): File =
            listOf(File(path), File("app", path)).firstOrNull { it.exists() }
                ?: error("파일을 찾을 수 없어요: $path (작업 폴더: ${File(".").absolutePath})")

        @BeforeClass
        @JvmStatic
        fun loadRealAsset() {
            catalog = DinosaurCatalogParser.parse(moduleFile("src/main/assets/dinosaurs.json").readText())
        }

        private fun byId(id: String) = catalog.single { it.id == id }
    }

    // ─── 실제 assets/dinosaurs.json 검증 (명세 7절) ───

    @Test
    fun `30종이 명세 표 순서대로 들어 있다`() {
        assertEquals(30, catalog.size)
        assertEquals("eoraptor", catalog.first().id)
        assertEquals("argentinosaurus", catalog.last().id)
    }

    @Test
    fun `등급 분포는 일반 14 희귀 11 전설 5`() {
        val byGrade = catalog.groupingBy { it.grade }.eachCount()
        assertEquals(14, byGrade[EggGrade.COMMON])
        assertEquals(11, byGrade[EggGrade.RARE])
        assertEquals(5, byGrade[EggGrade.LEGENDARY])
    }

    @Test
    fun `시대 분포는 트라이아스기 4 쥐라기 9 백악기 17`() {
        val byPeriod = catalog.groupingBy { it.period }.eachCount()
        assertEquals(4, byPeriod[Period.TRIASSIC])
        assertEquals(9, byPeriod[Period.JURASSIC])
        assertEquals(17, byPeriod[Period.CRETACEOUS])
    }

    @Test
    fun `식성 분포는 초식 16 육식 11 잡식 3`() {
        val byDiet = catalog.groupingBy { it.diet }.eachCount()
        assertEquals(16, byDiet[Diet.HERBIVORE])
        assertEquals(11, byDiet[Diet.CARNIVORE])
        assertEquals(3, byDiet[Diet.OMNIVORE])
    }

    @Test
    fun `한국 공룡은 코리아노사우루스와 코리아케라톱스 두 종`() {
        assertEquals(
            setOf("koreanosaurus", "koreaceratops"),
            catalog.filter { it.isKorean }.map { it.id }.toSet(),
        )
    }

    @Test
    fun `모든 공룡은 상식이 정확히 3개이고 비어 있지 않다(16-4 하트 1·3·5 공개)`() {
        catalog.forEach { s ->
            assertEquals("${s.id}: ${s.facts.size}개", 3, s.facts.size)
            assertTrue(s.id, s.facts.all { it.isNotBlank() })
        }
    }

    @Test
    fun `리소스 이름은 dino_id 와 roar_id 규칙을 따르고 모든 공룡에 도트 그림이 있고 placeholder 는 없다`() {
        catalog.forEach { s ->
            assertEquals("dino_${s.id}", s.imageRes)
            assertEquals("roar_${s.id}", s.soundRes)
            assertNotNull("${s.id} 도트 스프라이트 없음", DinoSprites.find(s.id))
            // 명세 11-2: placeholder(dino_{id}.xml)는 DinoImage 로 바꾼 뒤 지웠다.
            assertFalse("${s.imageRes}.xml 이 남아 있어요", File(moduleFile("src/main/res/drawable"), "${s.imageRes}.xml").exists())
        }
    }

    @Test
    fun `벨로키랍토르 필드가 표와 같다`() {
        val v = byId("velociraptor")
        assertEquals("벨로키랍토르", v.nameKo)
        assertEquals("Velociraptor", v.nameEn)
        assertEquals(EggGrade.COMMON, v.grade)
        assertEquals(Period.CRETACEOUS, v.period)
        assertEquals("후기 백악기", v.periodDetail)
        assertEquals(Diet.CARNIVORE, v.diet)
        assertEquals(2.0, v.lengthM, 0.0)
        assertNull(v.lengthMaxM)
        assertFalse(v.lengthAtLeast)
        assertEquals("몽골, 중국", v.region)
        assertFalse(v.isKorean)
    }

    @Test
    fun `크기 범위와 이상 표기가 표와 같다`() {
        byId("plateosaurus").let { assertEquals(5.0, it.lengthM, 0.0); assertEquals(10.0, it.lengthMaxM!!, 0.0) }
        byId("argentinosaurus").let { assertEquals(30.0, it.lengthM, 0.0); assertEquals(35.0, it.lengthMaxM!!, 0.0) }
        byId("mamenchisaurus").let { assertEquals(20.0, it.lengthM, 0.0); assertTrue(it.lengthAtLeast) }
    }

    @Test
    fun `추정 식성과 보충 설명이 들어 있다`() {
        byId("therizinosaurus").let { assertEquals(Diet.HERBIVORE, it.diet); assertEquals("추정", it.dietNote) }
        byId("spinosaurus").let { assertEquals(Diet.CARNIVORE, it.diet); assertEquals("주로 물고기", it.dietNote) }
    }

    @Test
    fun `GameConfig 가 참조하는 공룡과 컬렉션 조건을 카탈로그로 달성할 수 있다`() {
        val ids = catalog.map { it.id }.toSet()
        assertTrue(GameConfig.NewUser.STARTER_SPECIES_ID in ids)
        assertTrue(GameConfig.Character.DEFAULT_SPECIES_ID in ids)
        assertTrue(catalog.count { it.diet == Diet.HERBIVORE } >= GameConfig.Collections.HERBIVORE_FRIENDS_COUNT)
        assertTrue(catalog.count { it.diet == Diet.CARNIVORE } >= GameConfig.Collections.CARNIVORE_HUNTERS_COUNT)
    }

    // ─── 잘못된 json 거부 ───

    private fun json(vararg dinos: String) = """{ "version": 1, "dinosaurs": [ ${dinos.joinToString(",")} ] }"""

    private fun dino(
        id: String = "testosaurus",
        grade: String = "COMMON",
        facts: String = """["하나예요.", "둘이에요.", "셋이에요."]""",
        imageRes: String = "dino_$id",
        extra: String = "",
    ) = """
        {
          "id": "$id", "nameKo": "테스트", "nameEn": "Test", "grade": "$grade",
          "period": "JURASSIC", "periodDetail": "후기 쥐라기", "diet": "HERBIVORE",
          "lengthM": 3.0, "region": "어딘가", "isKorean": false,
          "facts": $facts, "imageRes": "$imageRes", "soundRes": "roar_$id" $extra
        }
    """.trimIndent()

    @Test
    fun `선택 필드를 생략하면 기본값을 쓴다`() {
        val s = DinosaurCatalogParser.parse(json(dino())).single()
        assertNull(s.dietNote)
        assertNull(s.lengthMaxM)
        assertFalse(s.lengthAtLeast)
    }

    @Test
    fun `모르는 키는 무시한다`() {
        val s = DinosaurCatalogParser.parse(json(dino(extra = """, "futureField": 42"""))).single()
        assertEquals("testosaurus", s.id)
    }

    @Test
    fun `id 가 중복되면 실패한다`() {
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse(json(dino(), dino()))
        }
    }

    @Test
    fun `상식이 2개거나 4개면 실패한다`() {
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse(json(dino(facts = """["하나예요.", "둘이에요."]""")))
        }
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse(json(dino(facts = """["1", "2", "3", "4"]""")))
        }
    }

    @Test
    fun `모르는 등급 값이면 실패한다`() {
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse(json(dino(grade = "EPIC")))
        }
    }

    @Test
    fun `이미지 리소스 이름 규칙을 어기면 실패한다`() {
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse(json(dino(imageRes = "dino_other")))
        }
    }

    @Test
    fun `id 가 영문 소문자가 아니면 실패한다`() {
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse(json(dino(id = "T-Rex")))
        }
    }

    @Test
    fun `json 문법이 깨졌으면 실패한다`() {
        assertThrows(DinosaurCatalogException::class.java) {
            DinosaurCatalogParser.parse("""{ "version": 1, "dinosaurs": [ """)
        }
    }
}
