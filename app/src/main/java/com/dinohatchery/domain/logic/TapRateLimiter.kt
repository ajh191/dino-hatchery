package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig

/**
 * 매크로 방지 탭 속도 제한 (FN-MAIN-001). 운석 부수기(FN-GAME-002)에도 같은 규칙으로 쓴다.
 *
 * 슬라이딩 윈도우: 지금 시각 기준 최근 [windowMillis] 안에 받아들인 탭이 [maxTaps] 개면 새 탭은 무시한다.
 * (고정 구간이 아니라 매 탭마다 창이 따라 움직이므로 구간 경계에서 제한의 2배가 몰리는 일이 없다.)
 *
 * - 결정: 무시한 탭은 창에 넣지 않는다. 아이가 신나서 계속 연타해도 1초가 지나면 다시 반응하게 하려는 것.
 * - 멀티터치 동시 입력은 같은 시각의 탭 여러 개로 들어오며, 각각 1회로 세고 같은 제한을 받는다.
 * - 시각은 단조 증가 시계(Clock.elapsedRealtimeMillis)를 넣어야 한다.
 * - 스레드 안전하지 않다. 한 화면(메인 스레드)에서만 쓴다.
 */
class TapRateLimiter(
    private val maxTaps: Int = GameConfig.TapLimit.MAX_TAPS_PER_WINDOW,
    private val windowMillis: Long = GameConfig.TapLimit.WINDOW_MILLIS,
) {
    init {
        require(maxTaps > 0) { "maxTaps 는 1 이상이어야 해요: $maxTaps" }
        require(windowMillis > 0) { "windowMillis 는 0 보다 커야 해요: $windowMillis" }
    }

    /** 받아들인 탭 시각들 (오래된 것부터). 크기는 최대 [maxTaps]. */
    private val acceptedAt = ArrayDeque<Long>(maxTaps)

    /** 탭을 받아들이면 true, 제한에 걸려 무시하면 false. */
    fun tryAcquire(nowMillis: Long): Boolean {
        while (acceptedAt.isNotEmpty() && nowMillis - acceptedAt.first() >= windowMillis) {
            acceptedAt.removeFirst()
        }
        if (acceptedAt.size >= maxTaps) return false
        acceptedAt.addLast(nowMillis)
        return true
    }

    fun reset() = acceptedAt.clear()
}
