package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.domain.model.ItemType
import kotlinx.coroutines.flow.Flow

/**
 * 가속 아이템 DAO.
 * minSdk 26 의 SQLite 는 UPSERT(ON CONFLICT DO UPDATE) 를 지원하지 않아서
 * "없으면 0 으로 만들고(INSERT OR IGNORE) → 상대값 UPDATE" 를 한 트랜잭션으로 묶는다.
 */
@Dao
abstract class ItemInventoryDao {
    @Query("SELECT * FROM item_inventory")
    abstract fun observeAll(): Flow<List<ItemInventoryEntity>>

    @Query("SELECT * FROM item_inventory WHERE itemType = :type")
    abstract suspend fun get(type: ItemType): ItemInventoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertIgnore(entity: ItemInventoryEntity): Long

    @Insert
    abstract suspend fun insertAll(entities: List<ItemInventoryEntity>)

    @Query("UPDATE item_inventory SET count = count + :amount WHERE itemType = :type")
    protected abstract suspend fun increment(type: ItemType, amount: Int): Int

    /** 수량이 모자라면 0 을 돌려주고 아무것도 바꾸지 않는다. */
    @Query("UPDATE item_inventory SET count = count - :amount WHERE itemType = :type AND count >= :amount")
    abstract suspend fun consume(type: ItemType, amount: Int): Int

    @Transaction
    open suspend fun add(type: ItemType, amount: Int) {
        insertIgnore(ItemInventoryEntity(itemType = type, count = 0))
        increment(type, amount)
    }
}
