package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.logic.HatchingEngine
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.testutil.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TapEggUseCaseTest {

    private val clock = FakeClock()
    private val tapEgg = TapEggUseCase(clock)

    /** 탭을 [count] 번 하고 마지막 진행과 결과 목록을 돌려준다. [intervalMillis] 마다 시계를 돌린다. */
    private fun tapMany(start: HatchProgress, count: Int, intervalMillis: Long): Pair<HatchProgress, List<TapResult>> {
        var p = start
        val results = List(count) {
            tapEgg(p).also { r ->
                if (r is TapResult.Applied) p = r.outcome.after
                clock.advance(intervalMillis)
            }
        }
        return p to results
    }

    @Test
    fun `같은 순간 25번 두드리면 20번만 차감된다`() {
        val (after, results) = tapMany(HatchingEngine.newProgress(EggGrade.COMMON), count = 25, intervalMillis = 0)

        assertEquals(80, after.remainingTaps)
        assertEquals(20, results.count { it is TapResult.Applied })
        assertEquals(5, results.count { it == TapResult.RateLimited })
    }

    @Test
    fun `초당 10번 속도로 100번 두드리면 100번째에 부화한다`() {
        val (after, results) = tapMany(HatchingEngine.newProgress(EggGrade.COMMON), count = 100, intervalMillis = 100)

        assertTrue(results.all { it is TapResult.Applied })
        assertTrue(after.isComplete)
        val hatchedAt = results.indexOfFirst { (it as TapResult.Applied).outcome.hatched }
        assertEquals(99, hatchedAt)
    }

    @Test
    fun `다 깬 알을 두드리면 무시하고 제한 횟수도 쓰지 않는다`() {
        val complete = HatchProgress(totalTaps = 100, remainingTaps = 0)
        repeat(20) { assertEquals(TapResult.AlreadyComplete, tapEgg(complete)) }

        // 같은 순간이지만 위 20번이 제한을 쓰지 않았으므로 20번 모두 받아들인다.
        val (_, results) = tapMany(HatchingEngine.newProgress(EggGrade.COMMON), count = 20, intervalMillis = 0)
        assertTrue(results.all { it is TapResult.Applied })
    }

    @Test
    fun `UseCase 인스턴스마다 제한 창이 따로다`() {
        val other = TapEggUseCase(clock)
        val p = HatchingEngine.newProgress(EggGrade.COMMON)
        repeat(20) { tapEgg(p) }

        assertEquals(TapResult.RateLimited, tapEgg(p))
        assertTrue(other(p) is TapResult.Applied)
    }
}
