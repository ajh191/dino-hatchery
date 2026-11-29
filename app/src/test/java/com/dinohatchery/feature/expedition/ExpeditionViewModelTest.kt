package com.dinohatchery.feature.expedition

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.FakeExpeditionScheduler
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newClaimExpeditionReward
import com.dinohatchery.testutil.newObserveExpeditionBoard
import com.dinohatchery.testutil.newStartExpedition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 4.2 탐험하기 완료 기준: 남은 시간이 줄어들고, 기기 시간을 앞으로 돌리면 [보상 받기] 로 바뀌며, 받으면 선물이 들어온다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExpeditionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val hour = GameConfig.Expedition.HOUR_MILLIS
    private val data = FakeGameData().seedNewUser().own("eoraptor", "triceratops")
    private val scheduler = FakeExpeditionScheduler()
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher)
    private val sound = sounds.sound

    private fun newViewModel() = ExpeditionViewModel(
        observeBoard = newObserveExpeditionBoard(data),
        claimExpeditionReward = newClaimExpeditionReward(data, scheduler, FixedRandom(99)),
        clock = data.clock,
        gameEventBus = sounds.bus,
        cancelExpedition = com.dinohatchery.testutil.newCancelExpedition(data, scheduler),
    )

    private fun TestScope.subscribe(vm: ExpeditionViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private fun ExpeditionViewModel.card(destinationId: String) =
        uiState.value.cards.single { it.destinationId == destinationId }

    @Test
    fun `보상을 받으면 함께 간 공룡마다 더 친해졌어요 한 줄이 붙는다(16-2 호감도 +2)`() = runTest {
        // 실제 앱처럼 AffectionTracker 가 버스를 듣고, 보상 UseCase 도 같은 버스로 ExpeditionClaimed 를 보낸다.
        com.dinohatchery.domain.affection.AffectionTracker(sounds.bus, com.dinohatchery.testutil.newGrantPlayAffection(data, sounds.bus))
            .start(kotlinx.coroutines.CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))
        newStartExpedition(data, scheduler)("volcano", listOf("eoraptor", "triceratops"), 1)
        data.clock.advance(hour)
        val vm = ExpeditionViewModel(
            observeBoard = newObserveExpeditionBoard(data),
            claimExpeditionReward = newClaimExpeditionReward(data, scheduler, FixedRandom(99), sounds.bus),
            clock = data.clock,
            gameEventBus = sounds.bus,
            cancelExpedition = com.dinohatchery.testutil.newCancelExpedition(data, scheduler),
        )
        subscribe(vm)
        val id = (vm.card("volcano") as DestinationCardUi.Finished).expeditionId

        vm.onEvent(ExpeditionUiEvent.ClaimClicked(id))

        assertTrue(vm.uiState.value.dialog is ExpeditionDialog.Claimed)
        assertEquals(
            listOf("에오랍토르" to 2, "트리케라톱스" to 2),
            vm.uiState.value.affectionGains.map { it.name to it.gained },
        )
        assertEquals(2, data.affectionsState.value.getValue("triceratops").points)

        vm.onEvent(ExpeditionUiEvent.DismissDialog)
        assertTrue(vm.uiState.value.affectionGains.isEmpty())
    }

    @Test
    fun `탐험 중에 그만두기를 확인하면 공룡들이 돌아오고 선물·호감도는 없다(D-301)`() = runTest {
        newStartExpedition(data, scheduler)("volcano", listOf("eoraptor", "triceratops"), 4)
        val goldBefore = data.walletState.value.gold
        val vm = newViewModel()
        subscribe(vm)
        val id = (vm.card("volcano") as DestinationCardUi.InProgress).expeditionId

        vm.onEvent(ExpeditionUiEvent.CancelClicked(id))
        assertEquals(ExpeditionDialog.ConfirmCancel("volcano", id), vm.uiState.value.dialog)
        // [계속 탐험할게요] → 그대로.
        vm.onEvent(ExpeditionUiEvent.DismissDialog)
        assertTrue(vm.card("volcano") is DestinationCardUi.InProgress)

        vm.onEvent(ExpeditionUiEvent.CancelClicked(id))
        vm.onEvent(ExpeditionUiEvent.ConfirmCancel)

        assertEquals(ExpeditionDialog.Cancelled("volcano"), vm.uiState.value.dialog)
        assertEquals(DestinationCardUi.Idle("volcano"), vm.card("volcano"))
        assertTrue(data.expeditionRepository.getActive().isEmpty())
        assertEquals(goldBefore, data.walletState.value.gold)
        assertTrue(data.affectionsState.value.isEmpty())
        assertTrue(vm.uiState.value.affectionGains.isEmpty())
        assertEquals(listOf(id), scheduler.cancelled)
    }

    @Test
    fun `처음에는 탐험지 3곳이 모두 쉬고 있다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        assertEquals(
            GameConfig.Expedition.DESTINATION_IDS.map { DestinationCardUi.Idle(it) },
            vm.uiState.value.cards,
        )
    }

    @Test
    fun `탐험 중이면 남은 시간이 1초마다 줄고 기기 시간을 돌리면 보상 받기로 바뀐다`() = runTest {
        newStartExpedition(data, scheduler)("volcano", listOf("eoraptor", "triceratops"), 4)
        val vm = newViewModel()
        subscribe(vm)

        val inProgress = vm.card("volcano") as DestinationCardUi.InProgress
        assertEquals(4 * hour, inProgress.remainingMillis)
        assertEquals(listOf("eoraptor", "triceratops"), inProgress.party.map { it.speciesId })
        assertEquals(listOf("에오랍토르", "트리케라톱스"), inProgress.party.map { it.name })

        data.clock.advance(1_000)
        advanceTimeBy(1_001)
        assertEquals(4 * hour - 1_000, (vm.card("volcano") as DestinationCardUi.InProgress).remainingMillis)

        data.clock.now += 4 * hour // 기기 시간을 앞으로 돌린다
        advanceTimeBy(1_001)
        assertTrue(vm.card("volcano") is DestinationCardUi.Finished)
        assertTrue(vm.card("ancient_forest") is DestinationCardUi.Idle)
    }

    @Test
    fun `보상 받기를 누르면 선물 팝업이 뜨고 탐험지는 다시 쉰다`() = runTest {
        newStartExpedition(data, scheduler)("ancient_forest", listOf("eoraptor", "triceratops"), 1)
        data.clock.advance(hour)
        val vm = newViewModel()
        subscribe(vm)
        val finished = vm.card("ancient_forest") as DestinationCardUi.Finished

        vm.onEvent(ExpeditionUiEvent.ClaimClicked(finished.expeditionId))

        assertEquals(
            ExpeditionDialog.Claimed("ancient_forest", listOf(Reward.Gold(360))),
            vm.uiState.value.dialog,
        )
        assertEquals(1_000L + 360L, data.walletState.value.gold)
        assertEquals(DestinationCardUi.Idle("ancient_forest"), vm.card("ancient_forest"))
        assertEquals(listOf(SoundKey.REWARD_CLAIM, SoundKey.EXPEDITION_BACK), sound.played)

        vm.onEvent(ExpeditionUiEvent.DismissDialog)
        assertNull(vm.uiState.value.dialog)
    }

    @Test
    fun `저장에 실패하면 실패 팝업이고 카드는 그대로 보상 받기다`() = runTest {
        newStartExpedition(data, scheduler)("coastal_cliff", listOf("eoraptor"), 1)
        data.clock.advance(hour)
        data.failEarn = true
        val vm = newViewModel()
        subscribe(vm)
        val finished = vm.card("coastal_cliff") as DestinationCardUi.Finished

        vm.onEvent(ExpeditionUiEvent.ClaimClicked(finished.expeditionId))

        assertEquals(ExpeditionDialog.Failed, vm.uiState.value.dialog)
        assertTrue(vm.card("coastal_cliff") is DestinationCardUi.Finished)
        assertEquals(1_000L, data.walletState.value.gold)
    }
}
