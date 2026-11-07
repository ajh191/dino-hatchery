package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 보유 공룡. 종마다 한 행이고 중복 획득은 count 를 늘린다. */
@Entity(tableName = "owned_dinosaur")
data class OwnedDinosaurEntity(
    @PrimaryKey val speciesId: String,
    val count: Int,
    val firstObtainedAt: Long,
)
