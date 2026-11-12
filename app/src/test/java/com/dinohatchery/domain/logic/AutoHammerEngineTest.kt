package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.AutoHammerWindow
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.IncubatorProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-MAIN-004 자동 망치: 시각만으로 정해지는 차감 수, 오프라인 정산, 메모리·DB 병합, 부화 예정 시각. */
class AutoHammerEngineTest {

    private val start = 1_700_000_000_000L
    private val window = AutoHammerEngine.windowStartingAt(start)

    /** 희귀 알(500탭)에 [start] 에 켠 자동 망치. */
    private fun rare(remaining: Int = 500, settledAt: Long = start, hammer: AutoHammerWindow? = window) =
        IncubatorProgress(HatchProgress(totalTaps = 500, remainingTaps = remaining), hammer, settledAt)

    @Test
    fun `자동 망치는 60초 동안 켜진다`() {
        assertEquals(start + 60_000L, window.endAt)
    }

    @Test
    fun `친 횟수는 시작부터 흐른 시간으로 정해진다 - 0점2초마다 1번, 1초에 5번, 최대 300번`() {
        assertEquals(0, AutoHammerEngine.ticksAt(window, start))
        assertEquals(0, AutoHammerEngine.ticksAt(window, start + 199))
        assertEquals(1, AutoHammerEngine.ticksAt(window, start + 200))
        assertEquals(5, AutoHammerEngine.ticksAt(window, start + 1_000))
        assertEquals(300, AutoHammerEngine.ticksAt(window, start + 60_000))
        assertEquals(300, AutoHammerEngine.ticksAt(window, start + 3_600_000)) // 한 시간 뒤에도 300
        assertEquals(0, AutoHammerEngine.ticksAt(window, start - 5_000)) // 시작 전
        assertEquals(GameConfig.Accelerator.AUTO_HAMMER_MAX_TAPS, AutoHammerEngine.ticksAt(window, window.endAt))
    }

    @Test
    fun `완료 기준 - 켜고 30초 뒤 한 번에 정산하면 150탭이 줄어 있다`() {
        val settled = AutoHammerEngine.settle(rare(), now = start + 30_000)

        assertEquals(350, settled.progress.remainingTaps)
        assertEquals(start + 30_000, settled.settledAt)
        assertEquals(window, settled.autoHammer) // 아직 30초 더 친다
    }

    @Test
    fun `0점2초마다 나눠 정산해도 한 번에 정산한 것과 같다 - 두 번 세지 않는다`() {
        var state = rare()
        repeat(150) { i -> state = AutoHammerEngine.settle(state, now = start + (i + 1) * 200L) }

        assertEquals(AutoHammerEngine.settle(rare(), start + 30_000), state)
    }

    @Test
    fun `들쭉날쭉한 간격으로 나눠도 결과가 같다`() {
        var state = rare()
        listOf(130L, 950L, 4_321L, 10_007L, 29_999L, 30_000L).forEach { state = AutoHammerEngine.settle(state, start + it) }

        assertEquals(350, state.progress.remainingTaps)
    }

    @Test
    fun `끝난 자동 망치는 지워지고 300탭까지만 깎는다`() {
        val settled = AutoHammerEngine.settle(rare(), now = start + 10 * 60_000L)

        assertEquals(200, settled.progress.remainingTaps)
        assertNull(settled.autoHammer)
        // 다시 정산해도 더 깎지 않는다.
        assertEquals(settled, AutoHammerEngine.settle(settled, start + 20 * 60_000L))
    }

    @Test
    fun `남은 탭보다 많이 칠 시간이 지나도 0 에서 멈춘다`() {
        val settled = AutoHammerEngine.settle(rare(remaining = 40), now = start + 30_000)

        assertEquals(0, settled.progress.remainingTaps)
        assertTrue(settled.progress.isComplete)
    }

    @Test
    fun `자동 망치가 꺼져 있으면 아무것도 바뀌지 않는다`() {
        val idle = rare(hammer = null)
        assertEquals(idle, AutoHammerEngine.settle(idle, start + 30_000))
    }

    @Test
    fun `기기 시계를 뒤로 돌리면 깎지 않고 정산 시각도 뒤로 가지 않는다`() {
        val at10s = AutoHammerEngine.settle(rare(), start + 10_000) // 50탭

        val rolledBack = AutoHammerEngine.settle(at10s, start + 2_000)
        assertEquals(at10s, rolledBack)

        // 시계가 다시 앞으로 오면 10초 이후 분만 깎는다.
        assertEquals(400, AutoHammerEngine.settle(rolledBack, start + 20_000).progress.remainingTaps)
    }

