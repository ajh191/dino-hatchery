package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dinohatchery.data.local.db.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow

/** 프로필 공룡 (FN-SYS-006). */
@Dao
interface ProfileDao {
    /** 고른 적이 없으면 null. */
    @Query("SELECT profileSpeciesId FROM profile WHERE id = 0")
    fun observeSpeciesId(): Flow<String?>

    @Upsert
    suspend fun upsert(entity: ProfileEntity)
}
