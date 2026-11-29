package com.dinohatchery.feature.dex

import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.DexFilter
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.HatchEggUseCase
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.TestCatalog
import com.dinohatchery.testutil.newClaimCollectionReward
import com.dinohatchery.testutil.newObserveCollectionRewards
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

/**
 * 4단계 완료 기준: 부화한 공룡만 컬러(Discovered)로 보이고, 수집률이 실시간으로 갱신된다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DexViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르 1마리, 부화대 = 일반 알(eggId 1)
    private val catalog = FakeCatalogRepository()

    private fun newViewModel() = DexViewModel(
        ObserveDexUseCase(catalog, data.ownedDinosaurRepository),
        newObserveCollectionRewards(data, catalog),
        com.dinohatchery.testutil.newObserveTodayQuiz(data, catalog),
        data.affectionRepository,
    )

    /** uiState 는 구독자가 있어야 흐른다. */
    private fun TestScope.subscribe(vm: DexViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private val DexViewModel.cards get() = uiState.value.cards
    private val DexViewModel.discoveredIds get() = cards.filterIsInstance<DexCardUi.Discovered>().map { it.speciesId }

    @Test
    fun `도감 카드는 호감도 하트 단계를 보여 준다 - 기록이 없으면 하트 1`() = runTest {
        data.own("triceratops")
        data.affectionsState.value = mapOf(
            "triceratops" to com.dinohatchery.domain.model.Affection("triceratops", points = 70, level = 5, rewardedLevel = 5),
        )
        val vm = newViewModel()
        subscribe(vm)

        val hearts = vm.cards.filterIsInstance<DexCardUi.Discovered>().associate { it.speciesId to it.affectionLevel }
        assertEquals(mapOf("velociraptor" to 1, "triceratops" to 5), hearts)
    }

    @Test
    fun `불러오기 전에는 로딩 상태다`() {
        val vm = newViewModel()

        assertTrue(vm.uiState.value.isLoading)
        assertTrue(vm.cards.isEmpty())
    }

    @Test
    fun `도감은 30종을 번호 순으로 보여 주고 수집 현황을 함께 준다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val state = vm.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(CollectionProgress(discovered = 1, total = 30), state.progress)
        assertEquals(TestCatalog.all.map { it.id }, state.cards.map { it.speciesId })
        assertEquals((1..30).toList(), state.cards.map { it.number })
    }

    @Test
    fun `보유한 공룡만 이름과 등급이 보이고 나머지는 실루엣 카드다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        val raptor = vm.cards.single { it.speciesId == "velociraptor" }
        assertEquals(
            DexCardUi.Discovered(
                speciesId = "velociraptor",
                number = 14,
                name = "벨로키랍토르",
                grade = EggGrade.COMMON,
            ),
            raptor,
        )
        val locked = vm.cards.filterIsInstance<DexCardUi.Locked>()
        assertEquals(29, locked.size)
        // 실루엣도 같은 도트 그림(speciesId)을 쓴다(실루엣 색은 화면이 칠한다).
        assertEquals(DexCardUi.Locked("tyrannosaurus", 27), locked.single { it.number == 27 })
    }

    @Test
    fun `부화하면 그 공룡만 컬러로 바뀌고 수집률이 바로 늘어난다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        assertEquals(listOf("velociraptor"), vm.discoveredIds)

        // 부화대 알을 다 깬 상태로 만들고 실제 부화 UseCase 로 부화시킨다. 일반 풀 0번 = 에오랍토르.
        val random = FixedRandom(0)
        val hatchEgg = HatchEggUseCase(
            transactionRunner = data.transactionRunner,
            incubatorRepository = data.incubatorRepository,
            eggRepository = data.eggRepository,
            ownedDinosaurRepository = data.ownedDinosaurRepository,
            affectionRepository = data.affectionRepository,
            catalogRepository = catalog,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, random),
            clock = data.clock,
            random = random,
            gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
        )
        data.putOnIncubator(data.eggsState.value.first { it.eggId == 1L }, remainingTaps = 0)
        val result = hatchEgg(eggId = 1L) as HatchResult.Hatched
        assertEquals("eoraptor", result.species.id)

        // 화면을 다시 열지 않아도 바로 반영된다.
        assertEquals(listOf("eoraptor", "velociraptor"), vm.discoveredIds)
        assertEquals(CollectionProgress(discovered = 2, total = 30), vm.uiState.value.progress)
        assertEquals(6, vm.uiState.value.progress.percent)
    }

    @Test
    fun `같은 공룡이 또 태어나도 카드와 수집률은 그대로다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        data.ownedDinosaurRepository.addOne("velociraptor", now = 0L)

        assertEquals(listOf("velociraptor"), vm.discoveredIds)
        assertEquals(1, vm.uiState.value.progress.discovered)
    }

    // ─── FN-DOCK-003 칩 필터 ───

    private val DexViewModel.cardIds get() = cards.map { it.speciesId }

    @Test
    fun `필터 기본값은 전체다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        assertEquals(DexFilter(), vm.uiState.value.filter)
        assertEquals(30, vm.cards.size)
        assertFalse(vm.uiState.value.isFilterResultEmpty)
    }

    @Test
    fun `칩을 고를 때마다 조건이 AND 로 더해진다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.CRETACEOUS))
        assertEquals(17, vm.cards.size)

        vm.onEvent(DexUiEvent.DietChipClicked(Diet.CARNIVORE))
        assertEquals(listOf("velociraptor", "deinonychus", "tyrannosaurus", "spinosaurus", "giganotosaurus"), vm.cardIds)

        vm.onEvent(DexUiEvent.GradeChipClicked(EggGrade.LEGENDARY))
        assertEquals(listOf("tyrannosaurus", "spinosaurus", "giganotosaurus"), vm.cardIds)
        assertEquals(DexFilter(Period.CRETACEOUS, Diet.CARNIVORE, EggGrade.LEGENDARY), vm.uiState.value.filter)
        // 못 만난 공룡은 실루엣 카드 그대로(이름·등급을 들고 있지 않다).
        assertTrue(vm.cards.all { it is DexCardUi.Locked })
    }

    @Test
    fun `같은 칸의 다른 칩을 누르면 바뀌고 같은 칩이나 전체를 누르면 그 칸만 전체가 된다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.TRIASSIC))
        vm.onEvent(DexUiEvent.GradeChipClicked(EggGrade.COMMON))
        assertEquals(listOf("eoraptor", "coelophysis", "plateosaurus"), vm.cardIds)

        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.JURASSIC)) // 시대만 바뀐다
        assertEquals(listOf("stegosaurus", "archaeopteryx", "compsognathus", "kentrosaurus"), vm.cardIds)

        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.JURASSIC)) // 다시 누름 → 시대 전체
        assertEquals(14, vm.cards.size)
        assertEquals(DexFilter(grade = EggGrade.COMMON), vm.uiState.value.filter)

        vm.onEvent(DexUiEvent.GradeChipClicked(null)) // [전체] 칩
        assertEquals(30, vm.cards.size)
    }

    @Test
    fun `결과가 0건이면 빈 결과 안내를 하고 모두 보기로 전체로 돌아간다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.TRIASSIC))
        vm.onEvent(DexUiEvent.GradeChipClicked(EggGrade.LEGENDARY))

        assertTrue(vm.cards.isEmpty())
        assertTrue(vm.uiState.value.isFilterResultEmpty)

        vm.onEvent(DexUiEvent.ClearFilters)

        assertEquals(DexFilter(), vm.uiState.value.filter)
        assertEquals(30, vm.cards.size)
        assertFalse(vm.uiState.value.isFilterResultEmpty)
    }

    @Test
    fun `상단 수집 현황은 필터와 상관없이 전체이고 결과 요약은 결과 기준이다`() = runTest {
        data.ownedDinosaurRepository.addOne("stegosaurus", now = 0L)
        val vm = newViewModel()
        subscribe(vm)

        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.JURASSIC))

        assertEquals(CollectionProgress(discovered = 2, total = 30), vm.uiState.value.progress)
        assertEquals(CollectionProgress(discovered = 1, total = 9), vm.uiState.value.filteredProgress)
    }

    @Test
    fun `필터를 고른 채로 부화하면 결과 카드도 바로 컬러로 바뀐다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        vm.onEvent(DexUiEvent.PeriodChipClicked(Period.TRIASSIC))
        assertTrue(vm.cards.none { it is DexCardUi.Discovered })

        data.ownedDinosaurRepository.addOne("coelophysis", now = 0L)

        assertEquals(listOf("coelophysis"), vm.discoveredIds)
        assertEquals(CollectionProgress(discovered = 1, total = 4), vm.uiState.value.filteredProgress)
        assertEquals(Period.TRIASSIC, vm.uiState.value.filter.period) // 고른 칩은 그대로
    }

    @Test
    fun `도감 보상은 받을 수 있는 수만큼 뱃지로 세고 받으면 줄어든다`() = runTest {
        val vm = newViewModel()
        subscribe(vm)
        assertEquals(0, vm.uiState.value.claimableRewardCount)

        // 트라이아스기 4종 + 한국 공룡 2종을 모은다 → 보상 2개를 받을 수 있다.
        data.own("eoraptor", "coelophysis", "plateosaurus", "herrerasaurus", "koreanosaurus", "koreaceratops")
        assertEquals(2, vm.uiState.value.claimableRewardCount)

        newClaimCollectionReward(data, catalog)("korean_dinosaurs")
        assertEquals(1, vm.uiState.value.claimableRewardCount)
    }
}
