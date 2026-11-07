package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dinohatchery.domain.model.EggGrade

/** 부화대 (단일 행, id = 0). eggId 가 null 이면 비어 있다. */
@Entity(tableName = "incubator")
data class IncubatorEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val eggId: Long?,
    val grade: EggGrade?,
    val totalTaps: Int,
    val remainingTaps: Int,
    val autoHammerStartAt: Long?,
    val autoHammerEndAt: Long?,
    val lastSettledAt: Long,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
