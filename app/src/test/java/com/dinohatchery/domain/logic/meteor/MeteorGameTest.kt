package com.dinohatchery.domain.logic.meteor

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.MeteorRunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-GAME-002 규칙: 15초, 단단함 120, 탭 1 = 1, 1초 20회 제한, 균열 3단계, 쉬는 시간 제외. */
class MeteorGameTest {

    private val game = MeteorGame()

    /** 시각 [start] 부터 [interval] ms 간격으로 [count] 번 두드리고, 마지막 결과를 돌려준다. */
    private fun MeteorGame.tapEvery(count: Int, start: Long = 0L, interval: Long = TAP_INTERVAL): MeteorTapResult {
        var last: MeteorTapResult = MeteorTapResult.Ignored
        repeat(count) { i -> last = tap(start + i * interval) }
        return last
    }

    /** [from] 부터 [to] 까지 16ms 프레임으로 시간을 흘린다. */
    private fun MeteorGame.framesUntil(from: Long, to: Long) {
        var t = from
        while (t < to) {
            t = minOf(t + FRAME, to)
            advance(t)
        }
    }

    @Test
    fun `처음 값은 명세대로 15초와 단단함 120 이다`() {
        assertEquals(15_000L, game.timeLimitMillis)
        assertEquals(120, game.durability)
        assertEquals(120, game.remainingDurability)
        assertEquals(15_000L, game.remainingMillis)
        assertEquals(CrackStage.NONE, game.crackStage)
        assertEquals(MeteorPhase.READY, game.phase)
    }

    @Test
    fun `첫 탭 전에는 시간이 흐르지 않는다`() {
        game.advance(5_000L)

        assertEquals(15_000L, game.remainingMillis)
        assertFalse(game.hasStarted)
    }

    @Test
    fun `첫 탭에 시간이 흐르기 시작하고 그 탭도 1 로 센다`() {
        val result = game.tap(1_000L)

        assertEquals(MeteorTapResult.Hit(crackStageChanged = false), result)
        assertEquals(119, game.remainingDurability)
        assertEquals(MeteorPhase.PLAYING, game.phase)
        assertTrue(game.hasStarted)

        game.framesUntil(1_000L, 2_000L)
        assertEquals(14_000L, game.remainingMillis)
    }

    @Test
    fun `최근 1초 안에 20번을 넘는 탭은 무시한다`() {
        game.tapEvery(count = 20, interval = 10L) // 0~190ms 에 20번

        assertEquals(MeteorTapResult.Ignored, game.tap(500L))
        assertEquals(100, game.remainingDurability)

        // 첫 탭에서 1초가 지나면 다시 받는다.
        assertTrue(game.tap(1_000L) is MeteorTapResult.Hit)
        assertEquals(99, game.remainingDurability)
    }

    @Test
    fun `같은 순간 여러 손가락 탭도 각각 1 로 센다`() {
        game.tap(0L)
        game.tap(0L)
        game.tap(0L)

        assertEquals(117, game.remainingDurability)
    }

    @Test
    fun `균열은 40번째 탭에 1단계, 80번째 탭에 2단계로 바뀐다`() {
        game.tapEvery(count = 39)
        assertEquals(CrackStage.NONE, game.crackStage)

        assertEquals(MeteorTapResult.Hit(crackStageChanged = true), game.tap(39 * TAP_INTERVAL))
        assertEquals(CrackStage.CRACK_1, game.crackStage)
        assertEquals(MeteorTapResult.Hit(crackStageChanged = false), game.tap(40 * TAP_INTERVAL))

        game.tapEvery(count = 38, start = 41 * TAP_INTERVAL) // 79번째까지
        assertEquals(CrackStage.CRACK_1, game.crackStage)
        assertEquals(MeteorTapResult.Hit(crackStageChanged = true), game.tap(79 * TAP_INTERVAL))
        assertEquals(CrackStage.CRACK_2, game.crackStage)
    }

    @Test
    fun `제한 시간 안에 120번 두드리면 부서지고 걸린 시간이 기록된다`() {
        val last = game.tapEvery(count = 120) // 0, 100, …, 11,900ms

        assertEquals(MeteorTapResult.Broken, last)
        assertEquals(MeteorPhase.BROKEN, game.phase)
        assertEquals(0, game.remainingDurability)
        assertEquals(
            MeteorRunResult(broken = true, durability = 120, remainingDurability = 0, playedMillis = 11_900L),
            game.result(),
        )
        assertEquals(11_900L, game.result().clearMillis)
    }

