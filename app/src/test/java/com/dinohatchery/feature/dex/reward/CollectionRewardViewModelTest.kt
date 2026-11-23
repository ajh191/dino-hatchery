package com.dinohatchery.feature.dex.reward

import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.SoundHarness
import com.dinohatchery.testutil.newClaimCollectionReward
import com.dinohatchery.testutil.newObserveCollectionRewards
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

/** 2.3.1 도감 보상: 진행도 / [보상 받기] 활성화 / 받은 뒤 "받았어요"(중복 수령 불가). */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectionRewardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser()
    private val sounds = SoundHarness(mainDispatcherRule.testDispatcher)
    private val sound = sounds.sound

    private fun newViewModel() = CollectionRewardViewModel(
        observeCollectionRewards = newObserveCollectionRewards(data),
        claimCollectionReward = newClaimCollectionReward(data),
        gameEventBus = sounds.bus,
    )

    private fun TestScope.subscribe(vm: CollectionRewardViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private fun CollectionRewardViewModel.card(id: String) = uiState.value.cards.single { it.rewardId == id }

    @Test
    fun `7개 카드를 진행도와 함께 보여 준다`() = runTest {
        data.own("koreanosaurus")
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(
            listOf(
                "triassic_explorer", "jurassic_explorer", "cretaceous_explorer", "herbivore_friends",
                "carnivore_hunters", "korean_dinosaurs", "legendary_collector",
            ),
            state.cards.map { it.rewardId },
        )
        val korean = vm.card("korean_dinosaurs")
        assertEquals(1 to 2, korean.current to korean.target)
        assertEquals(CollectionRewardState.IN_PROGRESS, korean.state)
        assertEquals(0.5f, korean.progressFraction)
        // 벨로키랍토르(백악기·육식)는 처음부터 있다.
        assertEquals(2 to 17, vm.card("cretaceous_explorer").let { it.current to it.target })
    }

    @Test
    fun `다 모으면 받기 버튼이 켜지고 받으면 선물 팝업과 받았어요로 바뀐다`() = runTest {
        data.own("koreanosaurus", "koreaceratops")
        val vm = newViewModel()
        subscribe(vm)
        assertEquals(CollectionRewardState.CLAIMABLE, vm.card("korean_dinosaurs").state)
        assertEquals(1, vm.uiState.value.claimableCount)

        vm.onEvent(CollectionRewardUiEvent.ClaimClicked("korean_dinosaurs"))

        assertEquals(
            CollectionRewardDialog.Claimed("korean_dinosaurs", Reward.Diamond(30)),
            vm.uiState.value.dialog,
        )
        assertEquals(CollectionRewardState.CLAIMED, vm.card("korean_dinosaurs").state)
        assertEquals(80L, data.walletState.value.diamond)
        assertEquals(listOf(SoundKey.REWARD_CLAIM, SoundKey.JINGLE_COLLECTION), sound.played)

        vm.onEvent(CollectionRewardUiEvent.DismissDialog)
        vm.onEvent(CollectionRewardUiEvent.ClaimClicked("korean_dinosaurs"))
        assertNull(vm.uiState.value.dialog)
        assertEquals(80L, data.walletState.value.diamond) // 다시 받을 수 없다
    }

    @Test
    fun `조건을 채우지 못한 보상을 누르면 아직이라고 알려 준다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(CollectionRewardUiEvent.ClaimClicked("legendary_collector"))

        assertEquals(CollectionRewardDialog.NotReady, vm.uiState.value.dialog)
        assertEquals(50L, data.walletState.value.diamond)
    }

    @Test
    fun `저장에 실패하면 실패 팝업이고 다시 받을 수 있다`() = runTest {
        data.own("koreanosaurus", "koreaceratops")
        data.failEarn = true
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(CollectionRewardUiEvent.ClaimClicked("korean_dinosaurs"))
        assertEquals(CollectionRewardDialog.Failed, vm.uiState.value.dialog)
        assertEquals(CollectionRewardState.CLAIMABLE, vm.card("korean_dinosaurs").state)

        data.failEarn = false
        vm.onEvent(CollectionRewardUiEvent.DismissDialog)
        vm.onEvent(CollectionRewardUiEvent.ClaimClicked("korean_dinosaurs"))
        assertTrue(vm.uiState.value.dialog is CollectionRewardDialog.Claimed)
    }
}
