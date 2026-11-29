package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.dinohatchery.data.local.db.entity.AffectionEntity
import com.dinohatchery.data.local.db.entity.DailyPetEntity
import kotlinx.coroutines.flow.Flow

/** 명세 16절 호감도·오늘 쓰다듬기 횟수. 여러 표에 걸친 변경(다이아 지급 등)은 UseCase 가 TransactionRunner 로 묶는다. */
@Dao
interface AffectionDao {
    @Query("SELECT * FROM affection")
    fun observeAll(): Flow<List<AffectionEntity>>

    @Query("SELECT * FROM affection WHERE speciesId = :speciesId")
    suspend fun get(speciesId: String): AffectionEntity?

    @Upsert
    suspend fun upsert(entity: AffectionEntity)

    /** 이미 행이 있으면(호감도가 있으면) 아무것도 바꾸지 않는다 → 다시 넣어도 호감도가 처음으로 돌아가지 않는다. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: AffectionEntity): Long

    @Query("SELECT count FROM daily_pet WHERE dateKey = :dateKey")
    fun observePetCount(dateKey: String): Flow<Int?>

    @Query("SELECT count FROM daily_pet WHERE dateKey = :dateKey")
    suspend fun getPetCount(dateKey: String): Int?

    @Upsert
    suspend fun upsertPet(entity: DailyPetEntity)

    @Query("DELETE FROM daily_pet WHERE dateKey != :dateKey")
    suspend fun deletePetsOtherDays(dateKey: String)
}
