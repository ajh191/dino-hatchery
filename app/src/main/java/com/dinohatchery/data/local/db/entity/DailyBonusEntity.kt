package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** [FN-ECON-002] 미션 3개를 모두 받으면 주는 보너스의 수령 기록. 행이 없으면 아직 받지 않은 것. */
@Entity(tableName = "daily_bonus")
data class DailyBonusEntity(
    @PrimaryKey val dateKey: String,
    val claimed: Boolean,
)
