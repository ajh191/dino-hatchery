package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dinohatchery.data.local.db.entity.PurchaseEntity
import com.dinohatchery.domain.model.PurchaseRecordState
import kotlinx.coroutines.flow.Flow

/** [FN-SHOP-004] 구매 기록. 지급과 함께 바꾸는 쓰기는 호출하는 쪽의 트랜잭션 안에서 부른다. */
@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchase WHERE purchaseToken = :token")
    suspend fun get(token: String): PurchaseEntity?

    @Query("SELECT * FROM purchase WHERE state = :state ORDER BY purchasedAt")
    fun observeByState(state: PurchaseRecordState): Flow<List<PurchaseEntity>>

    /** 이미 있으면 -1(아무것도 바꾸지 않음). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: PurchaseEntity): Long

    /** Play 가 더 이상 알려 주지 않는 보류 구매(어른이 거절했거나 취소됨)를 지운다. */
    @Query("DELETE FROM purchase WHERE state = :pending AND purchaseToken NOT IN (:keep)")
    suspend fun deletePendingExcept(keep: List<String>, pending: PurchaseRecordState = PurchaseRecordState.PENDING): Int

    /** [from] 상태일 때만 [to] 로 바꾼다. 바뀐 행 수(0 이면 이미 다른 상태). */
    @Query("UPDATE purchase SET state = :to WHERE purchaseToken = :token AND state = :from")
    suspend fun changeState(token: String, from: PurchaseRecordState, to: PurchaseRecordState): Int
}
