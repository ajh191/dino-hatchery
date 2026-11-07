package com.dinohatchery.domain.logic

import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-MAIN-002: 탭 차감, 균열 단계(33% / 66%), 100% 부화. */
class HatchingEngineTest {

    private fun progress(total: Int, done: Int) = HatchProgress(totalTaps = total, remainingTaps = total - done)

    @Test
    fun `새 알은 등급별 필요 탭 수로 시작한다`() {
        assertEquals(HatchProgress(100, 100), HatchingEngine.newProgress(EggGrade.COMMON))
        assertEquals(HatchProgress(500, 500), HatchingEngine.newProgress(EggGrade.RARE))
        assertEquals(HatchProgress(10_000, 10_000), HatchingEngine.newProgress(EggGrade.LEGENDARY))
    }

    @Test
    fun `일반 알은 33탭째 균열1, 66탭째 균열2`() {
        assertEquals(CrackStage.NONE, progress(100, 0).crackStage)
        assertEquals(CrackStage.NONE, progress(100, 32).crackStage)
        assertEquals(CrackStage.CRACK_1, progress(100, 33).crackStage)
        assertEquals(CrackStage.CRACK_1, progress(100, 65).crackStage)
        assertEquals(CrackStage.CRACK_2, progress(100, 66).crackStage)
        assertEquals(CrackStage.CRACK_2, progress(100, 99).crackStage)
    }

    @Test
    fun `희귀 알과 전설 알도 33퍼센트와 66퍼센트에서 정확히 바뀐다`() {
        assertEquals(CrackStage.NONE, progress(500, 164).crackStage)
        assertEquals(CrackStage.CRACK_1, progress(500, 165).crackStage)
        assertEquals(CrackStage.CRACK_1, progress(500, 329).crackStage)
        assertEquals(CrackStage.CRACK_2, progress(500, 330).crackStage)

        assertEquals(CrackStage.NONE, progress(10_000, 3_299).crackStage)
        assertEquals(CrackStage.CRACK_1, progress(10_000, 3_300).crackStage)
        assertEquals(CrackStage.CRACK_1, progress(10_000, 6_599).crackStage)
        assertEquals(CrackStage.CRACK_2, progress(10_000, 6_600).crackStage)
    }

    @Test
    fun `탭 1번에 남은 탭이 1 줄어든다`() {
        val outcome = HatchingEngine.applyTaps(progress(100, 10), taps = 1)

        assertEquals(89, outcome.after.remainingTaps)
        assertEquals(1, outcome.appliedTaps)
        assertFalse(outcome.hatched)
        assertFalse(outcome.crackStageChanged)
    }

    @Test
    fun `균열 단계가 바뀌는 탭에서만 crackStageChanged 다`() {
        assertTrue(HatchingEngine.applyTaps(progress(100, 32), 1).crackStageChanged)
        assertFalse(HatchingEngine.applyTaps(progress(100, 33), 1).crackStageChanged)
        assertTrue(HatchingEngine.applyTaps(progress(100, 65), 1).crackStageChanged)
    }

    @Test
    fun `100퍼센트에 닿는 탭이 부화이고 그때는 균열 연출 대신 부화 연출이다`() {
        val outcome = HatchingEngine.applyTaps(progress(100, 99), 1)

        assertTrue(outcome.hatched)
        assertTrue(outcome.after.isComplete)
        assertFalse(outcome.crackStageChanged)
    }

    @Test
    fun `남은 탭보다 많이 차감하면 0에서 멈추고 부화한다`() {
        // 예: 부화 망치 200탭을 일반 알(남은 50)에 사용
        val outcome = HatchingEngine.applyTaps(progress(100, 50), taps = 200)

        assertEquals(0, outcome.after.remainingTaps)
        assertEquals(50, outcome.appliedTaps)
        assertTrue(outcome.hatched)
        assertFalse(outcome.crackStageChanged)
    }

    @Test
    fun `이미 부화한 알에 탭을 더해도 그대로이고 다시 부화하지 않는다`() {
        val outcome = HatchingEngine.applyTaps(progress(100, 100), 1)

        assertEquals(0, outcome.appliedTaps)
        assertFalse(outcome.hatched)
    }

    @Test
    fun `새 일반 알을 100번 두드리면 균열이 2번 바뀌고 100번째에 부화한다`() {
        var p = HatchingEngine.newProgress(EggGrade.COMMON)
        var crackChanges = 0
        var hatchedAt = -1
        for (tap in 1..100) {
            val outcome = HatchingEngine.applyTaps(p, 1)
            if (outcome.crackStageChanged) crackChanges++
            if (outcome.hatched) hatchedAt = tap
            p = outcome.after
        }

        assertEquals(2, crackChanges)
        assertEquals(100, hatchedAt)
        assertEquals(1f, p.fraction, 0f)
    }

    @Test
    fun `잘못된 값은 거부한다`() {
        assertThrows(IllegalArgumentException::class.java) { HatchingEngine.applyTaps(progress(100, 0), -1) }
        assertThrows(IllegalArgumentException::class.java) { HatchProgress(totalTaps = 0, remainingTaps = 0) }
        assertThrows(IllegalArgumentException::class.java) { HatchProgress(totalTaps = 100, remainingTaps = 101) }
        assertThrows(IllegalArgumentException::class.java) { HatchProgress(totalTaps = 100, remainingTaps = -1) }
    }
}
