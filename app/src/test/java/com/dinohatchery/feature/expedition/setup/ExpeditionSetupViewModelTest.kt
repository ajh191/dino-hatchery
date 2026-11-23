package com.dinohatchery.feature.expedition.setup

import app.cash.turbine.test
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.usecase.ShouldAskNotificationPermissionUseCase
import com.dinohatchery.domain.usecase.StartExpeditionUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeExpeditionScheduler
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakeNotificationPermissionChecker
import com.dinohatchery.testutil.FakeSettingsRepository
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.newObserveExpeditionBoard
import com.dinohatchery.testutil.newStartExpedition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 4.2.1 탐험 준비: 공룡 1~3마리(1마리는 집에) × 1/4/8시간 → 받을 선물 → 출발(처음이면 알림 권한). */
@OptIn(ExperimentalCoroutinesApi::class)
class ExpeditionSetupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser().own("eoraptor", "coelophysis", "triceratops")
    private val scheduler = FakeExpeditionScheduler()
    private val settings = FakeSettingsRepository()
    private val permission = FakeNotificationPermissionChecker()

    private fun newViewModel(destinationId: String = "volcano") = ExpeditionSetupViewModel(
        destinationId = destinationId,
        observeBoard = newObserveExpeditionBoard(data),
        startExpedition = newStartExpedition(data, scheduler),
        shouldAskNotificationPermission = ShouldAskNotificationPermissionUseCase(permission, settings),
        gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
    )

    private fun TestScope.subscribe(vm: ExpeditionSetupViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private val ExpeditionSetupViewModel.state get() = uiState.value

    @Test
    fun `보유 공룡을 도감 순으로 보여 주고 처음엔 아무도 고르지 않았다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        assertEquals(listOf("eoraptor", "coelophysis", "velociraptor", "triceratops"), vm.state.dinos.map { it.speciesId })
        assertEquals(3, vm.state.maxSelectable) // 4마리 중 1마리는 집에
        assertEquals(GameConfig.Expedition.DEFAULT_DURATION_HOURS, vm.state.durationHours)
        assertEquals(Reward.Gold(300), vm.state.preview?.gold) // 0마리면 1마리 기준
        assertFalse(vm.state.canStart)
    }

    @Test
    fun `공룡을 고르면 골드가 20퍼센트씩 늘고 다 고르면 나머지는 누를 수 없다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("eoraptor"))
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("coelophysis"))
        assertEquals(Reward.Gold(360), vm.state.preview?.gold)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("triceratops"))
        assertEquals(Reward.Gold(420), vm.state.preview?.gold)

        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("velociraptor")) // 4번째 → 무시
        assertEquals(listOf("eoraptor", "coelophysis", "triceratops"), vm.state.selectedIds)
        assertFalse(vm.state.dinos.single { it.speciesId == "velociraptor" }.canSelect)

        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("coelophysis")) // 다시 누르면 빠진다
        assertEquals(listOf("eoraptor", "triceratops"), vm.state.selectedIds)
        assertTrue(vm.state.dinos.single { it.speciesId == "velociraptor" }.canSelect)
    }

    @Test
    fun `시간을 바꾸면 받을 선물이 바뀐다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("eoraptor"))

        vm.onEvent(ExpeditionSetupUiEvent.DurationSelected(8))
        val preview = vm.state.preview!!
        assertEquals(Reward.Gold(2_000), preview.gold)
        assertEquals(1, preview.guaranteed.size)
        assertEquals(listOf(10, 1), preview.chances.map { it.chancePercent })

        vm.onEvent(ExpeditionSetupUiEvent.DurationSelected(5)) // 없는 시간은 무시
        assertEquals(8, vm.state.durationHours)
    }

    @Test
    fun `탐험 중인 공룡은 고를 수 없다`() = runTest {
        newStartExpedition(data, scheduler)("ancient_forest", listOf("triceratops"), 1)
        val vm = newViewModel()
        subscribe(vm)

        val trike = vm.state.dinos.single { it.speciesId == "triceratops" }
        assertTrue(trike.isAway)
        assertFalse(trike.canSelect)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("triceratops"))
        assertTrue(vm.state.selectedIds.isEmpty())
        assertEquals(2, vm.state.maxSelectable) // 남은 3마리 중 1마리는 집에
    }

    @Test
    fun `공룡이 한 마리뿐이면 보낼 수 없다고 안내한다`() = runTest {
        val solo = FakeGameData().seedNewUser()
        val vm = ExpeditionSetupViewModel(
            destinationId = "volcano",
            observeBoard = newObserveExpeditionBoard(solo),
            startExpedition = newStartExpedition(solo, scheduler),
            shouldAskNotificationPermission = ShouldAskNotificationPermissionUseCase(permission, settings),
            gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
        )
        subscribe(vm)

        assertTrue(vm.state.hasNoDinoToSend)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("velociraptor"))
        assertFalse(vm.state.canStart)
    }

    @Test
    fun `출발하면 저장하고 처음 한 번만 알림 권한을 묻는다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("eoraptor"))
        vm.onEvent(ExpeditionSetupUiEvent.DurationSelected(4))

        vm.effects.test {
            vm.onEvent(ExpeditionSetupUiEvent.StartClicked)
            assertEquals(ExpeditionSetupEffect.Started(askNotificationPermission = true), awaitItem())
        }
        val saved = data.expeditionsState.value.single()
        assertEquals("volcano", saved.destinationId)
        assertEquals(listOf("eoraptor"), saved.dinoIds)
        assertEquals(4, saved.durationHours)
        assertTrue(settings.permissionAskedState.value)
        // 돌아가기 전까지 출발 직전 화면 그대로다("탐험 중"·"이미 가 있어요" 가 깜빡이지 않는다), 다시 누를 수 없다.
        assertEquals(listOf("eoraptor"), vm.state.selectedIds)
        assertFalse(vm.state.dinos.single { it.speciesId == "eoraptor" }.isAway)
        assertFalse(vm.state.isDestinationBusy)
        assertTrue(vm.state.isStarting)
        assertFalse(vm.state.canStart)

        val next = newViewModel("coastal_cliff")
        subscribe(next)
        next.onEvent(ExpeditionSetupUiEvent.DinoClicked("coelophysis"))
        next.effects.test {
            next.onEvent(ExpeditionSetupUiEvent.StartClicked)
            assertEquals(ExpeditionSetupEffect.Started(askNotificationPermission = false), awaitItem())
        }
    }

    @Test
    fun `이미 탐험대가 가 있는 탐험지면 출발할 수 없다`() = runTest {
        newStartExpedition(data, scheduler)("volcano", listOf("triceratops"), 1)
        val vm = newViewModel("volcano")
        subscribe(vm)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("eoraptor"))

        assertTrue(vm.state.isDestinationBusy)
        assertFalse(vm.state.canStart)
    }

    @Test
    fun `저장에 실패하면 실패 팝업을 보여 주고 고른 친구는 그대로다`() = runTest {
        val brokenDb = object : TransactionRunner {
            override suspend fun <R> invoke(block: suspend () -> R): R = error("저장 실패(테스트)")
        }
        val vm = ExpeditionSetupViewModel(
            destinationId = "volcano",
            observeBoard = newObserveExpeditionBoard(data),
            startExpedition = StartExpeditionUseCase(
                transactionRunner = brokenDb,
                catalogRepository = FakeCatalogRepository(),
                ownedDinosaurRepository = data.ownedDinosaurRepository,
                expeditionRepository = data.expeditionRepository,
                scheduler = scheduler,
                clock = data.clock,
                gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
            ),
            shouldAskNotificationPermission = ShouldAskNotificationPermissionUseCase(permission, settings),
            gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
        )
        subscribe(vm)
        vm.onEvent(ExpeditionSetupUiEvent.DinoClicked("eoraptor"))

        vm.onEvent(ExpeditionSetupUiEvent.StartClicked)

        assertEquals(ExpeditionSetupDialog.StartFailed(error = null), vm.state.dialog)
        assertEquals(listOf("eoraptor"), vm.state.selectedIds)
        assertFalse(vm.state.isStarting)
        assertTrue(data.expeditionsState.value.isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())
    }
}
