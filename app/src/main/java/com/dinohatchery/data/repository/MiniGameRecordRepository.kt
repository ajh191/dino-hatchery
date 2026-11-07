package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.MiniGameType
import kotlinx.coroutines.flow.Flow

/** 미니게임 최고 기록 저장소. */
interface MiniGameRecordRepository {
    /** 기록이 없으면 0. */
    fun bestScore(gameType: MiniGameType): Flow<Long>

    /** 최고 기록을 넘었으면 저장하고 true. */
    suspend fun submit(gameType: MiniGameType, score: Long): Boolean
}
