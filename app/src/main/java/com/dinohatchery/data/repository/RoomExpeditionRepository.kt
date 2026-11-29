package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.ExpeditionDao
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.toDomain
import com.dinohatchery.domain.model.Expedition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomExpeditionRepository @Inject constructor(
    private val expeditionDao: ExpeditionDao,
) : ExpeditionRepository {

    override val activeExpeditions: Flow<List<Expedition>> =
        expeditionDao.observeActive().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getActive(): List<Expedition> = expeditionDao.getActive().map { it.toDomain() }

    override suspend fun get(expeditionId: Long): Expedition? = expeditionDao.get(expeditionId)?.toDomain()

    override suspend fun start(destinationId: String, dinoIds: List<String>, startAt: Long, durationHours: Int): Long =
        expeditionDao.insert(
            ExpeditionEntity(
                destinationId = destinationId,
                dinoIds = dinoIds,
                startAt = startAt,
                durationHours = durationHours,
                claimed = false,
            ),
        )

    override suspend fun markClaimed(expeditionId: Long): Boolean = expeditionDao.markClaimed(expeditionId) > 0

    override suspend fun cancel(expeditionId: Long): Boolean = expeditionDao.deleteActive(expeditionId) > 0
}
