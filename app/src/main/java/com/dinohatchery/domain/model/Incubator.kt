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
