package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.flow.Flow

/**
 * 재화(골드·다이아) 저장소. 클라우드 동기화(Phase 3)를 고려해 구현을 인터페이스 뒤에 둔다.
 * 지급·차감 연산은 Room @Transaction 기반 구현 단계에서 추가한다.
 */
interface WalletRepository {
    val wallet: Flow<Wallet>
}
