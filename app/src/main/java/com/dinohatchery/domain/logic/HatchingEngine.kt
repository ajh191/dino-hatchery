package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.TapOutcome

/**
 * 탭 차감·균열 단계·완료 판정 (FN-MAIN-002). 상태가 없는 순수 계산이다.
 * 자동 망치·부화 물약·부화 망치(FN-MAIN-004)도 [applyTaps] 로 같은 규칙을 따른다.
 */
object HatchingEngine {

    fun newProgress(grade: EggGrade): HatchProgress {
        val taps = GameConfig.Egg.requiredTaps(grade)
        return HatchProgress(totalTaps = taps, remainingTaps = taps)
    }

    /**
     * 진행률 33% 이상 균열1, 66% 이상 균열2.
     * 결정: 부동소수 오차 없이 경계가 정확하도록 "완료 탭 × 100 ≥ 기준% × 전체 탭" 정수 비교를 쓴다
     * (일반 알 100탭: 33탭째 균열1, 66탭째 균열2).
     */
    fun crackStageOf(progress: HatchProgress): CrackStage {
        val donePercentScaled = progress.doneTaps.toLong() * GameConfig.Egg.HATCH_PERCENT
        val total = progress.totalTaps.toLong()
        return when {
            donePercentScaled >= GameConfig.Egg.CRACK_STAGE_2_PERCENT * total -> CrackStage.CRACK_2
            donePercentScaled >= GameConfig.Egg.CRACK_STAGE_1_PERCENT * total -> CrackStage.CRACK_1
            else -> CrackStage.NONE
        }
    }

    /** [taps] 만큼 차감한다. 남은 탭보다 많으면 0 에서 멈춘다. 이미 부화한 알은 그대로. */
    fun applyTaps(progress: HatchProgress, taps: Int): TapOutcome {
        require(taps >= 0) { "차감할 탭은 음수일 수 없어요: $taps" }
        val after = progress.copy(remainingTaps = (progress.remainingTaps - taps).coerceAtLeast(0))
        return TapOutcome(before = progress, after = after)
    }
}