    @Test
    fun `부순 뒤의 탭과 시간은 무시한다`() {
        game.tapEvery(count = 120)

        assertEquals(MeteorTapResult.Ignored, game.tap(12_000L))
        assertFalse(game.advance(20_000L))
        assertEquals(11_900L, game.playedMillis)
    }

    @Test
    fun `15초가 지나면 못 부수고 끝난다`() {
        game.tapEvery(count = 50) // 0 ~ 4,900ms

        game.framesUntil(4_900L, 15_000L)

        assertEquals(MeteorPhase.TIME_UP, game.phase)
        assertEquals(0L, game.remainingMillis)
        assertEquals(
            MeteorRunResult(broken = false, durability = 120, remainingDurability = 70, playedMillis = 15_000L),
            game.result(),
        )
        assertEquals(null, game.result().clearMillis)
    }

    @Test
    fun `시간이 다 된 순간의 탭은 세지 않는다`() {
        game.tap(0L)
        game.framesUntil(0L, 14_990L)
        assertEquals(MeteorPhase.PLAYING, game.phase)

        val result = game.tap(15_000L)

        assertEquals(MeteorTapResult.TimeUp, result)
        assertEquals(119, game.remainingDurability)
        assertEquals(MeteorPhase.TIME_UP, game.phase)
    }

    @Test
    fun `마지막 한 번이 제한 시간 직전이면 성공이다`() {
        // 0ms 부터 10번씩 1초마다: 0~9 (0s), 1,000~1,009 … → 120번째 탭은 11,009ms. 시간 막대도 그 사이 흐른다.
        var t = 0L
        var result: MeteorTapResult = MeteorTapResult.Ignored
        repeat(12) { second ->
            game.framesUntil(t, second * 1_000L)
            t = second * 1_000L
            repeat(10) { i -> result = game.tap(t + i) }
        }

        assertEquals(MeteorTapResult.Broken, result)
        assertEquals(11_009L, game.result().clearMillis)
    }

    @Test
    fun `화면이 멈췄다 돌아와도 한 번에 0점1초까지만 흐른다`() {
        game.tap(0L)

        game.advance(5_000L) // 5초 동안 프레임이 없었다(버벅임)

        assertEquals(GameConfig.Meteor.TIME_LIMIT_MILLIS - GameConfig.Meteor.MAX_STEP_MILLIS, game.remainingMillis)
    }

    @Test
    fun `쉬는 동안은 시간이 흐르지 않고 이어 할 때는 다음 탭부터 다시 흐른다`() {
        game.tap(0L)
        game.framesUntil(0L, 3_000L)
        game.pause(3_000L)
        assertEquals(MeteorPhase.PAUSED, game.phase)

        game.advance(60_000L)
        assertEquals(MeteorTapResult.Ignored, game.tap(60_000L))
        assertEquals(12_000L, game.remainingMillis)
        assertEquals(119, game.remainingDurability)

        game.resume()
        assertEquals(MeteorPhase.READY, game.phase)
        assertTrue(game.hasStarted)
        game.advance(70_000L) // 누르기 전에는 흐르지 않는다
        assertEquals(12_000L, game.remainingMillis)

        game.tap(80_000L)
        game.framesUntil(80_000L, 81_000L)
        assertEquals(11_000L, game.remainingMillis)
        assertEquals(118, game.remainingDurability)
    }

    @Test
    fun `멈추는 순간 시간이 다 됐으면 쉬지 않고 끝난다`() {
        game.tap(0L)
        game.framesUntil(0L, 14_950L)

        game.pause(15_050L)

        assertEquals(MeteorPhase.TIME_UP, game.phase)
    }

    @Test(expected = IllegalStateException::class)
    fun `끝나기 전에는 결과를 만들 수 없다`() {
        game.tap(0L)
        game.result()
    }

    private companion object {
        const val TAP_INTERVAL = 100L // 1초에 10번(제한 20번 아래)
        const val FRAME = 16L
    }
}
