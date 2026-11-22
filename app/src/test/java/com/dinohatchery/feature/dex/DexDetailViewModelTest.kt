package com.dinohatchery.feature.dex

import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DexDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르 1마리
    private val sound = FakeSoundManager()

    private fun newViewModel(speciesId: String) = DexDetailViewModel(
        speciesId = speciesId,
        observeDex = ObserveDexUseCase(FakeCatalogRepository(), data.ownedDinosaurRepository),
        abilityCatalog = com.dinohatchery.testutil.FakeAbilityCatalogRepository(),
        soundManager = sound,
        gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
    )

    private fun TestScope.subscribe(vm: DexDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private fun DexDetailViewModel.tapImage() = onEvent(DexDetailUiEvent.ImageTapped)

    @Test
    fun `보유한 공룡은 모든 생태 정보를 보여 준다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)

        val state = vm.uiState.value as DexDetailUiState.Discovered
        assertEquals(14, state.number)
        assertEquals(1, state.ownedCount)
        with(state.species) {
            assertEquals("벨로키랍토르", nameKo)
            assertEquals("Velociraptor", nameEn)
            assertEquals("후기 백악기", periodDetail)
            assertEquals("몽골, 중국", region)
            assertTrue("상식은 2~3개", facts.size in 2..3)
        }
    }

    @Test
    fun `미획득 공룡은 실루엣과 시대만 힌트로 준다`() = runTest {
        val vm = newViewModel("tyrannosaurus")
        subscribe(vm)

        assertEquals(
            DexDetailUiState.Locked(number = 27, speciesId = "tyrannosaurus", periodDetail = "후기 백악기"),
            vm.uiState.value,
        )
    }

    @Test
    fun `도감에 없는 공룡 id 는 찾을 수 없음 상태다`() = runTest {
        val vm = newViewModel("not_a_dinosaur")
        subscribe(vm)

        assertEquals(DexDetailUiState.NotFound, vm.uiState.value)
    }

    @Test
    fun `보유한 공룡 그림을 누르면 그 공룡의 울음소리를 낸다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)

        vm.tapImage()

        assertEquals(listOf<SoundEffect>(SoundEffect.Roar("roar_velociraptor")), sound.played)
    }

    @Test
    fun `미획득 공룡은 눌러도 울음소리가 나지 않는다`() = runTest {
        val vm = newViewModel("tyrannosaurus")
        subscribe(vm)

        vm.tapImage()

        assertTrue(sound.played.isEmpty())
    }

    @Test
    fun `불러오기 전에는 눌러도 아무 소리도 나지 않는다`() {
        val vm = newViewModel("velociraptor")

        vm.tapImage()

        assertEquals(DexDetailUiState.Loading, vm.uiState.value)
        assertTrue(sound.played.isEmpty())
    }

    @Test
    fun `상세를 보는 중에 부화하면 실루엣이 바로 컬러 정보로 바뀐다`() = runTest {
        val vm = newViewModel("tyrannosaurus")
        subscribe(vm)
        assertTrue(vm.uiState.value is DexDetailUiState.Locked)

        data.ownedDinosaurRepository.addOne("tyrannosaurus", now = 0L)

        val state = vm.uiState.value as DexDetailUiState.Discovered
        assertEquals("tyrannosaurus", state.species.id)
        assertEquals(1, state.ownedCount)
    }

    @Test
    fun `보유 수가 늘면 상세의 보유 수도 바로 늘어난다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)

        data.ownedDinosaurRepository.addOne("velociraptor", now = 0L)

        assertEquals(2, (vm.uiState.value as DexDetailUiState.Discovered).ownedCount)
    }

    @Test
    fun `보유한 공룡은 미니게임 능력 칸에 이름·설명·왜 이런 능력일까가 실린다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)
        val ability = (vm.uiState.value as DexDetailUiState.Discovered).ability!!
        assertEquals("깃털 2단 점프", ability.name)
        assertEquals("깃털이 있는 날렵한 공룡이에요.", ability.trait)
    }

    @Test
    fun `30종 모두 획득하면 능력이 보이고, 미획득이면 능력 정보를 들고 있지 않는다`() = runTest {
        for (id in com.dinohatchery.testutil.TestAssets.abilities.keys) {
            val locked = newViewModel(id)
            subscribe(locked)
            if (id != "velociraptor") assertTrue(id, locked.uiState.value is DexDetailUiState.Locked)
        }
        com.dinohatchery.testutil.TestAssets.abilities.keys.forEach { data.ownedDinosaurRepository.addOne(it, now = 0L) }
        for ((id, expected) in com.dinohatchery.testutil.TestAssets.abilities) {
            val vm = newViewModel(id)
            subscribe(vm)
            val ability = (vm.uiState.value as DexDetailUiState.Discovered).ability!!
            assertEquals(id, expected.trait, ability.trait)
            assertEquals(id, expected.meteorBonus, ability.meteorBonus)
        }
    }
}
