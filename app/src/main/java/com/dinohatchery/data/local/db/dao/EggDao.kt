package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dinohatchery.data.local.db.entity.EggEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EggDao {
    /** 인벤토리 알 = 전체 알 중 부화대에 올라가 있지 않은 알. 오래된 순. */
    @Query(
        """
        SELECT * FROM egg
        WHERE eggId NOT IN (SELECT eggId FROM incubator WHERE eggId IS NOT NULL)
        ORDER BY acquiredAt ASC, eggId ASC
        """,
    )
    fun observeInventory(): Flow<List<EggEntity>>

    @Query("SELECT * FROM egg WHERE eggId = :eggId")
    suspend fun get(eggId: Long): EggEntity?

    @Query("SELECT COUNT(*) FROM egg")
    suspend fun count(): Int

    /** 새로 만든 eggId 를 돌려준다. */
    @Insert
    suspend fun insert(entity: EggEntity): Long

    @Query("DELETE FROM egg WHERE eggId = :eggId")
    suspend fun delete(eggId: Long): Int
}
