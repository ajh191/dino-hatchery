package com.dinohatchery.domain.model

import com.dinohatchery.domain.logic.HatchingEngine

/** 알 균열 단계 (FN-MAIN-002). 100% 는 균열이 아니라 부화라서 [HatchProgress.isComplete] 로 따로 본다. */
enum class CrackStage { NONE, CRACK_1, CRACK_2 }

/** 부화 중인 알의 탭 진행 상태. 값 객체라 바꿀 때는 [HatchingEngine] 이 새 객체를 만든다. */
data class HatchProgress(
    val totalTaps: Int,
    val remainingTaps: Int,
) {
    init {
        require(totalTaps > 0) { "전체 탭은 1 이상이어야 해요: $totalTaps" }
        require(remainingTaps in 0..totalTaps) { "남은 탭은 0~$totalTaps 사이여야 해요: $remainingTaps" }
    }

    val doneTaps: Int get() = totalTaps - remainingTaps
    val isComplete: Boolean get() = remainingTaps == 0
    val crackStage: CrackStage get() = HatchingEngine.crackStageOf(this)

    /** 0.0~1.0. 게이지 표시용. */
    val fraction: Float get() = doneTaps.toFloat() / totalTaps
}

/** 탭(또는 가속 아이템)을 적용한 결과. 화면 연출(흔들림·효과음)과 부화 시작 판단에 쓴다. */
data class TapOutcome(
    val before: HatchProgress,
    val after: HatchProgress,
) {
    val appliedTaps: Int get() = before.remainingTaps - after.remainingTaps

    /** 이번 적용으로 100% 에 도달했는지. */
    val hatched: Boolean get() = after.isComplete && !before.isComplete

    /**
     * 균열 단계가 바뀌었는지 → 강한 흔들림 + 별도 효과음.
     * 결정: 같은 탭에서 부화까지 했으면 부화 연출이 우선이라 false.
     */
    val crackStageChanged: Boolean get() = !hatched && after.crackStage != before.crackStage

    /** 이번 적용으로 들어선 균열 단계(균열 소리 egg_crack_1·2 를 고른다). 안 바뀌었으면 null. */
    fun newCrackStage(): CrackStage? = if (crackStageChanged) after.crackStage else null
}
