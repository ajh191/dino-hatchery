package com.dinohatchery.data.repository

import kotlinx.coroutines.flow.Flow

/** 도감 컬렉션 보상 수령 기록 저장소 (FN-DOCK-004). 보상 정의는 GameConfig.Collections. */
interface CollectionRewardRepository {
    val claimedRewardIds: Flow<Set<String>>

    /** 처음 수령이면 true, 이미 받았으면 false (중복 수령 불가). */
    suspend fun claim(rewardId: String, now: Long): Boolean
}
