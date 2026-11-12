package com.dinohatchery.domain.model

/**
 * 부화대 상태 (명세 6절 IncubatorEntity 의 도메인 모델). 부화대는 하나뿐이다.
 * [eggId] 가 null 이면 비어 있다.
 */
data class Incubator(
    val eggId: Long?,
    val grade: EggGrade?,
    val totalTaps: Int,
    val remainingTaps: Int,
    val autoHammerStartAt: Long?,
    val autoHammerEndAt: Long?,
    /** 오프라인 진행(자동 망치)을 마지막으로 정산한 시각. */
    val lastSettledAt: Long,
) {
    val isEmpty: Boolean get() = eggId == null

    /** 부화 중인 알의 진행 + 자동 망치 상태. 부화대가 비어 있으면 null. */
    fun progressSnapshot(): IncubatorProgress? {
        if (eggId == null || totalTaps <= 0) return null
        val start = autoHammerStartAt
        val end = autoHammerEndAt
        return IncubatorProgress(
            progress = HatchProgress(totalTaps = totalTaps, remainingTaps = remainingTaps.coerceIn(0, totalTaps)),
            autoHammer = if (start != null && end != null && end >= start) AutoHammerWindow(start, end) else null,
            settledAt = lastSettledAt,
        )
    }

    /** 같은 알에 [state] 를 반영한 부화대. */
    fun withProgress(state: IncubatorProgress): Incubator = copy(
        totalTaps = state.progress.totalTaps,
        remainingTaps = state.progress.remainingTaps,
        autoHammerStartAt = state.autoHammer?.startAt,
        autoHammerEndAt = state.autoHammer?.endAt,
        lastSettledAt = state.settledAt,
    )

    companion object {
        fun empty(now: Long): Incubator = Incubator(
            eggId = null,
            grade = null,
            totalTaps = 0,
            remainingTaps = 0,
            autoHammerStartAt = null,
            autoHammerEndAt = null,
            lastSettledAt = now,
        )
    }
}
