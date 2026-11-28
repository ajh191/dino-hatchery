package com.dinohatchery.feature.minigame.meteor

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.SettleMeteorGameUseCase
import com.dinohatchery.testutil.FakeAbilityCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeHapticManager
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newObservePlayCharacter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/** 명세 12-2·12-4: 운석 부수기 화면이 플레이 공룡과 그 보너스로 동작하고 보여 주는지. */
@OptIn(ExperimentalCoroutinesApi::class)
class MeteorBonusViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser()
    private val clock = data.clock
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher, clock)
    private val sound = sounds.sound
    private val effects = mutableListOf<MeteorEffect>()

    /** [speciesId] 를 보유시키고 플레이 공룡으로 고른 상태. */
    private suspend fun newViewModel(speciesId: String): MeteorViewModel {
        data.ownedDinosaurRepository.addOne(speciesId, clock.nowMillis())
        return MeteorViewModel(
            settleMeteorGame = SettleMeteorGameUseCase(
                transactionRunner = data.transactionRunner,
                grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, clock, Random(0)),
                miniGameRecordRepository = data.miniGameRecordRepository,
                random = FixedRandom(NO_BONUS),
                gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
            ),
            miniGameRecordRepository = data.miniGameRecordRepository,
            observePlayCharacter = newObservePlayCharacter(data, FakePlayCharacterRepository(speciesId)),
            abilityCatalog = FakeAbilityCatalogRepository(),
            gameEventBus = sounds.bus,
            hapticManager = FakeHapticManager(),
            clock = clock,
            applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
            dinosaurCatalog = com.dinohatchery.testutil.FakeCatalogRepository(),
        )
    }

    private fun TestScope.subscribe(vm: MeteorViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effects.toList(effects) }
    }

    private fun MeteorViewModel.tap() = onEvent(MeteorUiEvent.MeteorTapped(x = 10f, y = 20f))

    private fun MeteorViewModel.frames(millis: Long) {
        var left = millis
        while (left > 0) {
            val step = minOf(FRAME_MILLIS, left)
            clock.advance(step)
            onFrame()
            left -= step
        }
    }

    /** 0.11초마다 한 번 두드리며 부서질 때까지(최대 [maxTaps]). */
    private fun MeteorViewModel.tapUntilBroken(maxTaps: Int): Int {
        var taps = 0
        while (taps < maxTaps && uiState.value.canTap) {
            tap()
            taps++
            frames(TAP_INTERVAL_MILLIS)
        }
        return taps
    }

    private fun TestScope.showResult() {
        advanceTimeBy(GameConfig.Meteor.FINISH_PAUSE_MILLIS + 1)
        runCurrent()
    }

    @Test
    fun `공룡과 보너스가 화면 상태에 실린다`() = runTest {
        val vm = newViewModel("triceratops")
        subscribe(vm)
        with(vm.uiState.value) {
            assertEquals("triceratops", characterSpeciesId)
            assertEquals("트리케라톱스", characterName)
            assertEquals(MeteorBonusType.WEAK_SPOT, meteorBonus?.type)
            assertEquals(120, tapsToBreak) // 약점은 맞힐지 모르므로 안내에는 세지 않는다
            assertTrue(weakSpot != null) // 시작 전에도 첫 약점이 보인다
        }
    }

    @Test
    fun `WEAK_SPOT 약점을 누르면 5 깎이고 금빛 연출과 약점 효과음, 약점은 사라진다`() = runTest {
        val vm = newViewModel("stegosaurus")
        subscribe(vm)
        val spot = vm.uiState.value.weakSpot!!
        vm.onEvent(MeteorUiEvent.MeteorTapped(x = 10f, y = 20f, fx = spot.center.x, fy = spot.center.y))
        assertEquals(GameConfig.Meteor.DURABILITY - 5, vm.uiState.value.remainingDurability)
        assertTrue(effects.any { it is MeteorEffect.Hit && it.weakSpot && it.strong })
        assertTrue(SoundKey.METEOR_WEAK_HIT in sound.played)
        assertEquals(null, vm.uiState.value.weakSpot)
        vm.frames(3_000)
        assertEquals(1, vm.uiState.value.weakSpot?.index)
        vm.frames(1_300)
        assertEquals(null, vm.uiState.value.weakSpot) // 1.2초 뒤 사라짐
    }

    @Test
    fun `COMBO 공룡(파키케팔로)은 쉬지 않고 두드리면 콤보가 쌓이고 67번에 부서진다`() = runTest {
        val vm = newViewModel("pachycephalosaurus")
        subscribe(vm)
        assertEquals(67, vm.uiState.value.tapsToBreak)
        repeat(12) {
            vm.tap()
            vm.frames(TAP_INTERVAL_MILLIS)
        }
        assertEquals(12, vm.uiState.value.combo)
        assertTrue(vm.uiState.value.showsCombo)
        assertTrue(SoundKey.METEOR_COMBO in sound.played) // 10번째 탭
        vm.frames(500)
        assertEquals(0, vm.uiState.value.combo) // 0.4초 넘게 쉬면 사라짐
    }

    @Test
    fun `FINISHER 공룡(안킬로)은 30퍼센트 아래에서 반짝이며 알리고 102번에 부서진다`() = runTest {
        val vm = newViewModel("ankylosaurus")
        subscribe(vm)
        assertEquals(102, vm.uiState.value.tapsToBreak)
        repeat(83) {
            vm.tap()
            vm.frames(TAP_INTERVAL_MILLIS)
        }
        assertTrue(!vm.uiState.value.isFinisherActive)
        assertTrue(SoundKey.METEOR_FINISHER !in sound.played)
        vm.tap()
        assertTrue(vm.uiState.value.isFinisherActive)
        assertTrue(SoundKey.METEOR_FINISHER in sound.played)
    }

    @Test
    fun `TIME 공룡(벨로키랍토르)은 18초, 전설 아닌 BITE 는 80탭이면 부순다`() = runTest {
        val raptor = newViewModel("velociraptor")
        subscribe(raptor)
        assertEquals(18_000L, raptor.uiState.value.timeLimitMillis)
        assertEquals(18, raptor.uiState.value.secondsLeft)

        val dilo = newViewModel("dilophosaurus")
        subscribe(dilo)
        assertEquals(80, dilo.uiState.value.tapsToBreak)
    }

    @Test
    fun `COMBO 전설 아닌 공룡도 결과까지 이어진다`() = runTest {
        val vm = newViewModel("protoceratops")
        subscribe(vm)
        assertEquals(67, vm.tapUntilBroken(maxTaps = 200))
        showResult()
        assertTrue((vm.uiState.value.phase as MeteorScreenPhase.Result).run.broken)
    }

    @Test
    fun `REWARD 전설(브라키오)은 부수면 골드 400, 실패하면 그대로 30`() = runTest {
        val vm = newViewModel("brachiosaurus")
        subscribe(vm)
        vm.tapUntilBroken(maxTaps = 200)
        showResult()
        val result = vm.uiState.value.phase as MeteorScreenPhase.Result
        assertEquals(Reward.Gold(400), result.settlement!!.reward.base)

        vm.onEvent(MeteorUiEvent.RetryClicked)
        vm.tap()
        vm.frames(16_000)
        showResult()
        val failed = vm.uiState.value.phase as MeteorScreenPhase.Result
        assertEquals(Reward.Gold(30), failed.settlement!!.reward.base)
    }

    @Test
    fun `HELPER 공룡(오비랍토르)은 1초마다 대신 두드리고 연출을 보낸다`() = runTest {
        val vm = newViewModel("oviraptor")
        subscribe(vm)
        assertTrue(vm.uiState.value.hasHelper)
        vm.tap() // 시작
        vm.frames(3_050)

        assertEquals(3, effects.count { it is MeteorEffect.HelperHit })
        assertEquals(GameConfig.Meteor.DURABILITY - 1 - 3, vm.uiState.value.remainingDurability)
        assertTrue(SoundKey.HELPER_TAP in sound.played)
    }

    @Test
    fun `HELPER 는 쉬는 동안 두드리지 않는다`() = runTest {
        val vm = newViewModel("koreanosaurus")
        subscribe(vm)
        vm.tap()
        vm.frames(500)
        vm.onEvent(MeteorUiEvent.PauseClicked)
        vm.frames(5_000)
        assertEquals(0, effects.count { it is MeteorEffect.HelperHit })
    }

    @Test
    fun `보너스 없는 공룡처럼 보이는 일은 없다 - 30종 모두 보너스가 실린다`() = runTest {
        for (id in FakeAbilityCatalogRepository().getAll().keys) {
            val vm = newViewModel(id)
            subscribe(vm)
            assertTrue(id, vm.uiState.value.meteorBonus != null)
        }
    }

    @Test
    fun `디버그 메뉴로 고른 공룡은 보유하지 않아도 그 공룡과 보너스로 한다`() = runTest {
        val vm = MeteorViewModel(
            settleMeteorGame = SettleMeteorGameUseCase(
                transactionRunner = data.transactionRunner,
                grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, clock, Random(0)),
                miniGameRecordRepository = data.miniGameRecordRepository,
                random = FixedRandom(NO_BONUS),
                gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
            ),
            miniGameRecordRepository = data.miniGameRecordRepository,
            observePlayCharacter = newObservePlayCharacter(data, FakePlayCharacterRepository()),
            abilityCatalog = FakeAbilityCatalogRepository(),
            gameEventBus = sounds.bus,
            hapticManager = FakeHapticManager(),
            clock = clock,
            applicationScope = CoroutineScope(mainDispatcherRule.testDispatcher),
            dinosaurCatalog = com.dinohatchery.testutil.FakeCatalogRepository(),
            savedStateHandle = androidx.lifecycle.SavedStateHandle(mapOf(MeteorRoute.DEBUG_SPECIES_ID_KEY to "therizinosaurus")),
        )
        subscribe(vm)
        assertEquals("therizinosaurus", vm.uiState.value.characterSpeciesId)
        assertTrue(vm.uiState.value.hasHelper)
    }

    private companion object {
        const val NO_BONUS = 99
        const val FRAME_MILLIS = 16L
        const val TAP_INTERVAL_MILLIS = 110L
    }
}
