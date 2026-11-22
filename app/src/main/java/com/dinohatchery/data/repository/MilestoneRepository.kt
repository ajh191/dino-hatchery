package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.MilestoneDao
import com.dinohatchery.data.local.db.entity.MilestoneEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** [FN-ECON-003] 러닝 기록 달성 단계 저장소. */
interface MilestoneRepository {
    val achievedIds: Flow<Set<String>>

    suspend fun getAchievedIds(): Set<String>

    /** 처음 달성이면 true. 이미 받은 단계면 아무것도 바꾸지 않고 false(단계마다 한 번만). */
    suspend fun achieve(milestoneId: String, now: Long): Boolean
}

class RoomMilestoneRepository @Inject constructor(
    private val dao: MilestoneDao,
) : MilestoneRepository {

    override val achievedIds: Flow<Set<String>> = dao.observeAll().map { rows -> rows.mapTo(mutableSetOf()) { it.milestoneId } }

    override suspend fun getAchievedIds(): Set<String> = dao.getAll().mapTo(mutableSetOf()) { it.milestoneId }

    override suspend fun achieve(milestoneId: String, now: Long): Boolean =
        dao.insertIgnore(MilestoneEntity(milestoneId = milestoneId, achievedAt = now, claimed = true)) != -1L
}
