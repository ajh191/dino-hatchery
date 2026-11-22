package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.flow.Flow

/**
 * 재화(골드·다이아) 저장소. 클라우드 동기화(Phase 3)를 고려해 구현을 인터페이스 뒤에 둔다.
 * 여러 저장소에 걸친 작업(구매 등)은 [TransactionRunner] 안에서 호출한다.
 */
interface WalletRepository {
    /** 초기 데이터 시드 전에는 아무것도 내보내지 않는다. */
    val wallet: Flow<Wallet>

    /** 지금 잔액. 시드 전이면 null. 트랜잭션 안에서 읽으면 같은 트랜잭션의 쓰기가 반영된 값이다. */
    suspend fun get(): Wallet?

    /** 게임에서 받는 재화. 다이아는 무료 다이아로 들어간다. */
    suspend fun earn(amount: CurrencyAmount)

    /** Google Play 결제로 산 다이아(FN-SHOP-004). 결제 처리(ProcessPurchasesUseCase)에서만 부른다. */
    suspend fun earnPaidDiamond(amount: Long)

    /**
     * 잔액이 모자라면 아무것도 바꾸지 않고 false. 재화는 절대 음수가 되지 않는다.
     * 다이아는 무료 다이아부터 쓴다(DiamondSpending).
     */
    suspend fun spend(amount: CurrencyAmount): Boolean
}
