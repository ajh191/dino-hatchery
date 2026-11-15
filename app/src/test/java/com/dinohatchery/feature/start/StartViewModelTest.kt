package com.dinohatchery.feature.start

import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.data.auth.GoogleIdTokenResult
import com.dinohatchery.data.sync.SaveChoice
import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.data.sync.WalletSnapshot
import com.dinohatchery.domain.model.AccountMode
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.domain.usecase.ContinueAsGuestUseCase
import com.dinohatchery.domain.usecase.RescheduleExpeditionNotificationsUseCase
import com.dinohatchery.domain.usecase.SignInWithGoogleUseCase
import com.dinohatchery.feature.start.component.SaveSummaryUi
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeCloudSaveDataSource
import com.dinohatchery.testutil.FakeExpeditionScheduler
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeLocalChangeSource
import com.dinohatchery.testutil.FakeSaveSnapshotStore
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newUserSnapshot
import com.dinohatchery.testutil.withDinosaurs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.ZoneId

/** 0.0 시작 화면 (FN-SYS-003): 게스트 시작, Google 로그인 → 병합 → 메인, 실패 안내, 기록 고르기. */
@OptIn(ExperimentalCoroutinesApi::class)
class StartViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = FakeClock(zone = ZoneId.of("Asia/Seoul"))
    private val cloud = FakeCloudSaveDataSource()
    private val user = CloudUser(uid = "uid-1", displayName = "공룡 박사")
    private val auth = FakeAuthRepository()
    private val success = GoogleIdTokenResult.Success(idToken = "token")

    private fun TestScope.newViewModel(store: FakeSaveSnapshotStore = FakeSaveSnapshotStore(clock)): StartViewModel {
        val sync = SyncManager(store, cloud, auth, FakeLocalChangeSource(), clock, backgroundScope)
        val data = FakeGameData(clock)
        val reschedule = RescheduleExpeditionNotificationsUseCase(data.expeditionRepository, FakeExpeditionScheduler(), clock)
        return StartViewModel(ContinueAsGuestUseCase(auth), SignInWithGoogleUseCase(auth, sync, reschedule), clock)
    }

    private fun TestScope.effectsOf(vm: StartViewModel): List<StartEffect> {
        val effects = mutableListOf<StartEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effects.collect { effects += it } }
        return effects
    }

    @Test
    fun `게스트로 시작하면 다음부터 시작 화면을 건너뛰고 메인으로 간다`() = runTest {
        val vm = newViewModel()
        val effects = effectsOf(vm)

        vm.onEvent(StartUiEvent.GuestClicked)
        vm.onEvent(StartUiEvent.GuestClicked) // 연타
        advanceUntilIdle()

        assertEquals(listOf(StartEffect.NavigateToMain), effects)
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
        assertTrue(auth.state.value.startScreenDone)
        assertFalse(vm.uiState.value.buttonsEnabled)
    }

    @Test
    fun `Google 로그인 창이 닫히면 안내하고 게스트로 놀 수 있다`() = runTest {
        val vm = newViewModel()
        val effects = effectsOf(vm)

        vm.onEvent(StartUiEvent.GoogleClicked)
        assertEquals(listOf(StartEffect.LaunchGoogleSignIn), effects)
        assertTrue(vm.uiState.value.isSigningIn)

        vm.onEvent(StartUiEvent.GoogleResult(GoogleIdTokenResult.Failed))
        assertEquals(StartDialog.SignInFailed, vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.isSigningIn)

        vm.onEvent(StartUiEvent.GuestClicked)
        advanceUntilIdle()
        assertEquals(StartEffect.NavigateToMain, effects.last())
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
    }

    @Test
    fun `Firebase 로그인이 안 되면 안내하고 계정은 그대로다`() = runTest {
        val vm = newViewModel()
        auth.nextSignIn = null

        vm.onEvent(StartUiEvent.GoogleClicked)
        vm.onEvent(StartUiEvent.GoogleResult(success))
        advanceUntilIdle()

        assertEquals(StartDialog.SignInFailed, vm.uiState.value.dialog)
        assertNull(auth.state.value.mode)
        assertFalse(auth.state.value.startScreenDone)
    }

    @Test
    fun `로그인하고 기기가 초기 상태면 계정 기록을 내려받아 메인으로 간다`() = runTest {
        val cloudSave = newUserSnapshot(clock.now - 1_000).withDinosaurs("triceratops", "koreanosaurus")
        cloud.documents[user.uid] = cloudSave
        val store = FakeSaveSnapshotStore(clock)
        val vm = newViewModel(store)
        val effects = effectsOf(vm)
        auth.nextSignIn = user

        vm.onEvent(StartUiEvent.GoogleClicked)
        vm.onEvent(StartUiEvent.GoogleResult(success))
        advanceUntilIdle()

        assertEquals(listOf(StartEffect.LaunchGoogleSignIn, StartEffect.NavigateToMain), effects)
        assertEquals(cloudSave, store.data)
        assertTrue(auth.state.value.isGoogle)
    }

    @Test
    fun `둘 다 기록이 있으면 요약을 나란히 보여 주고 고른 기록으로 메인에 간다`() = runTest {
        val cloudSave = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus").copy(wallet = WalletSnapshot(9_000, 80))
        cloud.documents[user.uid] = cloudSave
        val store = FakeSaveSnapshotStore(clock, newUserSnapshot(clock.now).withDinosaurs("eoraptor", "koreanosaurus"))
        val vm = newViewModel(store)
        val effects = effectsOf(vm)
        auth.nextSignIn = user

        vm.onEvent(StartUiEvent.GoogleClicked)
        vm.onEvent(StartUiEvent.GoogleResult(success))
        advanceUntilIdle()

        val lastPlayed = DisplayTime.of(clock.now, clock.now, clock.zoneId())
        assertEquals(
            StartDialog.ChooseSave(
                device = SaveSummaryUi(dinosaurCount = 3, gold = 1_000, lastPlayed = lastPlayed),
                cloud = SaveSummaryUi(dinosaurCount = 2, gold = 9_000, lastPlayed = lastPlayed),
            ),
            vm.uiState.value.dialog,
        )
        assertFalse(vm.uiState.value.isSigningIn)

        vm.onEvent(StartUiEvent.SaveChosen(SaveChoice.CLOUD))
        advanceUntilIdle()

        assertEquals(StartEffect.NavigateToMain, effects.last())
        assertEquals(cloudSave, store.data)
        assertNull(vm.uiState.value.dialog)
    }

    @Test
    fun `고르기를 그만두면 Firebase 로그인을 끊고 시작 화면에 남는다`() = runTest {
        cloud.documents[user.uid] = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus")
        val device = newUserSnapshot(clock.now).withDinosaurs("eoraptor")
        val store = FakeSaveSnapshotStore(clock, device)
        val vm = newViewModel(store)
        val effects = effectsOf(vm)
        auth.nextSignIn = user
        vm.onEvent(StartUiEvent.GoogleClicked)
        vm.onEvent(StartUiEvent.GoogleResult(success))
        advanceUntilIdle()

        vm.onEvent(StartUiEvent.SaveChoiceCancelled)
        advanceUntilIdle()

        assertNull(vm.uiState.value.dialog)
        assertTrue(vm.uiState.value.buttonsEnabled)
        assertNull(auth.firebaseUid)
        assertNull(auth.state.value.mode)
        assertEquals(device, store.data)
        assertEquals(listOf(StartEffect.LaunchGoogleSignIn), effects)
    }
}
