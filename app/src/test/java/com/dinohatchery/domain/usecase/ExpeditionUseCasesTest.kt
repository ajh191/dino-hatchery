package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.ClaimExpeditionResult
import com.dinohatchery.testutil.recordEvents
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.ExpeditionStartError
import com.dinohatchery.domain.model.GameSettings
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.StartExpeditionResult
import com.dinohatchery.testutil.FakeExpeditionScheduler
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeSettingsRepository
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.newClaimExpeditionReward
import com.dinohatchery.testutil.newStartExpedition
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FN-SHOP-003 완료 기준: 기기 시간을 앞으로 돌리면 탐험이 끝나고 보상을 정확히 한 번 받는다.
 * 시작 시각 + 시간을 저장하고, 끝나는 시각에 알림을 예약하며, 받으면 공룡들이 돌아온다.
 */
class ExpeditionUseCasesTest {

    private val hour = GameConfig.Expedition.HOUR_MILLIS
    private val data = FakeGameData().seedNewUser().own("eoraptor", "coelophysis", "triceratops")
    private val scheduler = FakeExpeditionScheduler()
    private val start = newStartExpedition(data, scheduler)

    private suspend fun send(
        destination: String = "volcano",
        ids: List<String> = listOf("eoraptor"),
        hours: Int = 4,
    ): StartExpeditionResult = start(destination, ids, hours)

    private fun claimWith(roll: Int) = newClaimExpeditionReward(data, scheduler, FixedRandom(roll))

    @Test
    fun `출발하면 시작 시각과 시간을 저장하고 끝나는 시각에 알림을 예약한다`() = runTest {
        val result = send(ids = listOf("eoraptor", "coelophysis"), hours = 4) as StartExpeditionResult.Started

        val saved = data.expeditionsState.value.single()
        assertEquals(result.expedition, saved)
        assertEquals(data.clock.nowMillis(), saved.startAt)
        assertEquals(4, saved.durationHours)
        assertEquals(listOf("eoraptor", "coelophysis"), saved.dinoIds)
        assertEquals(mapOf(saved.expeditionId to 4 * hour), scheduler.scheduled)
    }

    @Test
    fun `저장 직전에 다시 확인해서 막는다`() = runTest {
        send(destination = "volcano", ids = listOf("eoraptor"))

        assertEquals(
            StartExpeditionResult.Rejected(ExpeditionStartError.DESTINATION_BUSY),
            send(destination = "volcano", ids = listOf("coelophysis")),
        )
        assertEquals(
            StartExpeditionResult.Rejected(ExpeditionStartError.DINO_UNAVAILABLE),
            send(destination = "ancient_forest", ids = listOf("eoraptor")),
        )
        // 남은 3마리(벨로키랍토르·코엘로피시스·트리케라톱스)를 모두 보내면 집에 아무도 없다.
        assertEquals(
            StartExpeditionResult.Rejected(ExpeditionStartError.NO_DINO_LEFT_HOME),
            send(destination = "ancient_forest", ids = listOf("velociraptor", "coelophysis", "triceratops")),
        )
        assertEquals(1, data.expeditionsState.value.size)
        assertEquals(1, scheduler.scheduled.size)
    }

    @Test
    fun `알림 예약이 실패해도 탐험은 떠난다`() = runTest {
        scheduler.failSchedule = true

        assertTrue(send() is StartExpeditionResult.Started)
        assertEquals(1, data.expeditionsState.value.size)
    }

