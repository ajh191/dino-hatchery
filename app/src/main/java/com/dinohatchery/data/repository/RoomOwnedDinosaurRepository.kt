package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.OwnedDinosaurDao
import com.dinohatchery.data.local.db.toDomain
import com.dinohatchery.domain.model.AddDinosaurResult
import com.dinohatchery.domain.model.OwnedDinosaur
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomOwnedDinosaurRepository @Inject constructor(
    private val ownedDinosaurDao: OwnedDinosaurDao,
) : OwnedDinosaurRepository {

    override val ownedDinosaurs: Flow<List<OwnedDinosaur>> =
        ownedDinosaurDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAll(): List<OwnedDinosaur> = ownedDinosaurDao.getAll().map { it.toDomain() }

    override suspend fun addOne(speciesId: String, now: Long): AddDinosaurResult {
        val after = ownedDinosaurDao.addOne(speciesId, now)
        return AddDinosaurResult(speciesId = speciesId, isNew = after.count == 1, count = after.count)
    }
}
