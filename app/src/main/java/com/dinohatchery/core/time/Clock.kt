package com.dinohatchery.core.time

import java.time.ZoneId
import javax.inject.Inject

/**
 * 테스트 가능한 시간 주입용 인터페이스 (코딩 규칙: System.currentTimeMillis 직접 호출 금지).
 * 오프라인 진행·탐험·광고 일일 초기화 등 시간 의존 로직은 모두 이 인터페이스를 주입받는다.
 */
interface Clock {
    /** 현재 시각 (epoch millis). */
    fun nowMillis(): Long

    /** 기기 로컬 시간대. 광고 횟수 자정 초기화의 기준. */
    fun zoneId(): ZoneId
}

/** 실제 기기 시계. 앱에서 System.currentTimeMillis 를 부르는 유일한 곳. */
class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}
