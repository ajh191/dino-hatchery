package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.MiniGameRecordDao
import com.dinohatchery.domain.model.MiniGameType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomMiniGameRecordRepository @Inject constructor(
    private val miniGameRecordDao: MiniGameRecordDao,
) : MiniGameRecordRepository {

    override fun bestScore(gameType: MiniGameType): Flow<Long> =
        miniGameRecordDao.observeBestScore(gameType).map { it ?: 0L }

    override suspend fun getBestScore(gameType: MiniGameType): Long =
        miniGameRecordDao.getBestScore(gameType) ?: 0L

    override suspend fun submit(gameType: MiniGameType, score: Long): Boolean =
        miniGameRecordDao.submit(gameType, score)
}
