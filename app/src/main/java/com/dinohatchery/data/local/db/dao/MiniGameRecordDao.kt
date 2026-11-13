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

    /** 작을수록 좋은 기록(운석 부수기 = 부순 시간). 0 은 "기록 없음" 이라 무엇이든 이긴다. */
    @Query(
        "UPDATE mini_game_record SET bestScore = :score " +
            "WHERE gameType = :gameType AND (bestScore <= 0 OR bestScore > :score)",
    )
    protected abstract suspend fun updateIfLower(gameType: MiniGameType, score: Long): Int

    /**
     * 최고 기록을 넘었으면 저장하고 true. 방향은 [MiniGameType.lowerScoreIsBetter] 를 따른다.
     * 작을수록 좋은 게임에서 0 이하 점수는 "기록 없음" 이라 저장하지 않는다.
     */
    @Transaction
    open suspend fun submit(gameType: MiniGameType, score: Long): Boolean {
        if (gameType.lowerScoreIsBetter && score <= 0) return false
        insertIgnore(MiniGameRecordEntity(gameType = gameType, bestScore = 0))
        val updated = if (gameType.lowerScoreIsBetter) updateIfLower(gameType, score) else updateIfHigher(gameType, score)
        return updated > 0
    }
}
