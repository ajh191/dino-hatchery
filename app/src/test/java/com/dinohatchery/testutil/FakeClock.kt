package com.dinohatchery.testutil

import com.dinohatchery.core.time.Clock
import java.time.ZoneId

/** 테스트에서 시간을 직접 정하는 Clock. [now] 는 벽시계, [elapsed] 는 단조 증가 시계. */
class FakeClock(
    var now: Long = 1_700_000_000_000L,
    var elapsed: Long = 0L,
    private val zone: ZoneId = ZoneId.of("Asia/Seoul"),
) : Clock {
    override fun nowMillis(): Long = now
    override fun zoneId(): ZoneId = zone
    override fun elapsedRealtimeMillis(): Long = elapsed

    /** 두 시계를 함께 앞으로 돌린다. */
    fun advance(millis: Long) {
        now += millis
        elapsed += millis
    }
}
