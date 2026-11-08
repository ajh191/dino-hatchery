package com.dinohatchery.feature.dex

import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.HatchEggUseCase
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.MainDispatcherRule
import com.dinohatchery.testutil.TestCatalog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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

    private fun newViewModel() = DexViewModel(ObserveDexUseCase(catalog, data.ownedDinosaurRepository))

    /** uiState 는 구독자가 있어야 흐른다. */
    private fun TestScope.subscribe(vm: DexViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    private val DexViewModel.cards get() = uiState.value.cards
    private val DexViewModel.discoveredIds get() = cards.filterIsInstance<DexCardUi.Discovered>().map { it.speciesId }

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
                imageRes = "dino_velociraptor",
                name = "벨로키랍토르",
                grade = EggGrade.COMMON,
            ),
            raptor,
        )
        val locked = vm.cards.filterIsInstance<DexCardUi.Locked>()
        assertEquals(29, locked.size)
        // 실루엣도 같은 그림을 쓴다(검은 ColorFilter 는 화면이 씌운다).
        assertEquals(DexCardUi.Locked("tyrannosaurus", 27, "dino_tyrannosaurus"), locked.single { it.number == 27 })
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
            catalogRepository = catalog,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, random),
            clock = data.clock,
            random = random,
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
}
