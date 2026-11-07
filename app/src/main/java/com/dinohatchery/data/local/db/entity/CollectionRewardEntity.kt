package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 도감 컬렉션 보상 수령 기록. 행이 없으면 아직 받지 않은 것. */
@Entity(tableName = "collection_reward")
data class CollectionRewardEntity(
    @PrimaryKey val rewardId: String,
    val claimed: Boolean,
    val claimedAt: Long?,
)
