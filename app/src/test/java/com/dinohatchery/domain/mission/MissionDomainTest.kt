package com.dinohatchery.domain.mission

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.MissionType
import com.dinohatchery.testutil.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MissionProgressTrackerTest {

    private fun mission(type: MissionType, progress: Int = 0, claimed: Boolean = false, slot: Int = 0) =
        DailyMission("2026-11-22", slot, type, GameConfig.Mission.target(type), progress, claimed)

    @Test
    fun `이벤트마다 맞는 미션만 늘어난다`() {
        val missions = listOf(
            mission(MissionType.HATCH_EGG, slot = 0),
            mission(MissionType.TAP_EGG, slot = 1),
            mission(MissionType.DEX_DETAIL, slot = 2),
        )
        val updated = MissionProgressTracker.apply(missions, GameEvent.EggTapped(15))
        assertEquals(listOf(mission(MissionType.TAP_EGG, progress = 15, slot = 1)), updated)
    }

    @Test
    fun `모든 이벤트가 자기 미션에 집계된다`() {
        val cases = mapOf(
            GameEvent.EggHatched to (MissionType.HATCH_EGG to 1),
            GameEvent.EggTapped(7) to (MissionType.TAP_EGG to 7),
            GameEvent.RunFinished(distanceMeters = 123, coins = 4) to (MissionType.RUN_DISTANCE to 123),
            GameEvent.MeteorFinished(success = true) to (MissionType.METEOR_SUCCESS to 1),
            GameEvent.QuizAnswered(correct = true) to (MissionType.QUIZ_CORRECT to 1),
            GameEvent.ExpeditionStarted to (MissionType.EXPEDITION to 1),
            GameEvent.DexDetailViewed to (MissionType.DEX_DETAIL to 1),
            GameEvent.AbilityUsed to (MissionType.ABILITY_USE to 1),
        )
        cases.forEach { (event, expected) -> assertEquals(event.toString(), expected.second, MissionProgressTracker.increment(expected.first, event)) }
        assertEquals(4, MissionProgressTracker.increment(MissionType.RUN_COINS, GameEvent.RunFinished(123, 4)))
    }

    @Test
    fun `실패한 운석·틀린 퀴즈는 세지 않는다`() {
        assertEquals(0, MissionProgressTracker.increment(MissionType.METEOR_SUCCESS, GameEvent.MeteorFinished(success = false)))
        assertEquals(0, MissionProgressTracker.increment(MissionType.QUIZ_CORRECT, GameEvent.QuizAnswered(correct = false)))
    }

    @Test
    fun `러닝 거리와 코인은 여러 판을 더한다`() {
        var missions = listOf(mission(MissionType.RUN_DISTANCE, slot = 0), mission(MissionType.RUN_COINS, slot = 1))
        repeat(2) {
            val updated = MissionProgressTracker.apply(missions, GameEvent.RunFinished(distanceMeters = 120, coins = 8))
            missions = missions.map { m -> updated.firstOrNull { it.slot == m.slot } ?: m }
        }
        assertEquals(240, missions[0].progress)
        assertEquals(16, missions[1].progress)
    }

    @Test
    fun `진행은 목표에서 멈춘다`() {
        val updated = MissionProgressTracker.apply(listOf(mission(MissionType.TAP_EGG, progress = 190)), GameEvent.EggTapped(50))
        assertEquals(GameConfig.Mission.TAP_EGG_TARGET, updated.single().progress)
    }

    @Test
    fun `다 했거나 받은 미션은 바꾸지 않는다`() {
        val done = mission(MissionType.HATCH_EGG, progress = 1)
        val claimed = mission(MissionType.DEX_DETAIL, progress = 3, claimed = true, slot = 1)
        assertTrue(MissionProgressTracker.apply(listOf(done), GameEvent.EggHatched).isEmpty())
        assertTrue(MissionProgressTracker.apply(listOf(claimed), GameEvent.DexDetailViewed).isEmpty())
    }

    @Test
    fun `이번에 막 다 한 미션을 알려 준다`() {
        val before = listOf(mission(MissionType.DEX_DETAIL, progress = 2))
        val updated = MissionProgressTracker.apply(before, GameEvent.DexDetailViewed)
        assertEquals(updated, MissionProgressTracker.newlyCompleted(before, updated))
    }
}

class DailyMissionPickerTest {

    private val day = LocalDate.of(2026, 11, 22)

    @Test
    fun `같은 날에는 늘 같은 미션이다`() {
        assertEquals(DailyMissionPicker.pick(day), DailyMissionPicker.pick(day))
    }

    @Test
    fun `서로 다른 종류 3개를 고르고 목표는 GameConfig 값이다`() {
        (0L until 100L).forEach { d ->
            val missions = DailyMissionPicker.pick(day.plusDays(d))
            assertEquals(GameConfig.Mission.MISSIONS_PER_DAY, missions.size)
            assertEquals(missions.size, missions.map { it.type }.distinct().size)
            assertEquals(listOf(0, 1, 2), missions.map { it.slot })
            missions.forEach {
                assertEquals(GameConfig.Mission.target(it.type), it.target)
                assertEquals(0, it.progress)
                assertFalse(it.claimed)
                assertEquals(day.plusDays(d).toString(), it.dateKey)
            }
        }
    }

    @Test
    fun `날마다 미션이 바뀌고 풀의 모든 종류가 나온다`() {
        val sets = (0L until 60L).map { DailyMissionPicker.pick(day.plusDays(it)).map { m -> m.type } }
        assertTrue(sets.distinct().size > 1)
        assertEquals(MissionType.entries.toSet(), sets.flatten().toSet())
    }

    @Test
    fun `할 수 없는 미션은 고르지 않는다`() {
        val available = MissionType.entries.toSet() - MissionType.ABILITY_USE - MissionType.EXPEDITION
        (0L until 60L).forEach { d ->
            val types = DailyMissionPicker.pick(day.plusDays(d), available).map { it.type }
            assertTrue(types.none { it == MissionType.ABILITY_USE || it == MissionType.EXPEDITION })
        }
    }

    @Test
    fun `시작 공룡만 있으면 능력·탐험 미션은 할 수 없다`() {
        val available = DailyMissionPicker.availableTypes(setOf("velociraptor"), TestAssets.abilities)
        assertFalse(MissionType.ABILITY_USE in available) // 벨로키랍토르 = 2단 점프(패시브)
        assertFalse(MissionType.EXPEDITION in available) // 보낼 친구 1 + 집에 남을 친구 1 이 필요
    }

    @Test
    fun `액티브 능력 공룡과 친구가 있으면 모든 미션을 할 수 있다`() {
        val available = DailyMissionPicker.availableTypes(setOf("velociraptor", "stegosaurus"), TestAssets.abilities)
        assertEquals(MissionType.entries.toSet(), available)
    }
}
