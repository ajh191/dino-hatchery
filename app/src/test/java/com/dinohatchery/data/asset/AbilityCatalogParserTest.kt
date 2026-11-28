package com.dinohatchery.data.asset

import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.ClearTarget
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.ability.MeteorBonusType.BITE
import com.dinohatchery.domain.ability.MeteorBonusType.HELPER
import com.dinohatchery.domain.ability.MeteorBonusType.COMBO
import com.dinohatchery.domain.ability.MeteorBonusType.FINISHER
import com.dinohatchery.domain.ability.MeteorBonusType.REWARD
import com.dinohatchery.domain.ability.MeteorBonusType.TIME
import com.dinohatchery.domain.ability.MeteorBonusType.WEAK_SPOT
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.ability.RunnerAbilityType.BONUS_ITEM
import com.dinohatchery.domain.ability.RunnerAbilityType.CHARGE
import com.dinohatchery.domain.ability.RunnerAbilityType.CLEAR_SCREEN
import com.dinohatchery.domain.ability.RunnerAbilityType.COIN_BONUS
import com.dinohatchery.domain.ability.RunnerAbilityType.DIG
import com.dinohatchery.domain.ability.RunnerAbilityType.DISTANCE_BONUS
import com.dinohatchery.domain.ability.RunnerAbilityType.DOUBLE_JUMP
import com.dinohatchery.domain.ability.RunnerAbilityType.GLIDE
import com.dinohatchery.domain.ability.RunnerAbilityType.HIGH_JUMP
import com.dinohatchery.domain.ability.RunnerAbilityType.IGNORE_OBSTACLE
import com.dinohatchery.domain.ability.RunnerAbilityType.MAGNET
import com.dinohatchery.domain.ability.RunnerAbilityType.REACH
import com.dinohatchery.domain.ability.RunnerAbilityType.REVIVE
import com.dinohatchery.domain.ability.RunnerAbilityType.SAND_SHIELD
import com.dinohatchery.domain.ability.RunnerAbilityType.SLIDE_COIN
import com.dinohatchery.domain.ability.RunnerAbilityType.SLOW_TIME
import com.dinohatchery.domain.ability.RunnerAbilityType.SMALL_BODY
import com.dinohatchery.domain.ability.RunnerAbilityType.SMASH_FRONT
import com.dinohatchery.domain.ability.RunnerAbilityType.START_SHIELD
import com.dinohatchery.domain.ability.RunnerAbilityType.STOMP
import com.dinohatchery.domain.ability.RunnerAbilityType.TIMED_SHIELD
import com.dinohatchery.domain.ability.RunnerAbilityType.WARNING
import com.dinohatchery.domain.logic.runner.ObstacleKind
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.testutil.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** 명세 12-5·12-6: assets/abilities.json 이 표 그대로이고 30종이 빠짐없는지. */
class AbilityCatalogParserTest {

    private val abilities = TestAssets.abilities
    private val dinosaurs = TestAssets.dinosaurs

    private fun of(id: String) = abilities.getValue(id)

    // ─── 30종 빠짐없이, 모르는 id 없이 ───

    @Test
    fun `dinosaurs json 의 30종이 모두 능력을 가지고 있다`() {
        assertEquals(30, abilities.size)
        val missing = dinosaurs.map { it.id }.toSet() - abilities.keys
        assertTrue("능력이 없는 공룡: $missing", missing.isEmpty())
    }

    @Test
    fun `abilities json 에 모르는 speciesId 가 없다`() {
        val unknown = abilities.keys - dinosaurs.map { it.id }.toSet()
        assertTrue("모르는 공룡 id: $unknown", unknown.isEmpty())
    }

    @Test
    fun `도감 번호 순서와 같은 순서로 적혀 있다`() {
        assertEquals(dinosaurs.map { it.id }, abilities.keys.toList())
    }

    @Test
    fun `공룡 목록과 맞춰 보는 검사를 통과한다 - 전설은 액티브 1 + 패시브 1, 나머지는 1개`() {
        AbilityCatalogParser.validateAgainst(
            abilities,
            speciesIds = dinosaurs.map { it.id }.toSet(),
            legendaryIds = dinosaurs.filter { it.grade == EggGrade.LEGENDARY }.map { it.id }.toSet(),
        )
    }

    @Test
    fun `공룡 목록과 맞춰 볼 때 빠진 공룡이나 모르는 공룡이 있으면 실패한다`() {
        val ids = dinosaurs.map { it.id }.toSet()
        val legend = dinosaurs.filter { it.grade == EggGrade.LEGENDARY }.map { it.id }.toSet()
        assertThrows(AbilityCatalogException::class.java) {
            AbilityCatalogParser.validateAgainst(abilities - "eoraptor", ids, legend)
        }
        assertThrows(AbilityCatalogException::class.java) {
            AbilityCatalogParser.validateAgainst(abilities, ids - "eoraptor", legend)
        }
    }

