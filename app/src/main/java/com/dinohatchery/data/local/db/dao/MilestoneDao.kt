package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dinohatchery.data.local.db.entity.MilestoneEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestone")
    fun observeAll(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestone")
    suspend fun getAll(): List<MilestoneEntity>

    /** 이미 달성한 단계면 아무것도 바꾸지 않고 -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: MilestoneEntity): Long
}
