package com.dinohatchery.domain.usecase

import app.cash.turbine.test
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.GameDay
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.MissionEventCollector
import com.dinohatchery.domain.mission.MissionProgressTracker
import com.dinohatchery.domain.model.ClaimMissionResult
import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.MissionType
import com.dinohatchery.domain.quiz.AnswerQuizResult
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newAnswerQuiz
import com.dinohatchery.testutil.newClaimDailyBonus
import com.dinohatchery.testutil.newClaimMission
import com.dinohatchery.testutil.newEnsureDailyMissions
import com.dinohatchery.testutil.newLoadDailyQuiz
import com.dinohatchery.testutil.newObserveDailyMissions
import com.dinohatchery.testutil.newObserveTodayQuiz
import com.dinohatchery.testutil.newRecordGameEvent
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** 13절 FN-ECON-001·002: 퀴즈·미션 UseCase (메모리 저장소 + 가짜 시계). */
class DailyRewardUseCasesTest {

    private val zone = ZoneId.of("Asia/Seoul")
    private val clock = FakeClock(now = LocalDateTime.of(2026, 11, 22, 10, 0).atZone(zone).toInstant().toEpochMilli())

    // 시작 공룡 + 액티브 능력 공룡(스테고사우루스) + 친구들(어제 얻음) → 모든 미션을 할 수 있다.
    private val data = FakeGameData(clock).seedNewUser().also { d ->
        clock.now -= DAY_MILLIS
        d.own("stegosaurus", "triceratops", "eoraptor")
        clock.now += DAY_MILLIS
    }

    private val bus = GameEventBus()
    private val today: LocalDate get() = GameDay.today(clock)
    private val todayKey: String get() = GameDay.keyOf(today)
    private val diamond: Long get() = data.walletState.value.diamond

    private suspend fun missions(): List<DailyMission> = newEnsureDailyMissions(data)(today)

    /** [mission] 을 다 하게 만드는 이벤트들. */
    private fun eventsToFinish(mission: DailyMission): List<GameEvent> = when (mission.type) {
        MissionType.HATCH_EGG -> List(mission.target) { GameEvent.EggHatched }
        MissionType.TAP_EGG -> listOf(GameEvent.EggTapped(mission.target))
        MissionType.RUN_DISTANCE -> listOf(GameEvent.RunFinished(distanceMeters = mission.target, coins = 0))
        MissionType.RUN_COINS -> listOf(GameEvent.RunFinished(distanceMeters = 0, coins = mission.target))
        MissionType.METEOR_SUCCESS -> List(mission.target) { GameEvent.MeteorFinished(success = true) }
        MissionType.QUIZ_CORRECT -> List(mission.target) { GameEvent.QuizAnswered(correct = true) }
        MissionType.EXPEDITION -> List(mission.target) { GameEvent.ExpeditionStarted }
        MissionType.DEX_DETAIL -> List(mission.target) { GameEvent.DexDetailViewed }
        MissionType.ABILITY_USE -> List(mission.target) { GameEvent.AbilityUsed }
    }

    private suspend fun finishAll() {
        val record = newRecordGameEvent(data)
        missions().forEach { m -> eventsToFinish(m).forEach { record(it) } }
    }

    // ─── 미션 ───

    @Test
    fun `같은 날에는 같은 미션이고 처음 한 번만 만든다`() = runTest {
        val first = missions()
        val second = missions()
        assertEquals(first, second)
        assertEquals(GameConfig.Mission.MISSIONS_PER_DAY, data.missionsState.value.size)
    }

    @Test
    fun `이벤트로 진행이 쌓인다`() = runTest {
        val record = newRecordGameEvent(data)
        val target = missions().first()
        val events = eventsToFinish(target)
        val completed = events.flatMap { record(it) }
        val after = missions().first { it.slot == target.slot }
        assertTrue(after.isComplete)
        assertEquals(listOf(after), completed)
    }

    @Test
    fun `다 하지 않은 미션은 받을 수 없다`() = runTest {
        val m = missions().first()
        assertEquals(ClaimMissionResult.NotReady, newClaimMission(data)(todayKey, m.slot))
        assertEquals(GameConfig.NewUser.DIAMOND, diamond)
    }

    @Test
    fun `미션 보상은 한 번만 받는다`() = runTest {
        finishAll()
        val claim = newClaimMission(data)
        val slot = missions().first().slot
        assertEquals(ClaimMissionResult.Claimed(GameConfig.Mission.DIAMONDS_PER_MISSION), claim(todayKey, slot))
        assertEquals(ClaimMissionResult.AlreadyClaimed, claim(todayKey, slot))
        assertEquals(GameConfig.NewUser.DIAMOND + GameConfig.Mission.DIAMONDS_PER_MISSION, diamond)
    }

