package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newFeedSnack
import com.dinohatchery.testutil.newGrantPlayAffection
import com.dinohatchery.testutil.newObservePetCount
import com.dinohatchery.testutil.newPetDinosaur
import com.dinohatchery.testutil.recordEvents
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 명세 16-2 쓰다듬기·간식·함께 놀기 (한 트랜잭션: 횟수·간식 + 호감도 + 단계 보상 다이아). */
class AffectionUseCasesTest {

    private val data = FakeGameData().seedNewUser().own("triceratops", "tyrannosaurus", "oviraptor")
    private val bus = GameEventBus()
    private val pet = newPetDinosaur(data, bus)
    private val feed = newFeedSnack(data, bus)
    private val play = newGrantPlayAffection(data, bus)

    private fun points(id: String) = data.affectionsState.value[id]?.points ?: 0
    private fun level(id: String) = data.affectionsState.value[id]?.level ?: GameConfig.Affection.START_LEVEL
    private fun snacks(snack: Snack) = data.itemsState.value[snack.item] ?: 0
    private fun diamonds() = data.walletState.value.diamond

    private fun giveSnacks(snack: Snack, count: Int) {
        data.itemsState.value = data.itemsState.value + (snack.item to count)
    }

    /** 서울 시간 [date] 의 [hour] 시. */
    private fun setTime(date: LocalDate, hour: Int) {
        data.clock.now = date.atTime(hour, 0).atZone(ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli()
    }

    // ─── 쓰다듬기 ───

    @Test
    fun `쓰다듬기는 모든 공룡을 합쳐 하루 3번 - 4번째는 막힌다`() = runTest {
        assertTrue(pet("velociraptor") is PetResult.Petted)
        assertTrue(pet("velociraptor") is PetResult.Petted)
        val third = pet("triceratops") as PetResult.Petted
        assertEquals(3, third.usedToday)

        assertEquals(PetResult.LimitReached, pet("triceratops"))
        assertEquals(PetResult.LimitReached, pet("tyrannosaurus"))

        assertEquals(2, points("velociraptor"))
        assertEquals(1, points("triceratops"))
        assertEquals(0, points("tyrannosaurus"))
        assertEquals(3, newObservePetCount(data)().first())
    }

    @Test
    fun `쓰다듬기 횟수는 기기 로컬 자정에 다시 3번이 된다`() = runTest {
        val day = LocalDate.of(2026, 11, 29)
        setTime(day, hour = 23)
        repeat(3) { pet("velociraptor") }
        assertEquals(PetResult.LimitReached, pet("velociraptor"))

        // 23:59:59.999 까지는 같은 날.
        data.clock.now = day.plusDays(1).atStartOfDay(ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli() - 1
        assertEquals(PetResult.LimitReached, pet("velociraptor"))

        // 자정이 지나면 다시 3번.
        data.clock.now += 1
        assertEquals(Instant.ofEpochMilli(data.clock.now).atZone(ZoneId.of("Asia/Seoul")).toLocalDate(), day.plusDays(1))
        assertEquals(0, newObservePetCount(data)().first())
        assertEquals(1, (pet("velociraptor") as PetResult.Petted).usedToday)
        assertEquals(4, points("velociraptor"))
        // 지난 날 기록은 남기지 않는다.
        assertEquals(setOf("2026-11-30"), data.petCountsState.value.keys)
    }

    @Test
    fun `하트 5 공룡은 쓰다듬어도 오늘 횟수를 쓰지 않고 점수도 그대로다`() = runTest {
        data.affectionsState.value = mapOf("velociraptor" to Affection("velociraptor", points = 70, level = 5, rewardedLevel = 5))
        val result = pet("velociraptor") as PetResult.Petted
        assertEquals(0, result.change.gained)
        assertEquals(0, result.usedToday)
        assertEquals(70, points("velociraptor"))
        assertEquals(3, (0 until 3).count { pet("triceratops") is PetResult.Petted })
    }

    @Test
    fun `미획득 공룡은 호감도가 없어 쓰다듬을 수 없다`() = runTest {
        assertEquals(PetResult.NotOwned, pet("brachiosaurus"))
        assertNull(data.affectionsState.value["brachiosaurus"])
        assertEquals(0, newObservePetCount(data)().first())
    }

    @Test
    fun `쓰다듬으면 호감도 이벤트를 보낸다(쓰다듬기 소리·축하 팝업)`() = runTest {
        val events = recordEvents(bus)
        pet("velociraptor")
        val gained = events.filterIsInstance<GameEvent.AffectionGained>().single()
        assertEquals(AffectionSource.PET, gained.source)
        assertEquals(1, gained.changes.single().gained)
    }

    // ─── 간식 ───

    @Test
    fun `식성에 맞는 간식은 +3 이고 간식 1개를 쓴다`() = runTest {
        giveSnacks(Snack.LEAF, 2)
        val result = feed("triceratops", Snack.LEAF) as FeedSnackResult.Ate
        assertEquals(3, result.change.gained)
        assertEquals(3, points("triceratops"))
        assertEquals(1, snacks(Snack.LEAF))
    }

    @Test
    fun `잡식 공룡은 열매 +3, 나뭇잎·고기 +2`() = runTest {
        giveSnacks(Snack.LEAF, 1)
        giveSnacks(Snack.MEAT, 1)
        giveSnacks(Snack.FRUIT, 1)
        assertEquals(2, (feed("oviraptor", Snack.LEAF) as FeedSnackResult.Ate).change.gained)
        assertEquals(2, (feed("oviraptor", Snack.MEAT) as FeedSnackResult.Ate).change.gained)
        assertEquals(3, (feed("oviraptor", Snack.FRUIT) as FeedSnackResult.Ate).change.gained)
        assertEquals(7, points("oviraptor"))
    }

    @Test
    fun `안 맞는 간식은 먹지 않는다 - 간식도 점수도 그대로, 좋아하는 간식을 알려 준다`() = runTest {
        giveSnacks(Snack.LEAF, 1)
        giveSnacks(Snack.MEAT, 1)
        val events = recordEvents(bus)

        assertEquals(FeedSnackResult.Refused(Snack.LEAF, favorite = Snack.MEAT), feed("tyrannosaurus", Snack.LEAF))
        assertEquals(FeedSnackResult.Refused(Snack.MEAT, favorite = Snack.LEAF), feed("triceratops", Snack.MEAT))

        assertEquals(1, snacks(Snack.LEAF))
        assertEquals(1, snacks(Snack.MEAT))
        assertEquals(0, points("tyrannosaurus"))
        assertEquals(0, points("triceratops"))
        assertEquals(2, events.filterIsInstance<GameEvent.SnackRefused>().size)
        assertTrue(events.none { it is GameEvent.AffectionGained })
    }

    @Test
    fun `간식이 없으면 먹이지 않는다`() = runTest {
        assertEquals(FeedSnackResult.NoSnack, feed("triceratops", Snack.LEAF))
        assertEquals(0, points("triceratops"))
    }

    @Test
    fun `하트 5 공룡에게는 간식을 쓰지 않는다`() = runTest {
        giveSnacks(Snack.LEAF, 1)
        data.affectionsState.value = mapOf("triceratops" to Affection("triceratops", 70, 5, 5))
        assertEquals(FeedSnackResult.AlreadyMaxed, feed("triceratops", Snack.LEAF))
        assertEquals(1, snacks(Snack.LEAF))
    }

    @Test
    fun `간식으로 하트 3 이 되면 다이아 5 가 바로 들어오고 상식 2 가 열린다`() = runTest {
        data.affectionsState.value = mapOf("triceratops" to Affection("triceratops", points = 22, level = 2, rewardedLevel = 2))
        giveSnacks(Snack.LEAF, 1)
        val before = diamonds()

        val ate = feed("triceratops", Snack.LEAF) as FeedSnackResult.Ate

        assertEquals(3, level("triceratops"))
        assertEquals(before + 5, diamonds())
        val up = ate.change.levelUps.single()
        assertEquals(3, up.level)
        assertEquals(1, up.unlockedFactIndex) // 상식 2
    }

    @Test
    fun `단계 보상은 한 번만 - 같은 단계로 다시 올라도 다이아를 또 주지 않는다`() = runTest {
        giveSnacks(Snack.LEAF, 30)
        val start = diamonds()
        repeat(30) { feed("triceratops", Snack.LEAF) } // 3 × 23번이면 70점, 나머지는 하트 5 라 쓰지 않는다
        assertEquals(5, level("triceratops"))
        assertEquals(start + 20, diamonds())
        assertEquals(30 - 24, snacks(Snack.LEAF)) // 70점까지 24번(마지막은 +1 만 오름), 그 뒤로는 쓰지 않는다
    }

    @Test
    fun `다이아 지급이 실패하면 호감도·간식도 그대로다(한 트랜잭션)`() = runTest {
        data.affectionsState.value = mapOf("triceratops" to Affection("triceratops", points = 9, level = 1, rewardedLevel = 1))
        giveSnacks(Snack.LEAF, 1)
        data.failEarn = true

        runCatching { feed("triceratops", Snack.LEAF) }

        assertEquals(9, points("triceratops"))
        assertEquals(1, level("triceratops"))
        assertEquals(1, snacks(Snack.LEAF))
    }

    @Test
    fun `쓰다듬기 저장이 실패하면 오늘 횟수도 그대로다`() = runTest {
        data.failAffectionSave = true
        runCatching { pet("velociraptor") }
        assertEquals(0, newObservePetCount(data)().first())
    }

    // ─── 함께 놀기 ───

    @Test
    fun `함께 놀기 - 보유한 공룡만, 같은 공룡은 한 번만 더한다`() = runTest {
        val events = recordEvents(bus)
        val changes = play(listOf("triceratops", "triceratops", "brachiosaurus"), GameConfig.Affection.EXPEDITION_POINTS, AffectionSource.EXPEDITION)

        assertEquals(listOf("triceratops"), changes.map { it.speciesId })
        assertEquals(2, points("triceratops"))
        assertNull(data.affectionsState.value["brachiosaurus"])
        assertEquals(AffectionSource.EXPEDITION, events.filterIsInstance<GameEvent.AffectionGained>().single().source)
    }

    @Test
    fun `함께 놀기는 하루 쓰다듬기 횟수를 쓰지 않는다`() = runTest {
        repeat(5) { play(listOf("velociraptor"), GameConfig.Affection.RUN_POINTS, AffectionSource.RUN) }
        assertEquals(5, points("velociraptor"))
        assertEquals(0, newObservePetCount(data)().first())
    }

    @Test
    fun `보유하지 않은 공룡만 있으면 아무 이벤트도 보내지 않는다`() = runTest {
        val events = recordEvents(bus)
        assertTrue(play(listOf("brachiosaurus"), 1, AffectionSource.RUN).isEmpty())
        assertTrue(events.isEmpty())
        assertEquals(ItemType.entries.size, data.itemsState.value.size)
    }
}
