package com.dinohatchery.feature.minigame.lobby

import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.usecase.ObservePlayCharacterUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MiniGameLobbyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser()

    private fun newViewModel() = MiniGameLobbyViewModel(
        observePlayCharacter = ObservePlayCharacterUseCase(FakeCatalogRepository()),
        miniGameRecordRepository = data.miniGameRecordRepository,
    )

    @Test
    fun `불러오기 전에는 로딩 상태다`() {
        assertTrue(newViewModel().uiState.value.isLoading)
    }

    @Test
    fun `플레이 캐릭터는 벨로키랍토르이고 기록이 없으면 0 이다`() = runTest {
        val vm = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        with(vm.uiState.value) {
            assertEquals(false, isLoading)
            assertEquals(PlayCharacterUi("벨로키랍토르", "dino_velociraptor", EggGrade.COMMON), character)
            assertEquals(0L, runnerBestScore)
        }
    }

    @Test
    fun `최고 기록이 바뀌면 로비에도 바로 보인다`() = runTest {
        val vm = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        data.miniGameRecordRepository.submit(MiniGameType.RUNNER, 321)

        assertEquals(321L, vm.uiState.value.runnerBestScore)
    }
}
