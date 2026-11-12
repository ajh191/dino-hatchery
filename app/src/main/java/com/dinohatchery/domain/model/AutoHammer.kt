package com.dinohatchery.domain.model

/**
 * 자동 망치가 켜져 있는 시간 `[startAt, endAt)` (FN-MAIN-004). 기기 시각(epoch ms)이라 앱이 꺼져 있어도 의미가 있다.
 * 명세 6절 IncubatorEntity.autoHammerStartAt / autoHammerEndAt 에 그대로 저장한다.
 */
data class AutoHammerWindow(
    val startAt: Long,
    val endAt: Long,
) {
    init {
        require(endAt >= startAt) { "자동 망치 종료 시각이 시작보다 빨라요: $startAt ~ $endAt" }
    }
}

/**
 * 부화대 알의 진행 + "자동 망치 탭이 [settledAt] 까지 [progress] 에 반영돼 있다" 는 시각.
 *
 * 자동 망치 탭은 시각만으로 계산되므로(AutoHammerEngine), 같은 알의 두 상태(화면 메모리와 DB 등)는
 * 정산 시각을 맞춘 뒤 비교할 수 있다. 메모리 탭 저장·아이템 사용·재진입 정산이 모두 이 값을 주고받는다.
 */
data class IncubatorProgress(
    val progress: HatchProgress,
    /** null 이면 자동 망치가 꺼져 있다(안 썼거나 끝났다). */
    val autoHammer: AutoHammerWindow?,
    /** 명세 6절 IncubatorEntity.lastSettledAt. */
    val settledAt: Long,
)
