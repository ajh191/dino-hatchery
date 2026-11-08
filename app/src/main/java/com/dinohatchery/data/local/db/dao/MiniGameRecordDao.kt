package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.MiniGameRecordEntity
import com.dinohatchery.domain.model.MiniGameType
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MiniGameRecordDao {
    @Query("SELECT bestScore FROM mini_game_record WHERE gameType = :gameType")
    abstract fun observeBestScore(gameType: MiniGameType): Flow<Long?>

    @Query("SELECT bestScore FROM mini_game_record WHERE gameType = :gameType")
    abstract suspend fun getBestScore(gameType: MiniGameType): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIgnore(entity: MiniGameRecordEntity): Long

    @Query("UPDATE mini_game_record SET bestScore = :score WHERE gameType = :gameType AND bestScore < :score")
    protected abstract suspend fun updateIfHigher(gameType: MiniGameType, score: Long): Int

    /** 최고 기록을 넘었으면 저장하고 true. */
    @Transaction
    open suspend fun submit(gameType: MiniGameType, score: Long): Boolean {
        insertIgnore(MiniGameRecordEntity(gameType = gameType, bestScore = 0))
        return updateIfHigher(gameType, score) > 0
    }
}
