package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.DailyBonusEntity
import com.dinohatchery.data.local.db.entity.DailyMissionEntity
import kotlinx.coroutines.flow.Flow

/** 일일 미션 + 모두 받기 보너스. 수령은 조건부 UPDATE 한 문장이라 연타해도 한 번만 바뀐다(D-030 과 같은 방식). */
@Dao
abstract class DailyMissionDao {
    @Query("SELECT * FROM daily_mission WHERE dateKey = :dateKey ORDER BY slot")
    abstract fun observe(dateKey: String): Flow<List<DailyMissionEntity>>

    @Query("SELECT * FROM daily_mission WHERE dateKey = :dateKey ORDER BY slot")
    abstract suspend fun get(dateKey: String): List<DailyMissionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertIgnore(entities: List<DailyMissionEntity>)

    /** 진행은 늘기만 하고, 받은 미션은 바꾸지 않는다. */
    @Query(
        "UPDATE daily_mission SET progress = :progress " +
            "WHERE dateKey = :dateKey AND slot = :slot AND claimed = 0 AND progress < :progress",
    )
    abstract suspend fun raiseProgress(dateKey: String, slot: Int, progress: Int): Int

    /** 다 했고 아직 안 받았을 때만 1. */
    @Query(
        "UPDATE daily_mission SET claimed = 1 " +
            "WHERE dateKey = :dateKey AND slot = :slot AND claimed = 0 AND progress >= target",
    )
    abstract suspend fun markClaimed(dateKey: String, slot: Int): Int

    @Query("SELECT claimed FROM daily_bonus WHERE dateKey = :dateKey")
    abstract fun observeBonusClaimed(dateKey: String): Flow<Boolean?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertBonusIgnore(entity: DailyBonusEntity): Long

    @Query("UPDATE daily_bonus SET claimed = 1 WHERE dateKey = :dateKey AND claimed = 0")
    protected abstract suspend fun markBonusClaimedIfNot(dateKey: String): Int

    /** 처음 받으면 true, 이미 받았으면 false. */
    @Transaction
    open suspend fun claimBonus(dateKey: String): Boolean {
        insertBonusIgnore(DailyBonusEntity(dateKey = dateKey, claimed = false))
        return markBonusClaimedIfNot(dateKey) > 0
    }

    @Query("DELETE FROM daily_mission WHERE dateKey != :dateKey")
    protected abstract suspend fun deleteOtherMissionDays(dateKey: String)

    @Query("DELETE FROM daily_bonus WHERE dateKey != :dateKey")
    protected abstract suspend fun deleteOtherBonusDays(dateKey: String)

    /** 지난 날(또는 시계를 되돌리기 전 날)의 미션·보너스를 지운다. 못 한 미션은 조용히 사라진다. */
    @Transaction
    open suspend fun deleteOtherDays(dateKey: String) {
        deleteOtherMissionDays(dateKey)
        deleteOtherBonusDays(dateKey)
    }
}
