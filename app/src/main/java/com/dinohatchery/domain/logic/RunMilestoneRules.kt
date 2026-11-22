package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.RunGoal
import com.dinohatchery.domain.model.RunMilestone

/**
 * [FN-ECON-003] 러닝 기록 달성 판정 (순수 Kotlin).
 * - 판정은 한 번의 러닝에서 실제로 달린 거리다(DISTANCE_BONUS 같은 보상 배율은 쓰지 않는다).
 * - 한 번에 여러 단계를 넘으면 모두 준다. 이미 받은 단계([achievedIds])는 다시 주지 않는다.
 */
object RunMilestoneRules {

    fun newlyReached(
        distanceMeters: Int,
        achievedIds: Set<String>,
        milestones: List<RunMilestone> = GameConfig.RunMilestones.ALL,
    ): List<RunMilestone> = milestones
        .filter { it.id !in achievedIds && distanceMeters >= it.distanceMeters }
        .sortedBy { it.distanceMeters }

    /** 로비의 "다음 목표". 가장 가까운(거리가 짧은) 못 받은 단계. */
    fun goal(
        bestMeters: Long,
        achievedIds: Set<String>,
        milestones: List<RunMilestone> = GameConfig.RunMilestones.ALL,
    ): RunGoal = RunGoal(
        next = milestones.filter { it.id !in achievedIds }.minByOrNull { it.distanceMeters },
        bestMeters = bestMeters,
    )
}
