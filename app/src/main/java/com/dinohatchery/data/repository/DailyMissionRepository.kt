package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.DailyMissionDao
import com.dinohatchery.data.local.db.entity.DailyMissionEntity
import com.dinohatchery.domain.model.DailyMission
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** [FN-ECON-002] 일일 미션·보너스 저장소. 여러 저장소에 걸친 작업(수령 + 지급)은 TransactionRunner 안에서 부른다. */
interface DailyMissionRepository {
    fun missions(dateKey: String): Flow<List<DailyMission>>

    fun bonusClaimed(dateKey: String): Flow<Boolean>

    suspend fun getMissions(dateKey: String): List<DailyMission>

    /** 이미 있는 칸(같은 날짜·slot)은 그대로 둔다. */
    suspend fun insertMissions(missions: List<DailyMission>)

    /** 진행을 [progress] 로 올린다(줄이지 않는다, 받은 미션은 그대로). */
    suspend fun raiseProgress(dateKey: String, slot: Int, progress: Int)

    /** 다 했고 처음 받으면 true. 아직 못 했거나 이미 받았으면 false. */
    suspend fun claimMission(dateKey: String, slot: Int): Boolean

    /** 처음 받으면 true. */
    suspend fun claimBonus(dateKey: String): Boolean

    /** [dateKey] 가 아닌 날의 미션·보너스를 지운다. */
    suspend fun deleteOtherDays(dateKey: String)
}

class RoomDailyMissionRepository @Inject constructor(
    private val dao: DailyMissionDao,
) : DailyMissionRepository {

    override fun missions(dateKey: String): Flow<List<DailyMission>> = dao.observe(dateKey).map { rows -> rows.map { it.toDomain() } }

    override fun bonusClaimed(dateKey: String): Flow<Boolean> = dao.observeBonusClaimed(dateKey).map { it == true }

    override suspend fun getMissions(dateKey: String): List<DailyMission> = dao.get(dateKey).map { it.toDomain() }

    override suspend fun insertMissions(missions: List<DailyMission>) = dao.insertIgnore(missions.map { it.toEntity() })

    override suspend fun raiseProgress(dateKey: String, slot: Int, progress: Int) {
        dao.raiseProgress(dateKey, slot, progress)
    }

    override suspend fun claimMission(dateKey: String, slot: Int): Boolean = dao.markClaimed(dateKey, slot) > 0

    override suspend fun claimBonus(dateKey: String): Boolean = dao.claimBonus(dateKey)

    override suspend fun deleteOtherDays(dateKey: String) = dao.deleteOtherDays(dateKey)

    private fun DailyMissionEntity.toDomain() = DailyMission(dateKey, slot, missionType, target, progress, claimed)

    private fun DailyMission.toEntity() = DailyMissionEntity(dateKey, slot, type, target, progress, claimed)
}
