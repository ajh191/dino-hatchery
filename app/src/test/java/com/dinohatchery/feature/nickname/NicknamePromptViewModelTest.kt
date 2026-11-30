package com.dinohatchery.feature.nickname

import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.domain.model.toProfile
import com.dinohatchery.domain.usecase.SaveNicknameUseCase
import com.dinohatchery.domain.usecase.SkipNicknameUseCase
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeCloudSaveDataSource
import com.dinohatchery.testutil.FakeLocalChangeSource
import com.dinohatchery.testutil.FakeSaveSnapshotStore
import com.dinohatchery.testutil.MainDispatcherRule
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

/** Google 로그인 뒤 "닉네임을 정해 볼까요?" (D-314). */
@OptIn(ExperimentalCoroutinesApi::class)
class NicknamePromptViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = FakeClock()
    private val cloud = FakeCloudSaveDataSource()
    private val user = CloudUser(uid = "uid-1", displayName = "홍길동")

    private fun TestScope.newViewModel(auth: FakeAuthRepository): NicknamePromptViewModel {
        val sync = SyncManager(FakeSaveSnapshotStore(clock), cloud, auth, FakeLocalChangeSource(), clock, backgroundScope)
        val vm = NicknamePromptViewModel(auth, SaveNicknameUseCase(auth, sync), SkipNicknameUseCase(auth))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        return vm
    }

    private val NicknamePromptViewModel.isVisible get() = uiState.value.isVisible

    @Test
    fun `게스트에게는 묻지 않고 Google 로그인을 하면 묻는다`() = runTest {
        val auth = FakeAuthRepository.guest()
        val vm = newViewModel(auth)
        assertFalse(vm.isVisible)

        auth.saveGoogle(user, cloudSavedAt = null)
        assertTrue(vm.isVisible)
    }

    @Test
    fun `계정에 닉네임이 있으면 묻지 않는다`() = runTest {
        val auth = FakeAuthRepository()
        val vm = newViewModel(auth)

        auth.saveGoogle(user, cloudSavedAt = null, nickname = "티라노대장")

        assertFalse(vm.isVisible)
        assertEquals(AccountProfile.Google("티라노대장"), auth.state.value.toProfile())
    }

    @Test
    fun `정하면 닫히고 상단 바 이름이 Google 이름 대신 닉네임이 되며 클라우드에도 올라간다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val vm = newViewModel(auth)
        assertEquals(AccountProfile.Google("홍길동"), auth.state.value.toProfile())

        vm.onEvent(NicknamePromptEvent.Confirmed("티라노대장"))
        advanceUntilIdle()

        assertFalse(vm.isVisible)
        assertEquals(AccountProfile.Google("티라노대장"), auth.state.value.toProfile())
        runCurrent() // 업로드는 앱 스코프(backgroundScope)에서 돈다
        assertEquals("티라노대장", cloud.documents.getValue(user.uid).nickname)
    }

    @Test
    fun `나중에 하기를 고르면 앱을 다시 켜도 묻지 않고 Google 이름을 그대로 쓴다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val vm = newViewModel(auth)

        vm.onEvent(NicknamePromptEvent.Skipped)
        advanceUntilIdle()

        assertFalse(vm.isVisible)
        assertFalse(newViewModel(auth).isVisible)
        assertEquals(AccountProfile.Google("홍길동"), auth.state.value.toProfile())
    }

    @Test
    fun `뒤로 가기는 지금만 닫고 앱을 다시 켜면 한 번 더 묻는다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val vm = newViewModel(auth)

        vm.onEvent(NicknamePromptEvent.Closed)

        assertFalse(vm.isVisible)
        assertTrue(newViewModel(auth).isVisible)
    }

    @Test
    fun `로그아웃한 뒤 다시 로그인하면 다시 묻는다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val vm = newViewModel(auth)
        vm.onEvent(NicknamePromptEvent.Skipped)
        advanceUntilIdle()

        auth.clearAccount()
        auth.saveGoogle(user, cloudSavedAt = null)

        assertTrue(vm.isVisible)
    }

    @Test
    fun `저장하지 못하면 팝업을 그대로 두고 알려 준 뒤 다시 할 수 있다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName).apply { failNicknameSave = true }
        val vm = newViewModel(auth)

        vm.onEvent(NicknamePromptEvent.Confirmed("티라노대장"))
        advanceUntilIdle()
        assertTrue(vm.isVisible)
        assertTrue(vm.uiState.value.saveFailed)
        assertNull(auth.state.value.nickname)

        auth.failNicknameSave = false
        vm.onEvent(NicknamePromptEvent.Confirmed("티라노대장"))
        advanceUntilIdle()
        assertFalse(vm.isVisible)
        assertEquals("티라노대장", auth.state.value.nickname)
    }
}