    @Test
    fun `끝나기 전에는 받을 수 없고 남은 시간을 알려 준다`() = runTest {
        val id = (send(hours = 1) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(hour - 1_000)

        assertEquals(ClaimExpeditionResult.NotFinished(1_000), claimWith(99)(id))
        assertEquals(1_000L, data.walletState.value.gold)
    }

    @Test
    fun `기기 시간을 앞으로 돌리면 끝나고 골드와 알을 받으며 공룡이 돌아온다`() = runTest {
        val id = (send(ids = listOf("eoraptor", "coelophysis"), hours = 8) as StartExpeditionResult.Started)
            .expedition.expeditionId
        data.clock.advance(8 * hour)
        val eggsBefore = data.eggsState.value.size

        // 0~99 중 99 → 10% 희귀 알은 꽝. 2마리 = 골드 120%.
        val result = claimWith(99)(id) as ClaimExpeditionResult.Claimed

        assertEquals(listOf(Reward.Gold(2_400), Reward.Egg(EggGrade.COMMON)), result.rewards)
        assertEquals(1_000L + 2_400L, data.walletState.value.gold)
        val egg = data.eggsState.value.drop(eggsBefore).single()
        assertEquals(EggGrade.COMMON, egg.grade)
        assertEquals(EggSource.EXPEDITION, egg.source)
        assertTrue(data.expeditionsState.value.single().claimed)
        assertTrue(data.expeditionRepository.getActive().isEmpty()) // 공룡들이 집에 돌아왔다
        assertEquals(listOf(id), scheduler.cancelled)
    }

    @Test
    fun `보상을 받으면 함께 간 공룡을 실어 이벤트를 보낸다(16절 호감도 +2)`() = runTest {
        val id = (send(ids = listOf("eoraptor", "triceratops"), hours = 1) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(hour)
        val bus = GameEventBus()
        val events = recordEvents(bus)

        newClaimExpeditionReward(data, scheduler, FixedRandom(99), bus)(id)

        assertEquals(listOf(GameEvent.ExpeditionClaimed(listOf("eoraptor", "triceratops"))), events.filterIsInstance<GameEvent.ExpeditionClaimed>())
    }

    @Test
    fun `그만두면 기록을 지우고 알림을 취소한다 - 보상도 이벤트도 없다(D-301)`() = runTest {
        val id = (send(ids = listOf("eoraptor", "triceratops"), hours = 8) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(hour)
        val bus = GameEventBus()
        val events = recordEvents(bus)
        val goldBefore = data.walletState.value.gold
        val eggsBefore = data.eggsState.value.size

        val result = com.dinohatchery.testutil.newCancelExpedition(data, scheduler)(id)

        assertTrue(result is com.dinohatchery.domain.model.CancelExpeditionResult.Cancelled)
        assertTrue(data.expeditionsState.value.isEmpty())
        assertEquals(goldBefore, data.walletState.value.gold)
        assertEquals(eggsBefore, data.eggsState.value.size)
        assertEquals(listOf(id), scheduler.cancelled)
        assertTrue(events.isEmpty())
        // 같은 탐험지로 바로 다시 보낼 수 있다.
        assertTrue(send(ids = listOf("eoraptor")) is StartExpeditionResult.Started)
    }

    @Test
    fun `이미 끝난 탐험은 그만두지 않는다 - 선물을 받을 수 있다`() = runTest {
        val id = (send(hours = 1) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(hour)

        assertEquals(
            com.dinohatchery.domain.model.CancelExpeditionResult.AlreadyFinished,
            com.dinohatchery.testutil.newCancelExpedition(data, scheduler)(id),
        )
        assertTrue(claimWith(99)(id) is ClaimExpeditionResult.Claimed)
        assertEquals(
            com.dinohatchery.domain.model.CancelExpeditionResult.NotFound,
            com.dinohatchery.testutil.newCancelExpedition(data, scheduler)(id),
        )
    }

    @Test
    fun `확률 보상에 당첨되면 함께 받는다`() = runTest {
        val id = (send(hours = 4) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(4 * hour)

        val result = claimWith(29)(id) as ClaimExpeditionResult.Claimed

        assertEquals(listOf(Reward.Gold(1_000), Reward.Egg(EggGrade.COMMON)), result.rewards)
    }

    @Test
    fun `두 번 받을 수 없다`() = runTest {
        val id = (send(hours = 1) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(2 * hour)
        val claim = claimWith(99)

        claim(id)
        assertEquals(ClaimExpeditionResult.AlreadyClaimed, claim(id))
        assertEquals(1_000L + 300L, data.walletState.value.gold)
        assertEquals(ClaimExpeditionResult.NotFound, claim(999))
    }

    @Test
    fun `지급이 실패하면 받은 표시도 되돌려 다시 받을 수 있다`() = runTest {
        val id = (send(hours = 1) as StartExpeditionResult.Started).expedition.expeditionId
        data.clock.advance(hour)
        data.failEarn = true

        assertTrue(runCatching { claimWith(99)(id) }.isFailure)
        assertEquals(false, data.expeditionsState.value.single().claimed)

        data.failEarn = false
        assertTrue(claimWith(99)(id) is ClaimExpeditionResult.Claimed)
    }

    @Test
    fun `알림은 설정이 켜져 있고 끝났고 아직 안 받았을 때만 띄운다`() = runTest {
        val settings = FakeSettingsRepository()
        val check = CheckExpeditionDoneUseCase(data.expeditionRepository, settings, data.clock)
        val expedition = (send(hours = 1) as StartExpeditionResult.Started).expedition

        assertNull(check(expedition.expeditionId)) // 아직 탐험 중
        data.clock.advance(hour)
        assertEquals(expedition, check(expedition.expeditionId))

        settings.state.value = GameSettings(notificationEnabled = false)
        assertNull(check(expedition.expeditionId))
        settings.state.value = GameSettings(notificationEnabled = true)

        claimWith(99)(expedition.expeditionId)
        assertNull(check(expedition.expeditionId)) // 이미 받음
        assertNull(check(12_345))
    }

    @Test
    fun `앱을 켜면 아직 안 끝난 탐험만 남은 시간으로 다시 예약한다`() = runTest {
        send(destination = "volcano", hours = 1)
        send(destination = "ancient_forest", ids = listOf("coelophysis"), hours = 8)
        data.clock.advance(2 * hour)
        val rescheduler = FakeExpeditionScheduler()

        RescheduleExpeditionNotificationsUseCase(data.expeditionRepository, rescheduler, data.clock)()

        val forest = data.expeditionsState.value.single { it.destinationId == "ancient_forest" }
        assertEquals(mapOf(forest.expeditionId to 6 * hour), rescheduler.scheduled)
    }

    @Test
    fun `기기 시간이 바뀌면 끝난 탐험도 바로 띄우도록 다시 예약한다`() = runTest {
        send(destination = "volcano", hours = 1)
        send(destination = "ancient_forest", ids = listOf("coelophysis"), hours = 8)
        val volcano = data.expeditionsState.value.single { it.destinationId == "volcano" }
        val forest = data.expeditionsState.value.single { it.destinationId == "ancient_forest" }
        data.clock.now += 4 * hour // 기기 시간을 앞으로 돌림(WorkManager 지연은 그대로 1시간·8시간)
        val rescheduler = FakeExpeditionScheduler()

        RescheduleExpeditionNotificationsUseCase(data.expeditionRepository, rescheduler, data.clock)(includeFinished = true)

        assertEquals(mapOf(volcano.expeditionId to 0L, forest.expeditionId to 4 * hour), rescheduler.scheduled)
    }
}
