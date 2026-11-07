package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.CollectionRewardEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CollectionRewardDao {
    @Query("SELECT * FROM collection_reward")
    abstract fun observeAll(): Flow<List<CollectionRewardEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIgnore(entity: CollectionRewardEntity): Long

    @Query("UPDATE collection_reward SET claimed = 1, claimedAt = :now WHERE rewardId = :rewardId AND claimed = 0")
    protected abstract suspend fun markClaimedIfNot(rewardId: String, now: Long): Int

    /** 처음 수령이면 true. 이미 받았으면 아무것도 바꾸지 않고 false (중복 수령 방지, FN-DOCK-004). */
    @Transaction
    open suspend fun claim(rewardId: String, now: Long): Boolean {
        insertIgnore(CollectionRewardEntity(rewardId = rewardId, claimed = false, claimedAt = null))
        return markClaimedIfNot(rewardId, now) > 0
    }
}
