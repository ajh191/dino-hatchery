package com.dinohatchery.domain.affection

import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newGrantPlayAffection
import com.dinohatchery.testutil.recordEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 명세 16-2 함께 놀기: 게임 코드는 이벤트만 보내고 AffectionTracker 가 호감도를 올린다(16-6). */
@OptIn(ExperimentalCoroutinesApi::class)
class AffectionTrackerTest {

    private val data = FakeGameData().seedNewUser().own("triceratops", "ankylosaurus")
    private val bus = GameEventBus()

    private fun points(id: String) = data.affectionsState.value[id]?.points ?: 0

    private fun TestScope.startTracker() {
        AffectionTracker(bus, newGrantPlayAffection(data, bus))
            .start(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))
    }

    @Test
    fun `러닝을 그 공룡으로 끝내면 +1`() = runTest {
        startTracker()
        bus.send(GameEvent.RunFinished(distanceMeters = 120, coins = 3, speciesId = "velociraptor"))
        assertEquals(1, points("velociraptor"))
    }

    @Test
    fun `운석 부수기 이벤트에 공룡이 실려 있으면 판마다 +1 - 실패한 판은 화면이 공룡을 싣지 않는다(D-300)`() = runTest {
        startTracker()
        bus.send(GameEvent.MeteorFinished(success = false, speciesId = "triceratops"))
        bus.send(GameEvent.MeteorFinished(success = true, speciesId = "triceratops"))
        assertEquals(2, points("triceratops"))
    }

    @Test
    fun `탐험에서 돌아와 보상을 받으면 함께 간 공룡마다 +2`() = runTest {
        startTracker()
        bus.send(GameEvent.ExpeditionClaimed(listOf("triceratops", "ankylosaurus")))
        assertEquals(2, points("triceratops"))
        assertEquals(2, points("ankylosaurus"))
        assertEquals(0, points("velociraptor"))
    }

    @Test
    fun `함께 한 공룡을 모르거나 보유하지 않으면 아무것도 바꾸지 않는다`() = runTest {
        startTracker()
        val events = recordEvents(bus)
        bus.send(GameEvent.RunFinished(distanceMeters = 50, coins = 0))
        bus.send(GameEvent.MeteorFinished(success = true, speciesId = "brachiosaurus"))
        bus.send(GameEvent.ExpeditionClaimed(emptyList()))
        assertTrue(data.affectionsState.value.isEmpty())
        assertNull(data.affectionsState.value["brachiosaurus"])
        assertTrue(events.none { it is GameEvent.AffectionGained })
    }

    @Test
    fun `반영하면 결과 화면용 호감도 이벤트를 출처와 함께 다시 보낸다`() = runTest {
        startTracker()
        val events = recordEvents(bus)
        bus.send(GameEvent.RunFinished(distanceMeters = 10, coins = 0, speciesId = "velociraptor"))
        val gained = events.filterIsInstance<GameEvent.AffectionGained>().single()
        assertEquals(AffectionSource.RUN, gained.source)
        assertEquals("velociraptor", gained.changes.single().speciesId)
    }

    @Test
    fun `저장이 실패해도 듣기를 멈추지 않는다`() = runTest {
        startTracker()
        data.failAffectionSave = true
        bus.send(GameEvent.RunFinished(distanceMeters = 10, coins = 0, speciesId = "velociraptor"))
        data.failAffectionSave = false
        bus.send(GameEvent.RunFinished(distanceMeters = 10, coins = 0, speciesId = "velociraptor"))
        assertEquals(1, points("velociraptor"))
    }

    @Test
    fun `호감도 이벤트 자신이나 다른 이벤트에는 반응하지 않는다`() {
        assertNull(AffectionTracker.playOf(GameEvent.EggHatched))
        assertNull(AffectionTracker.playOf(GameEvent.AffectionGained(AffectionSource.RUN, emptyList())))
        assertNull(AffectionTracker.playOf(GameEvent.DexDetailViewed))
    }
}
