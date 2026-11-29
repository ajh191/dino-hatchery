package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.Expedition
import kotlinx.coroutines.flow.Flow

/** 탐험대 파견 저장소 (FN-SHOP-003). */
interface ExpeditionRepository {
    /** 보상을 아직 받지 않은 탐험 목록. */
    val activeExpeditions: Flow<List<Expedition>>

    /** 지금 보상을 받지 않은 탐험. 트랜잭션 안에서 다시 확인할 때 쓴다. */
    suspend fun getActive(): List<Expedition>

    suspend fun get(expeditionId: Long): Expedition?

    /** 파견을 기록하고 expeditionId 를 돌려준다. */
    suspend fun start(destinationId: String, dinoIds: List<String>, startAt: Long, durationHours: Int): Long

    /** 처음 수령이면 true, 이미 받았으면 false. */
    suspend fun markClaimed(expeditionId: Long): Boolean

    /** 탐험 그만두기: 아직 보상을 받지 않은 탐험을 지운다(공룡들이 집에 돌아온다). 지웠으면 true. */
    suspend fun cancel(expeditionId: Long): Boolean
}
