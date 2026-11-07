package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.CollectionRewardDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomCollectionRewardRepository @Inject constructor(
    private val collectionRewardDao: CollectionRewardDao,
) : CollectionRewardRepository {

    override val claimedRewardIds: Flow<Set<String>> = collectionRewardDao.observeAll().map { rows ->
        rows.filter { it.claimed }.mapTo(mutableSetOf()) { it.rewardId }
    }

    override suspend fun claim(rewardId: String, now: Long): Boolean = collectionRewardDao.claim(rewardId, now)
}
