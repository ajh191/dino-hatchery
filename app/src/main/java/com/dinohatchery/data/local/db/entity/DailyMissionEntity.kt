package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import com.dinohatchery.domain.model.MissionType

/**
 * [FN-ECON-002] 오늘의 미션 한 칸. 그날 처음 볼 때 3행을 만들고(DailyMissionPicker), 지난 날의 행은 지운다.
 * 목표(target)도 함께 저장한다 → 나중에 GameConfig 목표를 바꿔도 그날 미션은 그대로다.
 */
@Entity(tableName = "daily_mission", primaryKeys = ["dateKey", "slot"])
data class DailyMissionEntity(
    val dateKey: String,
    val slot: Int,
    val missionType: MissionType,
    val target: Int,
    val progress: Int,
    val claimed: Boolean,
)
