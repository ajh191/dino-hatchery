package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.AutoHammerWindow
import com.dinohatchery.domain.model.IncubatorProgress

/**
 * 자동 망치 계산 (FN-MAIN-004). 상태 없는 순수 계산이라 앱 안(화면 메모리)과 밖(재진입 정산·알림)이 같은 규칙을 쓴다.
 *
 * 핵심: 자동 망치가 친 횟수는 "시작 시각부터 흐른 시간" 만으로 정해진다.
 * `친 횟수(t) = ⌊(t − 시작) × 초당 탭 / 1000⌋` (시작 전 0, 끝난 뒤 최대 300).
 * 그래서 0.2초마다 나눠 정산하든 앱을 끄고 30초 뒤 한 번에 정산하든 결과가 같고, 같은 탭을 두 번 세지 않는다.
 *
 * - 결정: 정산 시각은 뒤로 가지 않는다. 기기 시계를 뒤로 돌리면 그 시각을 다시 지날 때까지 자동 망치가 멈춰 있고,
 *   앞으로 돌려도 자동 망치 하나가 깎는 양은 최대 [GameConfig.Accelerator.AUTO_HAMMER_MAX_TAPS] 다.
 * - 사용자 탭 제한(1초 20회)과는 별개로 합산된다.
 */
object AutoHammerEngine {

    private const val MILLIS_PER_SECOND = 1_000L
    private val TAPS_PER_SECOND = GameConfig.Accelerator.AUTO_HAMMER_TAPS_PER_SECOND.toLong()

    /** [now] 에 켠 자동 망치. */
    fun windowStartingAt(now: Long): AutoHammerWindow =
        AutoHammerWindow(startAt = now, endAt = now + GameConfig.Accelerator.AUTO_HAMMER_DURATION_MILLIS)

    /** 자동 망치가 시작부터 [time] 까지 친 횟수. */
    fun ticksAt(window: AutoHammerWindow, time: Long): Int {
        val elapsed = time.coerceIn(window.startAt, window.endAt) - window.startAt
        return (elapsed * TAPS_PER_SECOND / MILLIS_PER_SECOND).toInt()
    }

    /** [from] 다음부터 [to] 까지 자동 망치가 친 횟수. 꺼져 있거나 시간이 거꾸로면 0. */
    fun tapsBetween(window: AutoHammerWindow?, from: Long, to: Long): Int {
        if (window == null || to <= from) return 0
        return ticksAt(window, to) - ticksAt(window, from)
    }

    /**
     * [now] 까지 자동 망치 탭을 반영한다. 끝난 자동 망치는 지운다(null).
     * 자동 망치가 꺼져 있으면 그대로 돌려준다.
     */
    fun settle(state: IncubatorProgress, now: Long): IncubatorProgress {
        val window = state.autoHammer ?: return state
        val at = maxOf(state.settledAt, now)
        val taps = tapsBetween(window, state.settledAt, at)
        return IncubatorProgress(
            progress = HatchingEngine.applyTaps(state.progress, taps).after,
            autoHammer = window.takeIf { at < it.endAt },
            settledAt = at,
        )
    }

    /**
     * 같은 알의 두 진행 상태를 합친다. 더 늦은 정산 시각으로 둘 다 맞춘 뒤 더 많이 깬 쪽을 따른다.
     *
     * 결정: "남은 탭은 줄어들기만 한다"(D-050)를 자동 망치까지 넓힌 규칙이다. 화면 메모리(사용자 탭 + 자동 망치)와
     * DB(재진입 정산·아이템 사용)가 서로 다른 시각까지 정산돼 있어도 자동 망치 탭을 두 번 빼거나 사용자 탭을 잃지 않는다.
     * 순서와 상관없이 같은 결과(교환·멱등)라 늦게 도착한 저장이나 DB 변경이 섞여도 안전하다.
     * 자동 망치는 둘 중 더 늦게 켠 것을 따르고, 맞춘 시각에 이미 끝났으면 지운다.
     */
    fun merge(a: IncubatorProgress, b: IncubatorProgress): IncubatorProgress {
        require(a.progress.totalTaps == b.progress.totalTaps) { "다른 알의 진행은 합칠 수 없어요" }
        val at = maxOf(a.settledAt, b.settledAt)
        val remaining = minOf(a.remainingAt(at), b.remainingAt(at))
        val window = listOfNotNull(a.autoHammer, b.autoHammer)
            .maxByOrNull { it.startAt }
            ?.takeIf { at < it.endAt }
        return IncubatorProgress(
            progress = a.progress.copy(remainingTaps = remaining),
            autoHammer = window,
            settledAt = at,
        )
    }

    /**
     * 자동 망치만으로 알을 다 깨는 시각(epoch ms). 부화 완료 알림(WorkManager)을 이 시각에 예약한다.
     * 자동 망치가 꺼져 있거나, 끝날 때까지 다 못 깨거나, 이미 다 깼으면 null.
     */
    fun completionTimeMillis(state: IncubatorProgress): Long? {
        val window = state.autoHammer ?: return null
        val remaining = state.progress.remainingTaps
        if (remaining <= 0) return null
        val targetTicks = ticksAt(window, state.settledAt).toLong() + remaining
        if (targetTicks > ticksAt(window, window.endAt)) return null
        // ticksAt(t) ≥ target  ⇔  (t − 시작) × 초당 탭 ≥ target × 1000
        return window.startAt + ceilDiv(targetTicks * MILLIS_PER_SECOND, TAPS_PER_SECOND)
    }

    /** 자동 망치가 [time] 기준으로 몇 초 더 치는지(올림). 화면의 "45초" 표시용. */
    fun secondsLeft(window: AutoHammerWindow, time: Long): Int {
        val leftMillis = window.endAt - time.coerceIn(window.startAt, window.endAt)
        return ceilDiv(leftMillis, MILLIS_PER_SECOND).toInt()
    }

    private fun IncubatorProgress.remainingAt(time: Long): Int =
        (progress.remainingTaps - tapsBetween(autoHammer, settledAt, time)).coerceAtLeast(0)

    private fun ceilDiv(a: Long, b: Long): Long = (a + b - 1) / b
}
