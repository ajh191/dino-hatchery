package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * [FN-ECON-003] 러닝 기록 달성 단계(GameConfig.RunMilestones 의 id). 행이 있으면 달성한 것이다.
 * 결정: 결과 팝업에서 자동으로 주므로 달성과 수령이 같은 순간이다(claimed 는 늘 true, 명세 필드 그대로 둔다).
 * 단계마다 행이 하나뿐이라 한 번만 받는다.
 */
@Entity(tableName = "milestone")
data class MilestoneEntity(
    @PrimaryKey val milestoneId: String,
    val achievedAt: Long,
    val claimed: Boolean,
)
