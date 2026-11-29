package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpeditionDao {
    /** 아직 보상을 받지 않은(진행 중이거나 완료 대기) 탐험. */
    @Query("SELECT * FROM expedition WHERE claimed = 0 ORDER BY startAt ASC")
    fun observeActive(): Flow<List<ExpeditionEntity>>

    /** 트랜잭션 안에서 지금 진행 중인 탐험을 다시 확인할 때 쓴다(탐험 출발). */
    @Query("SELECT * FROM expedition WHERE claimed = 0 ORDER BY startAt ASC")
    suspend fun getActive(): List<ExpeditionEntity>

    @Query("SELECT * FROM expedition WHERE expeditionId = :expeditionId")
    suspend fun get(expeditionId: Long): ExpeditionEntity?

    @Insert
    suspend fun insert(entity: ExpeditionEntity): Long

    /** 보상 중복 수령 방지: 아직 안 받은 경우에만 1 을 돌려준다. */
    @Query("UPDATE expedition SET claimed = 1 WHERE expeditionId = :expeditionId AND claimed = 0")
    suspend fun markClaimed(expeditionId: Long): Int

    /** 탐험 그만두기(D-301): 아직 보상을 받지 않은 탐험만 지운다. 지웠으면 1. */
    @Query("DELETE FROM expedition WHERE expeditionId = :expeditionId AND claimed = 0")
    suspend fun deleteActive(expeditionId: Long): Int
}
