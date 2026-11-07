package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dinohatchery.domain.model.ItemType

/** 가속 아이템 보유 수량. 아이템 종류마다 한 행. enum 은 Room 기본 변환으로 이름(TEXT)으로 저장된다. */
@Entity(tableName = "item_inventory")
data class ItemInventoryEntity(
    @PrimaryKey val itemType: ItemType,
    val count: Int,
)
