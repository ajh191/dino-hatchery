package com.dinohatchery.navigation

import app.cash.turbine.test
import com.dinohatchery.core.sound.BgmTrack
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DinoAppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val missions = com.dinohatchery.testutil.newObserveDailyMissions(com.dinohatchery.testutil.FakeGameData().seedNewUser())

    private class FakeWalletRepository : WalletRepository {
        override val wallet = MutableSharedFlow<Wallet>(replay = 1)
        override suspend fun get(): Wallet? = wallet.replayCache.lastOrNull()
        override suspend fun earn(amount: CurrencyAmount) = Unit
        override suspend fun earnPaidDiamond(amount: Long) = Unit
        override suspend fun spend(amount: CurrencyAmount): Boolean = false
    }

    @Test
    fun `미니게임 플레이 화면이면 게임 배경 음악, 나머지는 메인 배경 음악을 고른다`() {
        val sound = FakeSoundManager()
        val viewModel = DinoAppViewModel(FakeWalletRepository(), FakeAuthRepository.guest(), missions, sound)

        viewModel.onScreenChanged(isMiniGamePlay = false)
        assertEquals(BgmTrack.MAIN, sound.bgm)
        viewModel.onScreenChanged(isMiniGamePlay = true)
        assertEquals(BgmTrack.GAME, sound.bgm)
    }

    @Test
    fun `재화를 불러오기 전에는 wallet 이 null 이다`() = runTest {
        val viewModel = DinoAppViewModel(FakeWalletRepository(), FakeAuthRepository.guest(), missions, FakeSoundManager())

        viewModel.uiState.test {
            assertNull(awaitItem().wallet)
        }
    }

    @Test
    fun `저장소의 재화 변화가 uiState 로 흘러간다`() = runTest {
        val repository = FakeWalletRepository()
        val viewModel = DinoAppViewModel(repository, FakeAuthRepository.guest(), missions, FakeSoundManager())

        viewModel.uiState.test {
            assertNull(awaitItem().wallet)

            repository.wallet.emit(Wallet(gold = 1_000, freeDiamond = 50))
            assertEquals(Wallet(gold = 1_000, freeDiamond = 50), expectMostRecentItem().wallet)

            repository.wallet.emit(Wallet(gold = 1_500, freeDiamond = 50))
            assertEquals(1_500L, awaitItem().wallet?.gold)
        }
    }

    @Test
    fun `처음 실행이면 시작 화면, 한 번 고른 뒤에는 메인에서 시작한다`() = runTest {
        val firstRun = DinoAppViewModel(FakeWalletRepository(), FakeAuthRepository(), missions, FakeSoundManager())
        val chosen = DinoAppViewModel(FakeWalletRepository(), FakeAuthRepository.guest(), missions, FakeSoundManager())

        assertEquals(AppStart.START, firstRun.startDestination.filterNotNull().first())
        assertEquals(AppStart.MAIN, chosen.startDestination.filterNotNull().first())
    }

    @Test
    fun `첫 화면은 한 번만 정하고, 로그아웃하면 시작 화면 미완료가 흘러간다`() = runTest {
        val auth = FakeAuthRepository.guest()
        val viewModel = DinoAppViewModel(FakeWalletRepository(), auth, missions, FakeSoundManager())

        viewModel.uiState.test {
            assertEquals(true, expectMostRecentItem().startScreenDone)

            auth.clearAccount()
            assertEquals(false, awaitItem().startScreenDone)
        }
        assertEquals(AppStart.MAIN, viewModel.startDestination.value)
    }
}
