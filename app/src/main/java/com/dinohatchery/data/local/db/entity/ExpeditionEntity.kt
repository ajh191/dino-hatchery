package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 탐험대 파견 기록. dinoIds 는 Converters 가 JSON 배열 문자열로 바꿔 저장한다. */
@Entity(tableName = "expedition")
data class ExpeditionEntity(
    @PrimaryKey(autoGenerate = true) val expeditionId: Long = 0,
    val destinationId: String,
    val dinoIds: List<String>,
    val startAt: Long,
    val durationHours: Int,
    val claimed: Boolean,
)
