package com.dinohatchery.navigation

import app.cash.turbine.test
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DinoAppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeWalletRepository : WalletRepository {
        override val wallet = MutableSharedFlow<Wallet>(replay = 1)
        override suspend fun get(): Wallet? = wallet.replayCache.lastOrNull()
        override suspend fun earn(amount: CurrencyAmount) = Unit
        override suspend fun spend(amount: CurrencyAmount): Boolean = false
    }

    @Test
    fun `재화를 불러오기 전에는 wallet 이 null 이다`() = runTest {
        val viewModel = DinoAppViewModel(FakeWalletRepository())

        viewModel.uiState.test {
            assertNull(awaitItem().wallet)
        }
    }

    @Test
    fun `저장소의 재화 변화가 uiState 로 흘러간다`() = runTest {
        val repository = FakeWalletRepository()
        val viewModel = DinoAppViewModel(repository)

        viewModel.uiState.test {
            assertNull(awaitItem().wallet)

            repository.wallet.emit(Wallet(gold = 1_000, diamond = 50))
            assertEquals(Wallet(gold = 1_000, diamond = 50), awaitItem().wallet)

            repository.wallet.emit(Wallet(gold = 1_500, diamond = 50))
            assertEquals(1_500L, awaitItem().wallet?.gold)
        }
    }
}