    // ─── merge: 화면 메모리 + DB ───

    @Test
    fun `메모리의 사용자 탭과 DB 의 늦은 정산을 합쳐도 둘 다 남는다`() {
        // 메모리: 2초까지 자동 망치(10탭) + 사용자 탭 7번 = 483
        val memory = rare(remaining = 483, settledAt = start + 2_000)
        // DB: 메모리 저장 전에 재진입 정산으로 30초까지 자동 망치만(150탭) = 350
        val db = rare(remaining = 350, settledAt = start + 30_000)

        val merged = AutoHammerEngine.merge(memory, db)

        // 30초 기준으로 맞추면 메모리 = 483 − 140 = 343 → 사용자 탭 7번이 살아 있다.
        assertEquals(343, merged.progress.remainingTaps)
        assertEquals(start + 30_000, merged.settledAt)
        assertEquals(window, merged.autoHammer)
    }

    @Test
    fun `합치기는 순서와 상관없고 여러 번 해도 같다`() {
        val a = rare(remaining = 483, settledAt = start + 2_000)
        val b = rare(remaining = 350, settledAt = start + 30_000)

        assertEquals(AutoHammerEngine.merge(a, b), AutoHammerEngine.merge(b, a))
        val once = AutoHammerEngine.merge(a, b)
        assertEquals(once, AutoHammerEngine.merge(once, b))
        assertEquals(once, AutoHammerEngine.merge(once, a))
    }

    @Test
    fun `늦게 도착한 오래된 진행은 무시된다`() {
        val newer = rare(remaining = 300, settledAt = start + 20_000)
        val stale = rare(remaining = 495, settledAt = start + 1_000) // 20초 기준 495 − 95 = 400 > 300

        assertEquals(newer, AutoHammerEngine.merge(newer, stale))
    }

    @Test
    fun `자동 망치를 모르는 오래된 진행과 합쳐도 새로 켠 자동 망치가 남는다`() {
        val beforeHammer = rare(remaining = 480, settledAt = start - 5_000, hammer = null)
        val justStarted = rare(remaining = 480, settledAt = start)

        val merged = AutoHammerEngine.merge(justStarted, beforeHammer)
        assertEquals(window, merged.autoHammer)
        assertEquals(480, merged.progress.remainingTaps)
    }

    @Test
    fun `맞춘 시각에 이미 끝난 자동 망치는 지운다`() {
        val running = rare(remaining = 400, settledAt = start + 20_000)
        val afterEnd = rare(remaining = 200, settledAt = start + 61_000, hammer = null)

        val merged = AutoHammerEngine.merge(running, afterEnd)
        assertNull(merged.autoHammer)
        assertEquals(200, merged.progress.remainingTaps)
    }

    // ─── 부화 예정 시각 (알림) ───

    @Test
    fun `남은 100탭은 켜고 20초 뒤에 다 깨진다`() {
        val at = AutoHammerEngine.completionTimeMillis(rare(remaining = 100))

        assertEquals(start + 20_000, at)
        assertEquals(100, AutoHammerEngine.ticksAt(window, at!!))
        assertEquals(99, AutoHammerEngine.ticksAt(window, at - 1))
    }

    @Test
    fun `이미 정산한 만큼을 빼고 남은 탭으로 계산한다`() {
        // 10초까지 정산(50탭)한 뒤 남은 37탭 → 87번째 탭 = 17.4초
        val at = AutoHammerEngine.completionTimeMillis(rare(remaining = 37, settledAt = start + 10_000))

        assertEquals(start + 17_400, at)
    }

    @Test
    fun `지속시간 안에 다 못 깨거나 꺼져 있으면 예정 시각이 없다`() {
        assertNull(AutoHammerEngine.completionTimeMillis(rare(remaining = 301)))
        assertNotNull(AutoHammerEngine.completionTimeMillis(rare(remaining = 300)))
        assertNull(AutoHammerEngine.completionTimeMillis(rare(remaining = 50, hammer = null)))
        assertNull(AutoHammerEngine.completionTimeMillis(rare(remaining = 0)))
    }

    @Test
    fun `남은 초는 올림으로 보여 준다`() {
        assertEquals(60, AutoHammerEngine.secondsLeft(window, start))
        assertEquals(60, AutoHammerEngine.secondsLeft(window, start + 1))
        assertEquals(45, AutoHammerEngine.secondsLeft(window, start + 15_000))
        assertEquals(1, AutoHammerEngine.secondsLeft(window, start + 59_999))
        assertEquals(0, AutoHammerEngine.secondsLeft(window, start + 60_000))
    }
}
