package com.dinohatchery.feature.minigame.character

import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.usecase.SelectPlayCharacterUseCase
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newCharacterRoster
import com.dinohatchery.testutil.newObservePlayCharacter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.dinohatchery.core.designsystem.ability.toSummaryUi
import com.dinohatchery.testutil.TestAssets

/** 8단계: 캐릭터 선택 화면은 보유 공룡만 보여 주고, 탐험 중인 공룡은 고를 수 없다(FN-GAME-003). */
@OptIn(ExperimentalCoroutinesApi::class)
class CharacterSelectViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르 1마리
    private val playCharacter = FakePlayCharacterRepository()
    private val sound = FakeSoundManager()
    private val haptic = FakeHapticManager()

    private fun newViewModel() = CharacterSelectViewModel(
        observeRoster = newCharacterRoster(data, playCharacter),
        abilityCatalog = com.dinohatchery.testutil.FakeAbilityCatalogRepository(),
        selectPlayCharacter = SelectPlayCharacterUseCase(newCharacterRoster(data, playCharacter), playCharacter),
        soundManager = sound,
        hapticManager = haptic,
    )

    private fun TestScope.subscribe(vm: CharacterSelectViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private val CharacterSelectViewModel.cards get() = uiState.value.cards

    @Test
    fun `새 유저는 기본 캐릭터 벨로키랍토르 한 마리만 보이고 골라져 있다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        assertEquals(
            listOf(
                CharacterCardUi(
                    speciesId = "velociraptor",
                    name = "벨로키랍토르",
                    soundRes = "roar_velociraptor",
                    grade = EggGrade.COMMON,
                    isSelected = true,
                    isOnExpedition = false,
                    ability = com.dinohatchery.testutil.TestAssets.abilities.getValue("velociraptor").toSummaryUi(),
                ),
            ),
            vm.cards,
        )
    }

    @Test
    fun `보유 공룡만 도감 순으로 보이고 새로 부화하면 바로 늘어난다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        data.ownedDinosaurRepository.addOne("tyrannosaurus", now = 0L)
        data.ownedDinosaurRepository.addOne("eoraptor", now = 0L)

        assertEquals(listOf("eoraptor", "velociraptor", "tyrannosaurus"), vm.cards.map { it.speciesId })
    }

    @Test
    fun `카드를 누르면 바로 저장되고 울음소리가 나며 로비 캐릭터도 바뀐다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(CharacterSelectUiEvent.CardClicked("triceratops"))

        assertEquals("triceratops", playCharacter.state.value)
        assertEquals(listOf("triceratops"), vm.cards.filter { it.isSelected }.map { it.speciesId })
        assertEquals(listOf<SoundEffect>(SoundEffect.Roar("roar_triceratops")), sound.played)
        assertEquals(listOf(HapticType.TAP), haptic.performed)
        assertEquals("triceratops", newObservePlayCharacter(data, playCharacter)().first()?.id)
    }

    @Test
    fun `탐험 중인 공룡은 회색 카드이고 눌러도 아무 일도 없다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
        data.sendOnExpedition("triceratops")
        val vm = newViewModel()
        subscribe(vm)

        val away = vm.cards.single { it.speciesId == "triceratops" }
        assertTrue(away.isOnExpedition)

        vm.onEvent(CharacterSelectUiEvent.CardClicked("triceratops"))

        assertNull(playCharacter.state.value)
        assertTrue(sound.played.isEmpty())
        assertEquals(listOf("velociraptor"), vm.cards.filter { it.isSelected }.map { it.speciesId })
    }

    @Test
    fun `고른 공룡이 탐험을 떠나면 그동안 기본 캐릭터가 골라진 것으로 보인다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
        playCharacter.select("triceratops")
        val vm = newViewModel()
        subscribe(vm)

        data.sendOnExpedition("triceratops")

        assertEquals(listOf("velociraptor"), vm.cards.filter { it.isSelected }.map { it.speciesId })
        assertEquals("triceratops", playCharacter.state.value) // 고른 값은 지우지 않는다
    }

    @Test
    fun `30종 모두 카드 아래에 표대로 능력 아이콘·이름·설명·운석 보너스가 실린다`() = runTest {
        TestAssets.abilities.keys.forEach { data.ownedDinosaurRepository.addOne(it, now = 0L) }
        val vm = newViewModel()
        subscribe(vm)

        assertEquals(30, vm.cards.size)
        for (card in vm.cards) {
            val expected = TestAssets.abilities.getValue(card.speciesId)
            val ability = card.ability!!
            assertEquals(card.speciesId, expected.name, ability.name)
            assertEquals(card.speciesId, expected.description, ability.description)
            assertEquals(card.speciesId, expected.runnerAbilities.map { it.type }, ability.runnerTypes)
            assertEquals(card.speciesId, expected.meteorBonus, ability.meteorBonus)
        }
    }
}
