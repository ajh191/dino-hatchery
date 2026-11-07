package com.dinohatchery.testutil

import com.dinohatchery.core.time.Clock
import java.time.ZoneId

/** 테스트에서 시간을 직접 정하는 Clock. */
class FakeClock(
    var now: Long = 1_700_000_000_000L,
    private val zone: ZoneId = ZoneId.of("Asia/Seoul"),
) : Clock {
    override fun nowMillis(): Long = now
    override fun zoneId(): ZoneId = zone
}
