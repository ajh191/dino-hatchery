package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dinohatchery.data.local.db.entity.QuizDayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDayDao {
    @Query("SELECT * FROM quiz_day WHERE dateKey = :dateKey ORDER BY questionIndex")
    fun observe(dateKey: String): Flow<List<QuizDayEntity>>

    /** 이미 푼 문제면 아무것도 바꾸지 않고 -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: QuizDayEntity): Long

    @Query("DELETE FROM quiz_day WHERE dateKey != :dateKey")
    suspend fun deleteOtherDays(dateKey: String)
}
