package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncubatorDao {
    @Query("SELECT * FROM incubator WHERE id = 0")
    fun observe(): Flow<IncubatorEntity?>

    @Query("SELECT * FROM incubator WHERE id = 0")
    suspend fun get(): IncubatorEntity?

    /** Room 의 @Upsert 는 INSERT 후 충돌 시 UPDATE 로 동작해 구형 SQLite 에서도 쓸 수 있다. */
    @Upsert
    suspend fun upsert(entity: IncubatorEntity)
}
