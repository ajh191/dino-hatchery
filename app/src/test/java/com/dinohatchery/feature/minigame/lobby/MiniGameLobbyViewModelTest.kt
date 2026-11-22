package com.dinohatchery.feature.minigame.lobby

import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newObservePlayCharacter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MiniGameLobbyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser()
    private val playCharacter = FakePlayCharacterRepository()

    private fun newViewModel() = MiniGameLobbyViewModel(
        observePlayCharacter = newObservePlayCharacter(data, playCharacter),
        miniGameRecordRepository = data.miniGameRecordRepository,
        observeRunGoal = com.dinohatchery.testutil.newObserveRunGoal(data),
    )

    private fun TestScope.subscribe(vm: MiniGameLobbyViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    @Test
    fun `불러오기 전에는 로딩 상태다`() {
        assertTrue(newViewModel().uiState.value.isLoading)
    }

    @Test
    fun `플레이 캐릭터는 벨로키랍토르이고 기록이 없으면 0 이다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        with(vm.uiState.value) {
            assertEquals(false, isLoading)
            assertEquals(PlayCharacterUi("벨로키랍토르", "velociraptor", EggGrade.COMMON), character)
            assertEquals(0L, runnerBestScore)
            assertNull(meteorBestClearMillis)
        }
    }

    @Test
    fun `최고 기록이 바뀌면 로비에도 바로 보인다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        data.miniGameRecordRepository.submit(MiniGameType.RUNNER, 321)
        data.miniGameRecordRepository.submit(MiniGameType.METEOR, 12_345)

        assertEquals(321L, vm.uiState.value.runnerBestScore)
        assertEquals(12_345L, vm.uiState.value.meteorBestClearMillis)
    }

    @Test
    fun `캐릭터를 고르면 로비의 함께 뛸 친구도 바로 바뀐다`() = runTest {
        data.ownedDinosaurRepository.addOne("tyrannosaurus", now = 0L)
        val vm = newViewModel()
        subscribe(vm)

        playCharacter.select("tyrannosaurus")

        assertEquals(PlayCharacterUi("티라노사우루스", "tyrannosaurus", EggGrade.LEGENDARY), vm.uiState.value.character)
    }
}
