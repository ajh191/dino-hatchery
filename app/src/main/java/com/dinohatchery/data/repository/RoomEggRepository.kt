package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.EggDao
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.toDomain
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomEggRepository @Inject constructor(
    private val eggDao: EggDao,
) : EggRepository {

    override val inventoryEggs: Flow<List<Egg>> =
        eggDao.observeInventory().map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(eggId: Long): Egg? = eggDao.get(eggId)?.toDomain()

    override suspend fun add(grade: EggGrade, colorVariant: Int, source: EggSource, acquiredAt: Long): Long =
        eggDao.insert(
            EggEntity(grade = grade, colorVariant = colorVariant, source = source, acquiredAt = acquiredAt),
        )

    override suspend fun remove(eggId: Long): Boolean = eggDao.delete(eggId) > 0
}
