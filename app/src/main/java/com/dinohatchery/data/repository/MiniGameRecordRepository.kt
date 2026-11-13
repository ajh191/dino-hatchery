package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.MiniGameType
import kotlinx.coroutines.flow.Flow

/**
 * 미니게임 최고 기록 저장소.
 * 공룡 러닝 = 가장 멀리 달린 거리(m, 클수록 좋음), 운석 부수기 = 가장 빨리 부순 시간(ms, 작을수록 좋음).
 */
interface MiniGameRecordRepository {
    /** 기록이 없으면 0. */
    fun bestScore(gameType: MiniGameType): Flow<Long>

    /** 한 번 읽기(트랜잭션 안에서 쓴다). 기록이 없으면 0. */
    suspend fun getBestScore(gameType: MiniGameType): Long

    /** 최고 기록을 넘었으면 저장하고 true. 방향은 [MiniGameType.lowerScoreIsBetter] 를 따른다. */
    suspend fun submit(gameType: MiniGameType, score: Long): Boolean
}
