package com.dinohatchery.data.repository

import kotlinx.coroutines.flow.Flow

/** 리워드 광고 일일 시청 횟수 저장소 (FN-SHOP-002). dateKey 는 기기 로컬 시간 "yyyy-MM-dd". */
interface AdWatchRepository {
    /** 해당 날짜의 시청 횟수. 기록이 없으면 0. */
    fun watchCount(dateKey: String): Flow<Int>

    /** 횟수를 1 올린다. 이미 [dailyLimit] 에 닿았으면 false. */
    suspend fun tryIncrement(dateKey: String, dailyLimit: Int): Boolean
}
