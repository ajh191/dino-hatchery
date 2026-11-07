package com.dinohatchery.core.time

import java.time.ZoneId
import javax.inject.Inject

/**
 * 테스트 가능한 시간 주입용 인터페이스 (코딩 규칙: System.currentTimeMillis 직접 호출 금지).
 * 오프라인 진행·탐험·광고 일일 초기화 등 시간 의존 로직은 모두 이 인터페이스를 주입받는다.
 */
interface Clock {
    /** 현재 시각 (epoch millis). 저장하는 시각(획득 시각, 탐험 시작 등)에 쓴다. */
    fun nowMillis(): Long

    /** 기기 로컬 시간대. 광고 횟수 자정 초기화의 기준. */
    fun zoneId(): ZoneId

    /**
     * 기기가 켜진 뒤 흐른 시간(ms, 단조 증가). 탭 속도 제한처럼 짧은 간격을 잴 때 쓴다.
     * 결정: 사용자가 기기 시계를 바꿔도 간격 측정이 흔들리지 않도록 벽시계(nowMillis)와 분리한다.
     * 저장하면 안 된다(재부팅하면 0부터 다시 센다).
     */
    fun elapsedRealtimeMillis(): Long
}

/** 실제 기기 시계. 앱에서 System.currentTimeMillis 를 부르는 유일한 곳. */
class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
    override fun elapsedRealtimeMillis(): Long = android.os.SystemClock.elapsedRealtime()
}
