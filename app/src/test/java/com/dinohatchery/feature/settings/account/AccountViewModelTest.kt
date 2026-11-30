package com.dinohatchery.feature.settings.account

import com.dinohatchery.core.designsystem.DisplayTime
import com.dinohatchery.data.auth.GoogleIdTokenResult
import com.dinohatchery.data.sync.SaveMergeRules
import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.domain.usecase.RescheduleExpeditionNotificationsUseCase
import com.dinohatchery.domain.usecase.SaveNicknameUseCase
import com.dinohatchery.domain.usecase.SaveNowUseCase
import com.dinohatchery.domain.usecase.SignInWithGoogleUseCase
import com.dinohatchery.domain.usecase.SignOutUseCase
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeCloudSaveDataSource
import com.dinohatchery.testutil.FakeExpeditionScheduler
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHatchReadyScheduler
import com.dinohatchery.testutil.FakeLocalChangeSource
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.FakeSaveSnapshotStore
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newUserSnapshot
import com.dinohatchery.testutil.withDinosaurs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 5.2 계정 관리 (FN-SYS-003·004): 게스트 → 계정 연결, 지금 저장하기, 로그아웃. */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = FakeClock()
    private val cloud = FakeCloudSaveDataSource()
    private val user = CloudUser(uid = "uid-1", displayName = "공룡 박사")
    private val hatchScheduler = FakeHatchReadyScheduler()
    private val playCharacter = FakePlayCharacterRepository(initial = "eoraptor")
    private val success = GoogleIdTokenResult.Success(idToken = "token")

    private class Subject(val vm: AccountViewModel, val effects: List<AccountEffect>)

    private fun TestScope.newViewModel(auth: FakeAuthRepository, store: FakeSaveSnapshotStore): Subject {
        val sync = SyncManager(store, cloud, auth, FakeLocalChangeSource(), clock, backgroundScope)
        val data = FakeGameData(clock)
        val reschedule = RescheduleExpeditionNotificationsUseCase(data.expeditionRepository, FakeExpeditionScheduler(), clock)
        val vm = AccountViewModel(
            authRepository = auth,
            signInWithGoogle = SignInWithGoogleUseCase(auth, sync, reschedule),
            saveNow = SaveNowUseCase(sync),
            saveNickname = SaveNicknameUseCase(auth, sync),
            signOut = SignOutUseCase(sync, hatchScheduler, playCharacter),
            clock = clock,
        )
        val effects = mutableListOf<AccountEffect>()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) { vm.uiState.collect {} }
        backgroundScope.launch(dispatcher) { vm.effects.collect { effects += it } }
        return Subject(vm, effects)
    }

    @Test
    fun `게스트가 계정을 연결하면 지금까지의 기록이 그대로 계정에 저장된다`() = runTest {
        val auth = FakeAuthRepository.guest().apply { nextSignIn = user }
        val device = newUserSnapshot(clock.now).withDinosaurs("eoraptor", "koreanosaurus")
        val store = FakeSaveSnapshotStore(clock, device)
        val (vm, effects) = newViewModel(auth, store).let { it.vm to it.effects }
        assertEquals(AccountUi.Guest, vm.uiState.value.account)

        vm.onEvent(AccountUiEvent.LinkGoogleClicked)
        assertEquals(listOf(AccountEffect.LaunchGoogleSignIn), effects)
        assertTrue(vm.uiState.value.isWorking)
        vm.onEvent(AccountUiEvent.GoogleResult(success))
        advanceUntilIdle()

        assertEquals(AccountDialog.Linked(restoredFromCloud = false), vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.isWorking)
        assertEquals(device.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
        assertEquals(device, store.data) // 진행 유지
        assertEquals(
            AccountUi.Google(displayName = user.displayName, lastSaved = DisplayTime.of(clock.now, clock.now, clock.zoneId())),
            vm.uiState.value.account,
        )
    }

    @Test
    fun `연결하는 계정에 기록이 있고 기기는 거의 안 놀았으면 계정 기록을 불러온다`() = runTest {
        val cloudSave = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus")
        cloud.documents[user.uid] = cloudSave
        val auth = FakeAuthRepository.guest().apply { nextSignIn = user }
        val store = FakeSaveSnapshotStore(clock)
        val vm = newViewModel(auth, store).vm

        vm.onEvent(AccountUiEvent.LinkGoogleClicked)
        vm.onEvent(AccountUiEvent.GoogleResult(success))
        advanceUntilIdle()

        assertEquals(AccountDialog.Linked(restoredFromCloud = true), vm.uiState.value.dialog)
        assertEquals(cloudSave, store.data)
    }

    @Test
    fun `로그인할 수 없으면 안내하고 게스트 그대로다`() = runTest {
        val auth = FakeAuthRepository.guest()
        val vm = newViewModel(auth, FakeSaveSnapshotStore(clock)).vm

        vm.onEvent(AccountUiEvent.LinkGoogleClicked)
        vm.onEvent(AccountUiEvent.GoogleResult(GoogleIdTokenResult.Failed))

        assertEquals(AccountDialog.SignInFailed, vm.uiState.value.dialog)
        vm.onEvent(AccountUiEvent.DismissDialog)
        assertNull(vm.uiState.value.dialog)
        assertEquals(AccountUi.Guest, vm.uiState.value.account)
    }

    @Test
    fun `지금 저장하기는 결과를 알려 준다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val vm = newViewModel(auth, FakeSaveSnapshotStore(clock)).vm
        assertEquals(AccountUi.Google(displayName = user.displayName, lastSaved = null), vm.uiState.value.account)

        vm.onEvent(AccountUiEvent.SaveNowClicked)
        advanceUntilIdle()
        assertEquals(AccountDialog.Saved, vm.uiState.value.dialog)
        assertEquals(DisplayTime.of(clock.now, clock.now, clock.zoneId()), (vm.uiState.value.account as AccountUi.Google).lastSaved)

        cloud.goOffline()
        vm.onEvent(AccountUiEvent.SaveNowClicked)
        advanceUntilIdle()
        assertEquals(AccountDialog.SavePending, vm.uiState.value.dialog)

        cloud.goOnline()
        cloud.rejectWrites = true
        vm.onEvent(AccountUiEvent.SaveNowClicked)
        advanceUntilIdle()
        assertEquals(AccountDialog.SaveFailed, vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.isWorking)
    }

    @Test
    fun `설정에서 닉네임을 정하고 바꿀 수 있고, 저장하지 못하면 다시 해 볼 수 있다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val vm = newViewModel(auth, FakeSaveSnapshotStore(clock)).vm

        vm.onEvent(AccountUiEvent.EditNicknameClicked)
        assertEquals(AccountDialog.EditNickname(current = null), vm.uiState.value.dialog)
        vm.onEvent(AccountUiEvent.NicknameConfirmed("티라노대장"))
        advanceUntilIdle()
        assertNull(vm.uiState.value.dialog)
        assertEquals("티라노대장", (vm.uiState.value.account as AccountUi.Google).nickname)
        runCurrent() // 업로드는 앱 스코프(backgroundScope)에서 돈다
        assertEquals("티라노대장", cloud.documents.getValue(user.uid).nickname)

        auth.failNicknameSave = true
        vm.onEvent(AccountUiEvent.EditNicknameClicked)
        vm.onEvent(AccountUiEvent.NicknameConfirmed("공룡왕"))
        advanceUntilIdle()
        assertEquals(AccountDialog.EditNickname(current = "티라노대장", saveFailed = true), vm.uiState.value.dialog)
        assertEquals("티라노대장", auth.state.value.nickname)

        auth.failNicknameSave = false
        vm.onEvent(AccountUiEvent.NicknameConfirmed("공룡왕"))
        advanceUntilIdle()
        assertNull(vm.uiState.value.dialog)
        assertEquals("공룡왕", auth.state.value.nickname)
    }

    @Test
    fun `게스트는 닉네임을 정할 수 없다`() = runTest {
        val auth = FakeAuthRepository.guest()
        val vm = newViewModel(auth, FakeSaveSnapshotStore(clock)).vm

        vm.onEvent(AccountUiEvent.EditNicknameClicked)

        assertNull(vm.uiState.value.dialog)
        assertFalse(auth.saveNickname("티라노대장"))
    }

    @Test
    fun `로그아웃은 확인 뒤 저장하고 기기 기록과 계정을 지운다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val device = newUserSnapshot(clock.now).withDinosaurs("eoraptor", "koreanosaurus")
        val store = FakeSaveSnapshotStore(clock, device)
        val vm = newViewModel(auth, store).vm

        vm.onEvent(AccountUiEvent.SignOutClicked)
        assertEquals(AccountDialog.ConfirmSignOut, vm.uiState.value.dialog)
        vm.onEvent(AccountUiEvent.SignOutConfirmed)
        advanceUntilIdle()

        assertEquals(device.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs) // 계정에는 남아 있다
        assertFalse(SaveMergeRules.hasProgress(store.data)) // 이 기기에서는 지워졌다
        assertEquals(AccountState(), auth.state.value) // → 앱이 시작 화면으로 옮긴다
        assertEquals(1, hatchScheduler.cancelCount)
        assertNull(playCharacter.state.value)
    }

    @Test
    fun `저장할 수 없으면 로그아웃하지 않고 알려 준다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val device = newUserSnapshot(clock.now).withDinosaurs("eoraptor")
        val store = FakeSaveSnapshotStore(clock, device)
        val vm = newViewModel(auth, store).vm
        cloud.goOffline()

        vm.onEvent(AccountUiEvent.SignOutClicked)
        vm.onEvent(AccountUiEvent.SignOutConfirmed)
        advanceUntilIdle()

        assertEquals(AccountDialog.SignOutFailed, vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.isWorking)
        assertEquals(device, store.data)
        assertTrue(auth.state.value.isGoogle)
        assertEquals(0, hatchScheduler.cancelCount)
        assertEquals("eoraptor", playCharacter.state.value)
    }
}
