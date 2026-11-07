package com.dinohatchery.data.repository

/**
 * 여러 Repository 호출을 하나의 원자적 작업으로 묶는다 (코딩 규칙: 재화 차감·지급은 @Transaction).
 * 블록 안에서 예외를 던지면 그 안의 모든 쓰기가 롤백된다.
 *
 * 결정: UseCase 가 Room 을 직접 알지 않도록 인터페이스로 둔다. 구현은 RoomTransactionRunner.
 *
 * 사용 예) 알 구매: transactionRunner { if (!wallet.spend(price)) throw ...; eggs.add(...) }
 */
interface TransactionRunner {
    suspend operator fun <R> invoke(block: suspend () -> R): R
}
