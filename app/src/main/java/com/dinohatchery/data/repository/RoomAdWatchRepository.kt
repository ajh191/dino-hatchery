package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.AdWatchDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomAdWatchRepository @Inject constructor(
    private val adWatchDao: AdWatchDao,
) : AdWatchRepository {

    override fun watchCount(dateKey: String): Flow<Int> = adWatchDao.observeCount(dateKey).map { it ?: 0 }

    override suspend fun tryIncrement(dateKey: String, dailyLimit: Int): Boolean =
        adWatchDao.tryIncrement(dateKey, dailyLimit)
}
