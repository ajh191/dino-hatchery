package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.AdWatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AdWatchDao {
    @Query("SELECT count FROM ad_watch WHERE dateKey = :dateKey")
    abstract fun observeCount(dateKey: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIgnore(entity: AdWatchEntity): Long

    @Query("UPDATE ad_watch SET count = count + 1 WHERE dateKey = :dateKey AND count < :dailyLimit")
    protected abstract suspend fun incrementBelowLimit(dateKey: String, dailyLimit: Int): Int

    /** 지난 날짜 기록은 쓸모가 없으니 지운다. */
    @Query("DELETE FROM ad_watch WHERE dateKey != :dateKey")
    protected abstract suspend fun deleteOtherDays(dateKey: String)

    /** 오늘 횟수를 1 올린다. 이미 [dailyLimit] 에 닿았으면 false. */
    @Transaction
    open suspend fun tryIncrement(dateKey: String, dailyLimit: Int): Boolean {
        deleteOtherDays(dateKey)
        insertIgnore(AdWatchEntity(dateKey = dateKey, count = 0))
        return incrementBelowLimit(dateKey, dailyLimit) > 0
    }
}
