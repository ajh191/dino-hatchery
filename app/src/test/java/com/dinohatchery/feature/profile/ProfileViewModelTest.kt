package com.dinohatchery.feature.profile

import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.usecase.SaveNicknameUseCase
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeCloudSaveDataSource
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeLocalChangeSource
import com.dinohatchery.testutil.FakeSaveSnapshotStore
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newObserveProfile
import com.dinohatchery.testutil.newSelectProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** FN-SYS-006 프로필 화면(D-318: 닉네임 정하기·바꾸기 포함). */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser().own("triceratops")
    private val clock = FakeClock()
    private val cloud = FakeCloudSaveDataSource()

    private fun TestScope.newViewModel(auth: FakeAuthRepository = FakeAuthRepository.guest()): ProfileViewModel {
        val sync = SyncManager(FakeSaveSnapshotStore(clock), cloud, auth, FakeLocalChangeSource(), clock, backgroundScope)
        val vm = ProfileViewModel(auth, newObserveProfile(data), newSelectProfile(data), SaveNicknameUseCase(auth, sync))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        return vm
    }

    private val ProfileViewModel.currentId get() = uiState.value.roster?.current?.id

    @Test
    fun `게스트도 로그인 사용자도 보유한 공룡을 고르면 바로 바뀐다`() = runTest {
        listOf(FakeAuthRepository.guest(), FakeAuthRepository.google("uid-1", "공룡 박사")).forEach { auth ->
            data.profileState.value = null
            val vm = newViewModel(auth)
            assertEquals("velociraptor", vm.currentId)

            vm.onEvent(ProfileUiEvent.DinoClicked("triceratops"))
            runCurrent()

            assertEquals("triceratops", vm.currentId)
            assertEquals("triceratops", data.profileState.value)
        }
    }

    @Test
    fun `이름은 계정 상태를 따른다`() = runTest {
        assertEquals(AccountProfile.Guest, newViewModel().uiState.value.account)
        val google = newViewModel(FakeAuthRepository.google("uid-1", "공룡 박사"))
        assertEquals(AccountProfile.Google("공룡 박사"), google.uiState.value.account)
    }

    @Test
    fun `미획득 공룡을 누르면 저장하지 않고 안내를 잠깐 보여 준다`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = newViewModel()

        vm.onEvent(ProfileUiEvent.DinoClicked("tyrannosaurus"))
        runCurrent()
        assertTrue(vm.uiState.value.showLockedHint)
        assertEquals("velociraptor", vm.currentId)
        assertNull(data.profileState.value)

        advanceTimeBy(ProfileViewModel.LOCKED_HINT_MILLIS + 1)
        assertFalse(vm.uiState.value.showLockedHint)
    }

    @Test
    fun `게스트는 닉네임 버튼이 없고 눌러도 팝업이 열리지 않는다`() = runTest {
        val vm = newViewModel()
        assertFalse(vm.uiState.value.canEditNickname)

        vm.onEvent(ProfileUiEvent.EditNicknameClicked)
        assertNull(vm.uiState.value.nicknameEdit)
    }

    @Test
    fun `Google 사용자는 닉네임을 정하고 바꿀 수 있고 이름이 바로 바뀐다`() = runTest {
        val auth = FakeAuthRepository.google("uid-1", "공룡 박사")
        val vm = newViewModel(auth)
        assertTrue(vm.uiState.value.canEditNickname)
        assertNull(vm.uiState.value.nickname)

        vm.onEvent(ProfileUiEvent.EditNicknameClicked)
        assertEquals(NicknameEdit(current = null), vm.uiState.value.nicknameEdit)
        vm.onEvent(ProfileUiEvent.NicknameConfirmed("티라노대장"))
        advanceUntilIdle()
        assertNull(vm.uiState.value.nicknameEdit)
        assertEquals("티라노대장", vm.uiState.value.nickname)
        assertEquals(AccountProfile.Google("티라노대장"), vm.uiState.value.account)
        runCurrent() // 업로드는 앱 스코프(backgroundScope)에서 돈다
        assertEquals("티라노대장", cloud.documents.getValue("uid-1").nickname)

        // 바꿀 때는 지금 닉네임을 채워 둔다. [취소] 하면 그대로다.
        vm.onEvent(ProfileUiEvent.EditNicknameClicked)
        assertEquals(NicknameEdit(current = "티라노대장"), vm.uiState.value.nicknameEdit)
        vm.onEvent(ProfileUiEvent.NicknameDismissed)
        assertNull(vm.uiState.value.nicknameEdit)
        assertEquals("티라노대장", auth.state.value.nickname)
    }

    @Test
    fun `닉네임 저장에 실패하면 팝업을 둔 채 다시 해 보자고 알린다`() = runTest {
        val auth = FakeAuthRepository.google("uid-1", "공룡 박사")
        val vm = newViewModel(auth)
        auth.failNicknameSave = true

        vm.onEvent(ProfileUiEvent.EditNicknameClicked)
        vm.onEvent(ProfileUiEvent.NicknameConfirmed("공룡왕"))
        advanceUntilIdle()
        assertEquals(NicknameEdit(current = null, saveFailed = true), vm.uiState.value.nicknameEdit)
        assertNull(auth.state.value.nickname)

        auth.failNicknameSave = false
        vm.onEvent(ProfileUiEvent.NicknameConfirmed("공룡왕"))
        advanceUntilIdle()
        assertNull(vm.uiState.value.nicknameEdit)
        assertEquals("공룡왕", auth.state.value.nickname)
    }

    @Test
    fun `화면을 떠나도(Closed) 쓰던 닉네임 팝업은 닫히지 않는다`() = runTest {
        val vm = newViewModel(FakeAuthRepository.google("uid-1", "공룡 박사"))
        vm.onEvent(ProfileUiEvent.EditNicknameClicked)
        vm.onEvent(ProfileUiEvent.Closed)
        assertEquals(NicknameEdit(current = null), vm.uiState.value.nicknameEdit)
    }

    @Test
    fun `보유한 공룡을 고르거나 화면을 떠나면 안내가 바로 사라진다`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = newViewModel()

        vm.onEvent(ProfileUiEvent.DinoClicked("tyrannosaurus"))
        vm.onEvent(ProfileUiEvent.DinoClicked("triceratops"))
        runCurrent()
        assertFalse(vm.uiState.value.showLockedHint)

        vm.onEvent(ProfileUiEvent.DinoClicked("tyrannosaurus"))
        runCurrent()
        assertTrue(vm.uiState.value.showLockedHint)
        vm.onEvent(ProfileUiEvent.Closed)
        runCurrent()
        assertFalse(vm.uiState.value.showLockedHint)
    }
}
