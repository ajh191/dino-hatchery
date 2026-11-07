package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.IncubatorDao
import com.dinohatchery.data.local.db.toDomain
import com.dinohatchery.data.local.db.toEntity
import com.dinohatchery.domain.model.Incubator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomIncubatorRepository @Inject constructor(
    private val incubatorDao: IncubatorDao,
) : IncubatorRepository {

    override val incubator: Flow<Incubator> = incubatorDao.observe().filterNotNull().map { it.toDomain() }

    override suspend fun get(): Incubator? = incubatorDao.get()?.toDomain()

    override suspend fun save(incubator: Incubator) {
        require(incubator.remainingTaps in 0..incubator.totalTaps) {
            "남은 탭은 0~전체 탭 사이여야 해요: ${incubator.remainingTaps}/${incubator.totalTaps}"
        }
        incubatorDao.upsert(incubator.toEntity())
    }
}