    // ─── 12-5 표 그대로 ───

    /** 표의 러닝 능력 종류(전설은 액티브, 패시브 순)와 운석 보너스. */
    private val table: Map<String, Pair<List<RunnerAbilityType>, MeteorBonusType>> = mapOf(
        "eoraptor" to (listOf(COIN_BONUS) to TIME),
        "coelophysis" to (listOf(HIGH_JUMP) to TIME),
        "plateosaurus" to (listOf(BONUS_ITEM) to REWARD),
        "herrerasaurus" to (listOf(MAGNET) to BITE),
        "stegosaurus" to (listOf(SMASH_FRONT) to WEAK_SPOT),
        "archaeopteryx" to (listOf(GLIDE) to TIME),
        "compsognathus" to (listOf(SMALL_BODY) to TIME),
        "kentrosaurus" to (listOf(START_SHIELD) to WEAK_SPOT),
        "dilophosaurus" to (listOf(IGNORE_OBSTACLE) to BITE),
        "allosaurus" to (listOf(CHARGE) to BITE),
        "diplodocus" to (listOf(REACH) to REWARD),
        "mamenchisaurus" to (listOf(REACH) to REWARD),
        "brachiosaurus" to (listOf(SLOW_TIME, WARNING) to REWARD),
        "velociraptor" to (listOf(DOUBLE_JUMP) to TIME),
        "iguanodon" to (listOf(SMASH_FRONT) to WEAK_SPOT),
        "protoceratops" to (listOf(SAND_SHIELD) to COMBO),
        "oviraptor" to (listOf(BONUS_ITEM) to HELPER),
        "gallimimus" to (listOf(DISTANCE_BONUS) to TIME),
        "pachycephalosaurus" to (listOf(CHARGE) to COMBO),
        "koreanosaurus" to (listOf(DIG) to HELPER),
        "triceratops" to (listOf(IGNORE_OBSTACLE) to WEAK_SPOT),
        "ankylosaurus" to (listOf(START_SHIELD) to FINISHER),
        "parasaurolophus" to (listOf(SLOW_TIME) to REWARD),
        "therizinosaurus" to (listOf(IGNORE_OBSTACLE) to HELPER),
        "deinonychus" to (listOf(STOMP) to BITE),
        "koreaceratops" to (listOf(REVIVE) to FINISHER),
        "tyrannosaurus" to (listOf(CLEAR_SCREEN, COIN_BONUS) to BITE),
        "spinosaurus" to (listOf(CHARGE, SLIDE_COIN) to BITE),
        "giganotosaurus" to (listOf(CLEAR_SCREEN, HIGH_JUMP) to BITE),
        "argentinosaurus" to (listOf(TIMED_SHIELD, REVIVE) to REWARD),
    )

    @Test
    fun `공룡마다 러닝 능력 종류와 운석 보너스가 표와 같다`() {
        assertEquals(table.keys, abilities.keys)
        for ((id, expected) in table) {
            val a = of(id)
            assertEquals(id, expected.first, a.runnerAbilities.map { it.type })
            assertEquals(id, expected.second, a.meteorBonus.type)
        }
    }

    @Test
    fun `운석 보너스 분포는 BITE 7 TIME 6 REWARD 6 WEAK_SPOT 4 HELPER 3 COMBO 2 FINISHER 2 이고 전설 5종만 강화`() {
        val counts = abilities.values.groupingBy { it.meteorBonus.type }.eachCount()
        assertEquals(mapOf(BITE to 7, TIME to 6, REWARD to 6, WEAK_SPOT to 4, HELPER to 3, COMBO to 2, FINISHER to 2), counts)
        val legendary = dinosaurs.filter { it.grade == EggGrade.LEGENDARY }.map { it.id }.toSet()
        assertEquals(legendary, abilities.filterValues { it.meteorBonus.legendary }.keys)
    }

