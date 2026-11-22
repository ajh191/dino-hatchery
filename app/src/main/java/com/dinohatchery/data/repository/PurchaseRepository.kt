package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.PurchaseDao
import com.dinohatchery.data.local.db.entity.PurchaseEntity
import com.dinohatchery.domain.model.PurchaseRecord
import com.dinohatchery.domain.model.PurchaseRecordState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * [FN-SHOP-004] 유료 다이아 구매 기록 저장소. purchaseToken 하나당 한 행 → 다이아는 한 번만 준다.
 * 지급(지갑)과 함께 바꾸는 쓰기는 TransactionRunner 안에서 부른다.
 */
interface PurchaseRepository {
    /** 결제를 확인하는 중(보류)인 구매. 상점 다이아 칸에 "결제를 확인하고 있어요" 로 보여 준다. */
    val pending: Flow<List<PurchaseRecord>>

    suspend fun get(purchaseToken: String): PurchaseRecord?

    /** 처음 보는 보류 구매를 적는다. 이미 있으면 그대로. */
    suspend fun recordPending(record: PurchaseRecord)

    /**
     * 다이아를 줘도 되는지 표시한다(처음 보는 구매 또는 보류였던 구매 → GRANTED). 이미 GRANTED·CONSUMED 면 false.
     * 같은 트랜잭션에서 지갑에 다이아를 넣는다 → 지급과 기록이 함께 남거나 함께 사라진다.
     */
    suspend fun markGranted(record: PurchaseRecord): Boolean

    /** GRANTED → CONSUMED (Google Play 에 소비를 알린 뒤). */
    suspend fun markConsumed(purchaseToken: String)

    /** [stillPending] 에 없는 보류 기록을 지운다(거절·취소된 보류 결제). 지급한 기록은 건드리지 않는다. */
    suspend fun forgetPendingExcept(stillPending: Set<String>)
}

class RoomPurchaseRepository @Inject constructor(
    private val dao: PurchaseDao,
) : PurchaseRepository {

    override val pending: Flow<List<PurchaseRecord>> =
        dao.observeByState(PurchaseRecordState.PENDING).map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(purchaseToken: String): PurchaseRecord? = dao.get(purchaseToken)?.toDomain()

    override suspend fun recordPending(record: PurchaseRecord) {
        dao.insertIgnore(record.copy(state = PurchaseRecordState.PENDING).toEntity())
    }

    override suspend fun markGranted(record: PurchaseRecord): Boolean {
        val inserted = dao.insertIgnore(record.copy(state = PurchaseRecordState.GRANTED).toEntity()) != -1L
        return inserted || dao.changeState(record.purchaseToken, PurchaseRecordState.PENDING, PurchaseRecordState.GRANTED) > 0
    }

    override suspend fun markConsumed(purchaseToken: String) {
        dao.changeState(purchaseToken, PurchaseRecordState.GRANTED, PurchaseRecordState.CONSUMED)
    }

    override suspend fun forgetPendingExcept(stillPending: Set<String>) {
        dao.deletePendingExcept(stillPending.toList())
    }

    private fun PurchaseEntity.toDomain() = PurchaseRecord(purchaseToken, productId, diamonds, purchasedAt, state)

    private fun PurchaseRecord.toEntity() = PurchaseEntity(purchaseToken, productId, diamonds, purchasedAt, state)
}
