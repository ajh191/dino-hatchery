package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.MilestoneRepository
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.domain.logic.RunMilestoneRules
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * 미니게임 로비(3.1)의 러닝 "다음 기록 목표" (FN-ECON-003). 최고 기록(한 번에 가장 멀리 달린 거리)과 달성한 단계를 함께 본다.
 * 결정(D-236): 기록 달성 보상이 생기기 전에 이미 넘은 단계는 막대가 가득 차 있고, 다음 판 정산 때 받는다(SettleRunnerGameUseCase).
 */
class ObserveRunGoalUseCase @Inject constructor(
    private val miniGameRecordRepository: MiniGameRecordRepository,
    private val milestoneRepository: MilestoneRepository,
) {
    operator fun invoke(): Flow<RunGoal> = combine(
        miniGameRecordRepository.bestScore(MiniGameType.RUNNER),
        milestoneRepository.achievedIds,
    ) { best, achieved -> RunMilestoneRules.goal(best, achieved) }
}