    @Test
    fun `표에 적힌 수치가 그대로 들어 있다`() {
        assertEquals(20, of("eoraptor").runnerAbilities[0].percent)
        assertEquals(25, of("coelophysis").runnerAbilities[0].percent)
        assertEquals(BonusItemKind.LEAF, of("plateosaurus").runnerAbilities[0].params.item)
        assertEquals(1, of("kentrosaurus").runnerAbilities[0].count)
        assertEquals(ObstacleKind.PTEROSAUR, of("dilophosaurus").runnerAbilities[0].params.obstacle)
        of("allosaurus").runnerAbilities[0].let {
            assertEquals(3.0, it.durationSeconds, 0.0)
            assertEquals(15.0, it.cooldownSeconds, 0.0)
        }
        assertEquals(2.0, of("diplodocus").runnerAbilities[0].multiplier, 0.0)
        assertEquals(3.0, of("mamenchisaurus").runnerAbilities[0].multiplier, 0.0)
        of("brachiosaurus").runnerAbilities[0].let {
            assertEquals(5.0, it.durationSeconds, 0.0)
            assertEquals(50, it.speedPercent)
            assertEquals(20.0, it.cooldownSeconds, 0.0)
        }
        assertEquals(BonusItemKind.EGG, of("oviraptor").runnerAbilities[0].params.item)
        assertEquals(1.5, of("gallimimus").runnerAbilities[0].multiplier, 0.0)
        of("pachycephalosaurus").runnerAbilities[0].let {
            assertEquals(2.0, it.durationSeconds, 0.0)
            assertEquals(12.0, it.cooldownSeconds, 0.0)
        }
        assertEquals(ObstacleKind.METEOR, of("triceratops").runnerAbilities[0].params.obstacle)
        assertEquals(2, of("ankylosaurus").runnerAbilities[0].count)
        of("parasaurolophus").runnerAbilities[0].let {
            assertEquals(4.0, it.durationSeconds, 0.0)
            assertEquals(60, it.speedPercent)
            assertEquals(18.0, it.cooldownSeconds, 0.0)
        }
        assertEquals(ObstacleKind.TREE, of("therizinosaurus").runnerAbilities[0].params.obstacle)
        assertEquals(1, of("koreaceratops").runnerAbilities[0].count)
        of("tyrannosaurus").runnerAbilities.let {
            assertEquals(ClearTarget.ALL, it[0].target)
            assertEquals(25.0, it[0].cooldownSeconds, 0.0)
            assertEquals(20, it[1].percent)
        }
        of("spinosaurus").runnerAbilities[0].let {
            assertEquals(4.0, it.durationSeconds, 0.0)
            assertEquals(20.0, it.cooldownSeconds, 0.0)
            assertEquals(2.0, it.coinMultiplier, 0.0)
        }
        of("giganotosaurus").runnerAbilities.let {
            assertEquals(ClearTarget.GROUND, it[0].target)
            assertEquals(20.0, it[0].cooldownSeconds, 0.0)
            assertEquals(20, it[1].percent)
        }
        of("argentinosaurus").runnerAbilities.let {
            assertEquals(5.0, it[0].durationSeconds, 0.0)
            assertEquals(20.0, it[0].cooldownSeconds, 0.0)
            assertEquals(1, it[1].count)
        }
    }

    @Test
    fun `모든 공룡이 이름 설명 특징을 가지고, 추정은 추정이라고 쓴다`() {
        abilities.values.forEach {
            assertTrue(it.speciesId, it.name.isNotBlank() && it.description.isNotBlank() && it.trait.isNotBlank())
        }
        // 표에서 "추정" 이라고 적힌 특징은 json 에서도 추정이라고 말한다(명세 12-2).
        listOf("stegosaurus", "dilophosaurus", "brachiosaurus", "gallimimus", "koreanosaurus", "parasaurolophus", "koreaceratops", "spinosaurus")
            .forEach { assertTrue(it, of(it).trait.contains("추정")) }
    }

    // ─── 형식 검사 ───

    private fun json(body: String) = """{ "version": 1, "abilities": { "eoraptor": $body } }"""

    private val okBody = """{ "name": "a", "description": "b", "trait": "c",
        "runnerAbilities": [ { "type": "COIN_BONUS" } ], "meteorBonus": { "type": "TIME" } }"""

    @Test
    fun `params 가 없으면 GameConfig 기본값을 쓴다`() {
        val a = AbilityCatalogParser.parse(json(okBody)).getValue("eoraptor")
        assertEquals(20, a.runnerAbilities[0].percent)
        assertEquals(false, a.meteorBonus.legendary)
    }

    @Test
    fun `모르는 능력 종류나 깨진 json 이면 실패한다`() {
        assertThrows(AbilityCatalogException::class.java) {
            AbilityCatalogParser.parse(json(okBody.replace("COIN_BONUS", "FLY")))
        }
        assertThrows(AbilityCatalogException::class.java) { AbilityCatalogParser.parse("{") }
    }

    @Test
    fun `같은 능력 두 번, 액티브 두 개, 꼭 필요한 값 빠짐, 쿨타임보다 긴 지속시간이면 실패한다`() {
        val cases = listOf(
            """[ { "type": "COIN_BONUS" }, { "type": "COIN_BONUS" } ]""",
            """[ { "type": "MAGNET" }, { "type": "DIG" } ]""",
            """[ { "type": "IGNORE_OBSTACLE" } ]""",
            """[ { "type": "BONUS_ITEM" } ]""",
            """[ { "type": "CHARGE", "params": { "durationSeconds": 10, "cooldownSeconds": 5 } } ]""",
            """[ { "type": "COIN_BONUS", "params": { "percent": 0 } } ]""",
            """[ ]""",
        )
        for (runner in cases) {
            val body = okBody.replace("""[ { "type": "COIN_BONUS" } ]""", runner)
            assertThrows(runner, AbilityCatalogException::class.java) { AbilityCatalogParser.parse(json(body)) }
        }
    }
}
