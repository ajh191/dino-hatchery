package com.dinohatchery.feature.profile

import com.dinohatchery.domain.model.AccountProfile
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newObserveProfile
import com.dinohatchery.testutil.newSelectProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** FN-SYS-006 프로필 팝업. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser().own("triceratops")

    private fun TestScope.newViewModel(auth: FakeAuthRepository = FakeAuthRepository.guest()): ProfileViewModel {
        val vm = ProfileViewModel(auth, newObserveProfile(data), newSelectProfile(data))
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
    fun `보유한 공룡을 고르거나 팝업을 닫으면 안내가 바로 사라진다`() = runTest(mainDispatcherRule.testDispatcher) {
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