    @Test
    fun `받은 미션은 진행이 더 늘지 않는다`() = runTest {
        finishAll()
        val m = missions().first()
        newClaimMission(data)(todayKey, m.slot)
        eventsToFinish(m).forEach { newRecordGameEvent(data)(it) }
        assertEquals(m.target, missions().first { it.slot == m.slot }.progress)
    }

    @Test
    fun `보너스는 3개를 모두 받은 뒤 한 번만 받는다`() = runTest {
        finishAll()
        val bonus = newClaimDailyBonus(data)
        val claim = newClaimMission(data)
        val slots = missions().map { it.slot }
        claim(todayKey, slots[0])
        claim(todayKey, slots[1])
        assertEquals(ClaimMissionResult.NotReady, bonus(todayKey))
        claim(todayKey, slots[2])
        assertEquals(ClaimMissionResult.Claimed(GameConfig.Mission.ALL_CLEAR_BONUS_DIAMONDS), bonus(todayKey))
        assertEquals(ClaimMissionResult.AlreadyClaimed, bonus(todayKey))
    }

    @Test
    fun `지급이 실패하면 받음 표시도 되돌린다`() = runTest {
        finishAll()
        val slot = missions().first().slot
        data.failEarn = true
        runCatching { newClaimMission(data)(todayKey, slot) }
        data.failEarn = false
        assertTrue(missions().first { it.slot == slot }.canClaim)
    }

    @Test
    fun `자정이 지나면 어제 미션은 받을 수 없고 새 미션이 생긴다`() = runTest {
        finishAll()
        val yesterdayKey = todayKey
        val yesterday = missions()
        clock.advance(DAY_MILLIS)
        assertEquals(ClaimMissionResult.DayChanged, newClaimMission(data)(yesterdayKey, yesterday.first().slot))
        val fresh = missions()
        assertNotEquals(yesterdayKey, fresh.first().dateKey)
        assertTrue(fresh.all { it.progress == 0 && !it.claimed })
        // 못 받은 어제 미션은 조용히 사라진다.
        assertTrue(data.missionsState.value.none { it.dateKey == yesterdayKey })
    }

