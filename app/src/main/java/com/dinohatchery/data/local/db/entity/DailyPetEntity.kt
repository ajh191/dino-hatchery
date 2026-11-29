package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 명세 16-2 오늘 쓰다듬은 횟수(모든 공룡 합쳐서). 날짜 키(GameDay, 기기 로컬 자정 기준)마다 한 행.
 * 행이 없는 날 = 0번. 지난 날 행은 지운다(퀴즈·미션과 같은 규칙).
 */
@Entity(tableName = "daily_pet")
data class DailyPetEntity(
    @PrimaryKey val dateKey: String,
    val count: Int,
)
