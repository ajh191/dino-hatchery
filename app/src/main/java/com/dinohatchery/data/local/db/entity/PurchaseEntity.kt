package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dinohatchery.domain.model.PurchaseRecordState

/**
 * [FN-SHOP-004] Google Play 구매 기록. purchaseToken 이 키라 같은 구매는 한 행뿐이다 → 다이아는 한 번만 준다.
 * 상태: PENDING(보류, 미지급) → GRANTED(지급, 소비 전) → CONSUMED(소비 완료).
 */
@Entity(tableName = "purchase")
data class PurchaseEntity(
    @PrimaryKey val purchaseToken: String,
    val productId: String,
    val diamonds: Long,
    val purchasedAt: Long,
    val state: PurchaseRecordState,
)