    @Test
    fun `앱을 켜 둔 채 자정이 지나면 미션 목록이 바뀐다`() = runTest {
        val observe = newObserveDailyMissions(data)
        observe().test {
            val first = awaitItem()
            assertEquals(todayKey, first.dateKey)
            clock.advance(GameDay.millisUntilNextDay(clock))
            testScheduler.advanceTimeBy(GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS + 1)
            val next = expectMostRecentItem()
            assertEquals(todayKey, next.dateKey)
            assertNotEquals(first.dateKey, next.dateKey)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `이벤트 통로로 보낸 이벤트가 미션에 반영된다`() = runTest {
        val collector = MissionEventCollector(bus, newRecordGameEvent(data))
        collector.start(backgroundScope)
        val m = missions().first()
        eventsToFinish(m).forEach { bus.send(it) }
        runCurrent()
        assertTrue(missions().first { it.slot == m.slot }.isComplete)
    }

    @Test
    fun `미션을 막 다 하면 미션 완료 이벤트를 한 번 보내고 소리용 순간 이벤트는 미션에 쓰지 않는다`() = runTest {
        val seen = mutableListOf<GameEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { bus.events.collect { seen += it } }
        MissionEventCollector(bus, newRecordGameEvent(data)).start(backgroundScope)
        val m = missions().first()

        bus.send(GameEvent.EggHit(byAutoHammer = false, newCrackStage = null))
        bus.send(GameEvent.RewardClaimed(com.dinohatchery.domain.mission.RewardSource.MISSION))
        runCurrent()
        assertEquals(missions().map { it.progress }, missions().map { 0 })

        eventsToFinish(m).forEach { bus.send(it) }
        runCurrent()
        assertEquals(1, seen.count { it == GameEvent.MissionCompleted })
        assertTrue(MissionProgressTracker.counts(GameEvent.DexDetailViewed))
        assertFalse(MissionProgressTracker.counts(GameEvent.DinoTouched("eoraptor")))
    }

    // ─── 퀴즈 ───

    @Test
    fun `정답이면 다이아 2개, 오답이면 0개`() = runTest {
        val quiz = newLoadDailyQuiz(data)(today)
        val answer = newAnswerQuiz(data, bus)
        val q0 = quiz.questions[0]
        val q1 = quiz.questions[1]
        val r0 = answer(todayKey, 0, q0.answerIndex) as AnswerQuizResult.Answered
        val r1 = answer(todayKey, 1, (q1.answerIndex + 1) % q1.options.size) as AnswerQuizResult.Answered
        assertTrue(r0.correct)
        assertEquals(GameConfig.Quiz.DIAMONDS_PER_CORRECT, r0.diamonds)
        assertEquals(false, r1.correct)
        assertEquals(0L, r1.diamonds)
        assertEquals(GameConfig.NewUser.DIAMOND + GameConfig.Quiz.DIAMONDS_PER_CORRECT, diamond)
    }

    @Test
    fun `한 문제는 하루에 한 번만 풀 수 있다`() = runTest {
        val quiz = newLoadDailyQuiz(data)(today)
        val answer = newAnswerQuiz(data, bus)
        val correct = quiz.questions[0].answerIndex
        answer(todayKey, 0, correct)
        assertEquals(AnswerQuizResult.AlreadyAnswered, answer(todayKey, 0, correct))
        assertEquals(GameConfig.NewUser.DIAMOND + GameConfig.Quiz.DIAMONDS_PER_CORRECT, diamond)
    }

    @Test
    fun `처음 푼 답만 미션 이벤트를 보낸다`() = runTest {
        val events = mutableListOf<GameEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { bus.events.collect { events += it } }
        val quiz = newLoadDailyQuiz(data)(today)
        val answer = newAnswerQuiz(data, bus)
        answer(todayKey, 0, quiz.questions[0].answerIndex)
        answer(todayKey, 0, quiz.questions[0].answerIndex)
        assertEquals(listOf<GameEvent>(GameEvent.QuizAnswered(correct = true)), events)
    }

    @Test
    fun `앱을 다시 켜도 같은 문제다`() = runTest {
        assertEquals(newLoadDailyQuiz(data)(today), newLoadDailyQuiz(data)(today))
    }

    @Test
    fun `낮에 부화해도 오늘 문제는 바뀌지 않는다`() = runTest {
        val before = newLoadDailyQuiz(data)(today)
        data.own("tyrannosaurus", "spinosaurus", "diplodocus") // 오늘 얻음
        assertEquals(before, newLoadDailyQuiz(data)(today))
    }

    @Test
    fun `문제를 보는 사이 자정이 지나면 어제 문제로는 답할 수 없다`() = runTest {
        val yesterdayKey = todayKey
        val quiz = newLoadDailyQuiz(data)(today)
        clock.advance(DAY_MILLIS)
        assertEquals(AnswerQuizResult.DayChanged, newAnswerQuiz(data, bus)(yesterdayKey, 0, quiz.questions[0].answerIndex))
        assertEquals(GameConfig.NewUser.DIAMOND, diamond)
    }

    @Test
    fun `자정이 지나면 퀴즈가 새로 바뀌고 다시 3문제를 풀 수 있다`() = runTest {
        newObserveTodayQuiz(data)().test {
            val first = awaitItem()
            assertEquals(GameConfig.Quiz.QUESTIONS_PER_DAY, first.remainingCount)
            val answer = newAnswerQuiz(data, bus)
            first.quiz.questions.forEachIndexed { i, q -> answer(first.quiz.dateKey, i, q.answerIndex) }
            runCurrent()
            assertEquals(0, expectMostRecentItem().remainingCount)

            clock.advance(GameDay.millisUntilNextDay(clock))
            testScheduler.advanceTimeBy(GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS + 1)
            val next = expectMostRecentItem()
            assertNotEquals(first.quiz.dateKey, next.quiz.dateKey)
            assertEquals(GameConfig.Quiz.QUESTIONS_PER_DAY, next.remainingCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ─── 완료 기준: 하루 최대 20다이아 ───

    @Test
    fun `하루에 퀴즈 6 + 미션 14 = 최대 20다이아를 받고 그 이상은 받지 못한다`() = runTest {
        val start = diamond
        val quiz = newLoadDailyQuiz(data)(today)
        val answer = newAnswerQuiz(data, bus)
        quiz.questions.forEachIndexed { i, q -> answer(todayKey, i, q.answerIndex) }
        assertEquals(6L, diamond - start)

        finishAll()
        val claim = newClaimMission(data)
        missions().forEach { claim(todayKey, it.slot) }
        newClaimDailyBonus(data)(todayKey)
        assertEquals(GameConfig.Mission.DAILY_FREE_DIAMOND_MAX, diamond - start)
        assertEquals(20L, diamond - start)

        // 다시 눌러도 더 받지 못한다.
        quiz.questions.forEachIndexed { i, q -> answer(todayKey, i, q.answerIndex) }
        missions().forEach { claim(todayKey, it.slot) }
        newClaimDailyBonus(data)(todayKey)
        assertEquals(20L, diamond - start)

        // 다음 날에는 다시 받을 수 있다.
        clock.advance(DAY_MILLIS)
        val nextQuiz = newLoadDailyQuiz(data)(today)
        answer(todayKey, 0, nextQuiz.questions[0].answerIndex)
        assertEquals(22L, diamond - start)
    }

    private companion object {
        const val DAY_MILLIS = 24 * 3_600_000L
    }
}
