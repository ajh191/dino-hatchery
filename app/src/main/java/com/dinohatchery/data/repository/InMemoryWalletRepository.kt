package com.dinohatchery.data.repository

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 결정: 뼈대 단계에서 상단 재화바를 실제 데이터 흐름(Repository → ViewModel → UI)으로 연결하기 위한
 * 임시 메모리 구현. Room(WalletEntity) 구현이 생기면 DataModule 바인딩만 교체한다.
 */
@Singleton
class InMemoryWalletRepository @Inject constructor() : WalletRepository {
    private val state = MutableStateFlow(
        Wallet(gold = GameConfig.NewUser.GOLD, diamond = GameConfig.NewUser.DIAMOND),
    )

    override val wallet: Flow<Wallet> = state.asStateFlow()
}
