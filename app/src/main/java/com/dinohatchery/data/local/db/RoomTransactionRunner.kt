package com.dinohatchery.data.local.db

import androidx.room.withTransaction
import com.dinohatchery.data.repository.TransactionRunner
import javax.inject.Inject

/** Room 트랜잭션으로 [TransactionRunner] 를 구현한다. 블록 안에서 예외가 나면 전부 롤백된다. */
class RoomTransactionRunner @Inject constructor(
    private val database: DinoDatabase,
) : TransactionRunner {
    override suspend fun <R> invoke(block: suspend () -> R): R = database.withTransaction { block() }
}
