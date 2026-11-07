package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.ItemType
import kotlinx.coroutines.flow.Flow

/** 가속 아이템(자동 망치·부화 물약·부화 망치) 보유 수량 저장소. */
interface ItemRepository {
    /** 모든 [ItemType] 을 키로 가진다. 기록이 없는 아이템은 0. */
    val items: Flow<Map<ItemType, Int>>

    suspend fun add(type: ItemType, count: Int)

    /** 수량이 모자라면 아무것도 바꾸지 않고 false. */
    suspend fun consume(type: ItemType, count: Int): Boolean
}
