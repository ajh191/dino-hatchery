package com.dinohatchery.domain.logic

import kotlin.math.floor

/**
 * 고정 타임스텝 누산기 (FN-GAME-001). 화면 프레임 간격이 들쭉날쭉해도 물리는 항상 [stepSeconds] 씩 진행한다.
 * → 60Hz·90Hz·120Hz 기기에서 점프 높이와 장애물 판정이 똑같다.
 *
 * 사용: 프레임마다 [advance] 가 돌려준 횟수만큼 물리를 한 스텝씩 돌리고, 그릴 때는 [alpha] 로
 * "직전 스텝 ~ 현재 스텝" 사이를 보간한다(남은 시간이 스텝보다 짧아도 움직임이 끊기지 않는다).
 *
 * @param maxFrameSeconds 한 프레임 간격의 상한. 앱이 잠깐 멈췄다 돌아와도 그만큼만 진행한다.
 */
class FixedTimestep(
    private val stepSeconds: Double,
    private val maxFrameSeconds: Double,
) {
    private var lastFrameNanos: Long = NO_FRAME
    private var accumulator = 0.0

    /** 그릴 때 쓰는 보간 비율(0 이상 1 미만): 0 = 직전 스텝, 1 에 가까울수록 현재 스텝. */
    val alpha: Double get() = (accumulator / stepSeconds).coerceIn(0.0, 1.0)

    /** 일시정지·재시작 후 첫 프레임은 기준 시각만 잡는다 → 쉬는 동안 흐른 시간을 몰아서 계산하지 않는다. */
    fun reset() {
        lastFrameNanos = NO_FRAME
        accumulator = 0.0
    }

    /** 이번 프레임에 돌려야 하는 물리 스텝 수. */
    fun advance(frameTimeNanos: Long): Int {
        if (lastFrameNanos == NO_FRAME) {
            lastFrameNanos = frameTimeNanos
            return 0
        }
        val frameSeconds = ((frameTimeNanos - lastFrameNanos) / NANOS_PER_SECOND).coerceIn(0.0, maxFrameSeconds)
        lastFrameNanos = frameTimeNanos
        accumulator += frameSeconds
        // 1/60초 프레임이 1/120초 스텝의 1.9999… 배로 계산돼 한 스텝이 빠지지 않도록 아주 작은 여유를 둔다.
        val steps = floor(accumulator / stepSeconds + EPSILON).toInt()
        accumulator = (accumulator - steps * stepSeconds).coerceAtLeast(0.0)
        return steps
    }

    private companion object {
        const val NO_FRAME = Long.MIN_VALUE
        const val NANOS_PER_SECOND = 1_000_000_000.0
        const val EPSILON = 1e-6
    }
}
