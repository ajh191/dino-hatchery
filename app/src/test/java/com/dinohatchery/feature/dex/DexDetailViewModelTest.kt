package com.dinohatchery.feature.dex

import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DexDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르 1마리
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher)
    private val sound = sounds.sound

    private fun newViewModel(speciesId: String) = DexDetailViewModel(
        speciesId = speciesId,
        observeDex = ObserveDexUseCase(FakeCatalogRepository(), data.ownedDinosaurRepository),
        abilityCatalog = com.dinohatchery.testutil.FakeAbilityCatalogRepository(),
        affectionRepository = data.affectionRepository,
        observePetCount = com.dinohatchery.testutil.newObservePetCount(data),
        itemRepository = data.itemRepository,
        petDinosaur = com.dinohatchery.testutil.newPetDinosaur(data, sounds.bus),
        feedSnack = com.dinohatchery.testutil.newFeedSnack(data, sounds.bus),
        gameEventBus = sounds.bus,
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
            assertEquals("상식은 3개(16-4)", 3, facts.size)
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

        assertEquals(listOf("velociraptor"), sound.roars)
    }

    @Test
    fun `미획득 공룡은 눌러도 울음소리가 나지 않는다`() = runTest {
        val vm = newViewModel("tyrannosaurus")
        subscribe(vm)

        vm.tapImage()

        assertTrue(sound.roars.isEmpty())
    }

    @Test
    fun `불러오기 전에는 눌러도 아무 소리도 나지 않는다`() {
        val vm = newViewModel("velociraptor")

        vm.tapImage()

        assertEquals(DexDetailUiState.Loading, vm.uiState.value)
        assertTrue(sound.roars.isEmpty())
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

    // ─── 16절 호감도 ───

    private fun DexDetailViewModel.discovered() = uiState.value as DexDetailUiState.Discovered

    @Test
    fun `처음에는 하트 1 - 상식 1 만 열리고 상식 2·3 은 자물쇠다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)
        val state = vm.discovered()
        assertEquals(1, state.affection.level)
        assertEquals(FactUi.Open(state.species.facts[0]), state.facts[0])
        assertEquals(listOf(FactUi.Locked(3), FactUi.Locked(5)), state.facts.drop(1))
        assertEquals(0, state.petsUsedToday)
    }

    @Test
    fun `쓰다듬기 3번 하면 4번째는 막히고 내일 또 안내 팝업이 뜬다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)
        repeat(3) { vm.onEvent(DexDetailUiEvent.PetClicked) }
        assertEquals(3, vm.discovered().petsUsedToday)
        assertTrue(vm.discovered().petsDone)
        assertNull(vm.discovered().dialog)
        assertEquals(DinoReactionKind.PET, vm.discovered().reaction?.kind)

        vm.onEvent(DexDetailUiEvent.PetClicked)

        assertEquals(DexDetailDialog.PetLimit, vm.discovered().dialog)
        assertEquals(3, data.affectionsState.value.getValue("velociraptor").points)
        assertEquals(3, sound.played.count { it == SoundKey.PET_STROKE })
    }

    @Test
    fun `간식 주기 - 고르기 팝업에서 맞는 간식을 주면 먹고 하트 점수가 오른다`() = runTest {
        data.itemsState.value = data.itemsState.value + (Snack.MEAT.item to 1)
        val vm = newViewModel("velociraptor")
        subscribe(vm)
        assertEquals(1, vm.discovered().snacks[Snack.MEAT])

        vm.onEvent(DexDetailUiEvent.FeedClicked)
        assertEquals(DexDetailDialog.SnackPicker, vm.discovered().dialog)
        vm.onEvent(DexDetailUiEvent.SnackPicked(Snack.MEAT))

        assertNull(vm.discovered().dialog)
        assertEquals(DinoReaction(vm.discovered().reaction!!.id, DinoReactionKind.EAT, gained = 3), vm.discovered().reaction)
        assertEquals(0, vm.discovered().snacks[Snack.MEAT])
        assertEquals(listOf(SoundKey.SNACK_EAT), sound.played.filter { it == SoundKey.SNACK_EAT })
    }

    @Test
    fun `식성에 맞지 않는 간식은 고개를 젓고 좋아하는 간식을 알려 준다 - 간식은 그대로`() = runTest {
        data.itemsState.value = data.itemsState.value + (Snack.LEAF.item to 1)
        val vm = newViewModel("velociraptor")
        subscribe(vm)

        vm.onEvent(DexDetailUiEvent.FeedClicked)
        vm.onEvent(DexDetailUiEvent.SnackPicked(Snack.LEAF))

        assertEquals(DexDetailDialog.SnackRefused(Snack.LEAF, favorite = Snack.MEAT), vm.discovered().dialog)
        assertEquals(DinoReactionKind.REFUSE, vm.discovered().reaction?.kind)
        assertEquals(1, vm.discovered().snacks[Snack.LEAF])
        assertTrue(SoundKey.SNACK_NO in sound.played)
    }

    @Test
    fun `간식이 없으면 상점에서 사기로 상점 간식 목록에 간다`() = runTest {
        val vm = newViewModel("velociraptor")
        subscribe(vm)
        vm.onEvent(DexDetailUiEvent.FeedClicked)
        vm.onEvent(DexDetailUiEvent.BuySnacksClicked)

        assertNull(vm.discovered().dialog)
        assertEquals(DexDetailEffect.NavigateToShopSnacks, vm.effects.first())
    }

    @Test
    fun `하트 3 이 되면 상식 2 가 열리고 하트 5 면 간식 주기는 열리지 않는다`() = runTest {
        data.affectionsState.value = mapOf("velociraptor" to Affection("velociraptor", points = 25, level = 3, rewardedLevel = 3))
        val vm = newViewModel("velociraptor")
        subscribe(vm)
        assertEquals(listOf(true, true, false), vm.discovered().facts.map { it is FactUi.Open })

        data.affectionsState.value = mapOf("velociraptor" to Affection("velociraptor", points = 70, level = 5, rewardedLevel = 5))
        assertTrue(vm.discovered().facts.all { it is FactUi.Open })
        assertTrue(vm.discovered().affection.isMaxed)
        assertFalse(vm.discovered().petsDone)
        vm.onEvent(DexDetailUiEvent.FeedClicked)
        assertNull(vm.discovered().dialog)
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
