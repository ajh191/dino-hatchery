package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 날짜별 리워드 광고 시청 횟수. dateKey 는 기기 로컬 시간 기준 "yyyy-MM-dd". */
@Entity(tableName = "ad_watch")
data class AdWatchEntity(
    @PrimaryKey val dateKey: String,
    val count: Int,
)
