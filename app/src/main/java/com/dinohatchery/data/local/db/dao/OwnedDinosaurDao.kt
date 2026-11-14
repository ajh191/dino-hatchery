package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class OwnedDinosaurDao {
    @Query("SELECT * FROM owned_dinosaur ORDER BY firstObtainedAt ASC")
    abstract fun observeAll(): Flow<List<OwnedDinosaurEntity>>

    /** 트랜잭션 안에서 지금 보유 공룡을 다시 확인할 때 쓴다(컬렉션 보상·탐험 출발). */
    @Query("SELECT * FROM owned_dinosaur ORDER BY firstObtainedAt ASC")
    abstract suspend fun getAll(): List<OwnedDinosaurEntity>

    @Query("SELECT * FROM owned_dinosaur WHERE speciesId = :speciesId")
    abstract suspend fun get(speciesId: String): OwnedDinosaurEntity?

    @Query("SELECT COUNT(*) FROM owned_dinosaur")
    abstract suspend fun count(): Int

    @Insert
    abstract suspend fun insert(entity: OwnedDinosaurEntity)

    @Query("UPDATE owned_dinosaur SET count = count + 1 WHERE speciesId = :speciesId")
    protected abstract suspend fun incrementCount(speciesId: String): Int

    /** 한 마리 추가하고 추가 후 상태를 돌려준다. 처음이면 새 행, 이미 있으면 count + 1. */
    @Transaction
    open suspend fun addOne(speciesId: String, now: Long): OwnedDinosaurEntity {
        val existing = get(speciesId)
        return if (existing == null) {
            OwnedDinosaurEntity(speciesId = speciesId, count = 1, firstObtainedAt = now).also { insert(it) }
        } else {
            incrementCount(speciesId)
            existing.copy(count = existing.count + 1)
        }
    }
}
