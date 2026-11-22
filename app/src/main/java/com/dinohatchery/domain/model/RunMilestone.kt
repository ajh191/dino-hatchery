package com.dinohatchery.domain.model

/**
 * [FN-ECON-003] 러닝 기록 달성 단계 하나. 단계 목록은 GameConfig.RunMilestones.ALL.
 * @param id 저장용 id(MilestoneEntity.milestoneId). 한 번 정하면 바꾸지 않는다.
 * @param distanceMeters 한 번의 러닝에서 실제로 달린 거리가 이 값 이상이면 달성.
 */
data class RunMilestone(
    val id: String,
    val distanceMeters: Int,
    val diamonds: Long,
) {
    val reward: Reward get() = Reward.Diamond(diamonds)
}

/**
 * 미니게임 로비(3.1)의 "다음 기록 목표" 막대.
 * @param next 아직 달성하지 못한 가장 가까운 단계. null 이면 모든 단계를 달성했다.
 * @param bestMeters 지금까지 한 번에 가장 멀리 달린 거리.
 */
data class RunGoal(
    val next: RunMilestone?,
    val bestMeters: Long,
) {
    /** 0.0~1.0. 다음 단계가 없으면 1. */
    val progress: Float
        get() = next?.let { (bestMeters.toFloat() / it.distanceMeters).coerceIn(0f, 1f) } ?: 1f
}
