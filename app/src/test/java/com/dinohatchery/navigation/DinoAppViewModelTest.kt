package com.dinohatchery.navigation

import app.cash.turbine.test
import com.dinohatchery.core.config.BuildFeatures
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.SoundScene
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.AccountMode
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ProfileDino
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.domain.usecase.ContinueAsGuestUseCase
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newObserveDailyMissions
import com.dinohatchery.testutil.newObserveProfile
import com.dinohatchery.testutil.newSelectProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DinoAppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser().own("triceratops")
    private val missions = newObserveDailyMissions(data)

    /** [cloudSave] 기본값 true = 클라우드 빌드(시작 화면 있음). 게스트 빌드(D-320)는 false 로 따로 본다. */
    private fun newViewModel(
        wallet: WalletRepository = FakeWalletRepository(),
        auth: FakeAuthRepository = FakeAuthRepository.guest(),
        sound: FakeSoundManager = FakeSoundManager(),
        cloudSave: Boolean = true,
    ) = DinoAppViewModel(
        wallet,
        auth,
        missions,
        newObserveProfile(data),
        sound,
        ContinueAsGuestUseCase(auth),
        BuildFeatures(cloudSave = cloudSave),
    )

    private class FakeWalletRepository : WalletRepository {
        override val wallet = MutableSharedFlow<Wallet>(replay = 1)
        override suspend fun get(): Wallet? = wallet.replayCache.lastOrNull()
        override suspend fun earn(amount: CurrencyAmount) = Unit
        override suspend fun spend(amount: CurrencyAmount): Boolean = false
    }

    @Test
    fun `화면 장면이 바뀌면 그 장면을 SoundManager 에 알린다(BGM·효과음 묶음)`() {
        val sound = FakeSoundManager()
        val viewModel = newViewModel(sound = sound)

        viewModel.onSceneChanged(SoundScene.RUNNER)
        viewModel.onSceneChanged(SoundScene.MAIN)
        assertEquals(listOf(SoundScene.RUNNER, SoundScene.MAIN), sound.scenes)
        assertEquals(SoundKey.BGM_MAIN, sound.scene.bgm)

        viewModel.playUiSound(SoundKey.UI_TAB)
        assertEquals(listOf(SoundKey.UI_TAB), sound.played)
    }

    @Test
    fun `재화를 불러오기 전에는 wallet 이 null 이다`() = runTest {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            assertNull(awaitItem().wallet)
        }
    }

    @Test
    fun `저장소의 재화 변화가 uiState 로 흘러간다`() = runTest {
        val repository = FakeWalletRepository()
        val viewModel = newViewModel(wallet = repository)

        viewModel.uiState.test {
            assertNull(awaitItem().wallet)

            repository.wallet.emit(Wallet(gold = 1_000, diamond = 50))
            assertEquals(Wallet(gold = 1_000, diamond = 50), expectMostRecentItem().wallet)

            repository.wallet.emit(Wallet(gold = 1_500, diamond = 50))
            assertEquals(1_500L, awaitItem().wallet?.gold)
        }
    }

    @Test
    fun `상단 바 프로필은 게스트 시작, 계정 연결, 로그아웃, 다시 게스트를 바로 따라간다`() = runTest {
        val auth = FakeAuthRepository()
        val viewModel = newViewModel(auth = auth)

        viewModel.uiState.test {
            assertNull(expectMostRecentItem().profile)

            auth.saveGuest()
            assertEquals(AccountProfile.Guest, awaitItem().profile)

            auth.saveGoogle(CloudUser(uid = "uid-1", displayName = "공룡 박사"), cloudSavedAt = null)
            assertEquals(AccountProfile.Google("공룡 박사"), awaitItem().profile)

            auth.clearAccount()
            assertNull(awaitItem().profile)

            auth.saveGuest()
            assertEquals(AccountProfile.Guest, awaitItem().profile)
        }
    }

    @Test
    fun `프로필 공룡을 고르면 상단 바가 바로 바뀐다`() = runTest {
        val viewModel = newViewModel(wallet = FakeWalletRepository().apply { wallet.emit(Wallet(gold = 1, diamond = 1)) })

        viewModel.uiState.test {
            assertEquals(ProfileDino.DEFAULT, expectMostRecentItem().profileDino)

            newSelectProfile(data).invoke("triceratops")
            assertEquals(ProfileDino("triceratops", EggGrade.RARE), awaitItem().profileDino)
        }
    }

    @Test
    fun `처음 실행이면 시작 화면, 한 번 고른 뒤에는 메인에서 시작한다`() = runTest {
        val firstRun = newViewModel(auth = FakeAuthRepository())
        val chosen = newViewModel()

        assertEquals(AppStart.START, firstRun.startDestination.filterNotNull().first())
        assertEquals(AppStart.MAIN, chosen.startDestination.filterNotNull().first())
    }

    @Test
    fun `첫 화면은 한 번만 정하고, 로그아웃하면 시작 화면 미완료가 흘러간다`() = runTest {
        val auth = FakeAuthRepository.guest()
        val viewModel = newViewModel(auth = auth)

        viewModel.uiState.test {
            assertEquals(true, expectMostRecentItem().startScreenDone)

            auth.clearAccount()
            assertEquals(false, awaitItem().startScreenDone)
        }
        assertEquals(AppStart.MAIN, viewModel.startDestination.value)
    }

    @Test
    fun `게스트 빌드는 처음 실행해도 시작 화면 없이 게스트로 저장하고 메인에서 시작한다`() = runTest {
        val auth = FakeAuthRepository()
        val viewModel = newViewModel(auth = auth, cloudSave = false)

        assertEquals(AppStart.MAIN, viewModel.startDestination.filterNotNull().first())
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
        assertTrue(auth.state.value.startScreenDone)
    }

    @Test
    fun `게스트 빌드는 게스트 저장이 실패해도 메인에서 시작한다`() = runTest {
        val auth = FakeAuthRepository().apply { failGuestSave = true }
        val viewModel = newViewModel(auth = auth, cloudSave = false)

        assertEquals(AppStart.MAIN, viewModel.startDestination.filterNotNull().first())
        assertEquals(false, auth.state.value.startScreenDone)
    }

    @Test
    fun `게스트 빌드는 계정이 지워져도 시작 화면으로 보내지 않고 프로필은 게스트다`() = runTest {
        // 게스트로 저장하기 전의 값(시작 화면 미완료)이 흘러와도 DinoAppContent 가 시작 화면으로 옮기면 안 된다.
        val auth = FakeAuthRepository().apply { failGuestSave = true }
        val viewModel = newViewModel(auth = auth, cloudSave = false)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(true, state.startScreenDone)
            assertEquals(AccountProfile.Guest, state.profile)
        }
    }
}
