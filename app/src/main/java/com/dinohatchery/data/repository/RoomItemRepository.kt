package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.ItemInventoryDao
import com.dinohatchery.domain.model.ItemType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomItemRepository @Inject constructor(
    private val itemInventoryDao: ItemInventoryDao,
) : ItemRepository {

    override val items: Flow<Map<ItemType, Int>> = itemInventoryDao.observeAll().map { rows ->
        val counts = rows.associate { it.itemType to it.count }
        ItemType.entries.associateWith { counts[it] ?: 0 }
    }

    override suspend fun add(type: ItemType, count: Int) {
        require(count >= 0) { "아이템 지급 수량은 음수일 수 없어요: $count" }
        itemInventoryDao.add(type, count)
    }

    override suspend fun consume(type: ItemType, count: Int): Boolean {
        require(count >= 0) { "아이템 사용 수량은 음수일 수 없어요: $count" }
        return itemInventoryDao.consume(type, count) > 0
    }
}
