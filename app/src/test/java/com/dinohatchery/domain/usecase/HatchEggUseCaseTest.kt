package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.TestCatalog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** FN-MAIN-003: 같은 등급 풀에서 균등 랜덤, 신규 → 도감 등록, 중복 → 보유 수 +1 + 환급. */
class HatchEggUseCaseTest {

    private val data = FakeGameData().seedNewUser() // 부화대 = 일반 알(eggId 1), 인벤토리 = 일반 알(eggId 2)

    private fun hatchEgg(random: Random, catalog: FakeCatalogRepository = FakeCatalogRepository()) = HatchEggUseCase(
        transactionRunner = data.transactionRunner,
        incubatorRepository = data.incubatorRepository,
        eggRepository = data.eggRepository,
        ownedDinosaurRepository = data.ownedDinosaurRepository,
        affectionRepository = data.affectionRepository,
        catalogRepository = catalog,
        grantReward = GrantRewardUseCase(
            data.walletRepository,
            data.eggRepository,
            data.itemRepository,
            data.clock,
            random,
        ),
        clock = data.clock,
        random = random,
        gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
    )

    /** [grade] 알을 새로 만들어 부화대에 올리고 남은 탭 0 으로 만든다. */
    private fun readyEgg(grade: EggGrade = EggGrade.COMMON): Long {
        val egg = data.addEggNow(grade)
        data.putOnIncubator(egg, remainingTaps = 0)
        return egg.eggId
    }

    private fun indexInPool(grade: EggGrade, speciesId: String) = TestCatalog.pool(grade).indexOfFirst { it.id == speciesId }

    @Test
    fun `처음 얻은 공룡이면 도감에 새로 등록되고 환급은 없다`() = runTest {
        val eggId = readyEgg()

        val result = hatchEgg(FixedRandom(indexInPool(EggGrade.COMMON, "eoraptor")))(eggId) as HatchResult.Hatched

        assertEquals("eoraptor", result.species.id)
        assertTrue(result.isNew)
        assertEquals(1, result.ownedCount)
        assertNull(result.refund)
        assertEquals(1, data.ownedCount("eoraptor"))
        assertEquals(Wallet(gold = 1_000, diamond = 50), data.walletState.value)
        // 16-1: 처음 부화했을 때 하트 1.
        assertEquals(Affection.initial("eoraptor"), data.affectionsState.value["eoraptor"])
    }

    @Test
    fun `중복 부화는 호감도에 영향이 없다`() = runTest {
        val index = indexInPool(EggGrade.COMMON, "velociraptor")
        val raised = Affection("velociraptor", points = 12, level = 2, rewardedLevel = 2)
        data.affectionsState.value = mapOf("velociraptor" to raised)

        hatchEgg(FixedRandom(index))(readyEgg())

        assertEquals(raised, data.affectionsState.value["velociraptor"])
    }

    @Test
    fun `이미 있는 공룡이면 보유 수가 늘고 일반은 골드 50을 돌려준다`() = runTest {
        val eggId = readyEgg()

        // 신규 유저는 벨로키랍토르를 이미 1마리 가지고 있다.
        val result = hatchEgg(FixedRandom(indexInPool(EggGrade.COMMON, "velociraptor")))(eggId) as HatchResult.Hatched

        assertFalse(result.isNew)
        assertEquals(2, result.ownedCount)
        assertEquals(Reward.Gold(50), result.refund)
        assertEquals(2, data.ownedCount("velociraptor"))
        assertEquals(Wallet(gold = 1_050, diamond = 50), data.walletState.value)
    }

    @Test
    fun `희귀 중복은 골드 300, 전설 중복은 다이아 20을 돌려준다`() = runTest {
        val rareRandom = FixedRandom(0)
        hatchEgg(rareRandom)(readyEgg(EggGrade.RARE))
        val rare = hatchEgg(rareRandom)(readyEgg(EggGrade.RARE)) as HatchResult.Hatched
        assertEquals(Reward.Gold(300), rare.refund)

        val legendaryRandom = FixedRandom(0)
        hatchEgg(legendaryRandom)(readyEgg(EggGrade.LEGENDARY))
        val legendary = hatchEgg(legendaryRandom)(readyEgg(EggGrade.LEGENDARY)) as HatchResult.Hatched
        assertEquals(Reward.Diamond(20), legendary.refund)

        assertEquals(Wallet(gold = 1_300, diamond = 70), data.walletState.value)
    }

    @Test
    fun `부화하면 알이 사라지고 부화대가 비며 인벤토리 알은 그대로다`() = runTest {
        // 신규 유저 상태 그대로: 부화대 = eggId 1, 인벤토리 = eggId 2
        data.putOnIncubator(data.eggsState.value.first { it.eggId == 1L }, remainingTaps = 0)

        hatchEgg(FixedRandom(0))(eggId = 1L)

        assertTrue(data.incubatorState.value!!.isEmpty)
        assertEquals(listOf(2L), data.eggsState.value.map { it.eggId })
    }

    @Test
    fun `공룡은 알과 같은 등급에서만 나오고 풀의 모든 공룡이 나올 수 있다`() = runTest {
        EggGrade.entries.forEach { grade ->
            val pool = TestCatalog.pool(grade)
            val hatched = pool.indices.map { i ->
                (hatchEgg(FixedRandom(i))(readyEgg(grade)) as HatchResult.Hatched).species
            }
            assertTrue(hatched.all { it.grade == grade })
            assertEquals(pool.map { it.id }.toSet(), hatched.map { it.id }.toSet())
        }
        assertEquals(14, TestCatalog.pool(EggGrade.COMMON).size)
    }

    @Test
    fun `실제 난수로 여러 번 부화해도 항상 같은 등급 공룡이 나온다`() = runTest {
        val random = Random(seed = 42)
        val seen = mutableSetOf<String>()
        repeat(300) {
            val species = (hatchEgg(random)(readyEgg(EggGrade.RARE)) as HatchResult.Hatched).species
            assertEquals(EggGrade.RARE, species.grade)
            seen += species.id
        }
        // 11종 균등 랜덤을 300번 뽑으면 모든 종이 나와야 정상이다.
        assertEquals(TestCatalog.pool(EggGrade.RARE).size, seen.size)
    }

    @Test
    fun `남은 탭이 있으면 부화하지 않고 아무것도 바꾸지 않는다`() = runTest {
        val egg = data.eggsState.value.first { it.eggId == 1L }
        data.putOnIncubator(egg, remainingTaps = 1)
        val before = data.ownedState.value

        assertEquals(HatchResult.NotReady, hatchEgg(FixedRandom(0))(egg.eggId))
        assertEquals(before, data.ownedState.value)
        assertEquals(2, data.eggsState.value.size)
    }

    @Test
    fun `같은 알을 두 번 부화시켜도 공룡은 한 번만 받는다`() = runTest {
        val eggId = readyEgg()
        val hatch = hatchEgg(FixedRandom(indexInPool(EggGrade.COMMON, "velociraptor")))

        assertTrue(hatch(eggId) is HatchResult.Hatched)
        assertEquals(HatchResult.NoEgg, hatch(eggId))

        assertEquals(2, data.ownedCount("velociraptor"))
        assertEquals(1_050L, data.walletState.value.gold)
    }

    @Test
    fun `부화대에 다른 알이 있으면 NoEgg`() = runTest {
        readyEgg()
        assertEquals(HatchResult.NoEgg, hatchEgg(FixedRandom(0))(eggId = 2L))
    }

    @Test
    fun `중간에 실패하면 전부 되돌린다`() = runTest {
        val eggId = readyEgg(EggGrade.LEGENDARY)
        val noLegendary = FakeCatalogRepository(TestCatalog.all.filter { it.grade != EggGrade.LEGENDARY })
        val incubatorBefore = data.incubatorState.value

        val error = runCatching { hatchEgg(FixedRandom(0), noLegendary)(eggId) }.exceptionOrNull()

        assertTrue(error is IllegalStateException)
        assertEquals(incubatorBefore, data.incubatorState.value)
        assertTrue(data.eggsState.value.any { it.eggId == eggId })
    }

    @Test
    fun `깨진 알의 색 변형을 결과에 담는다`() = runTest {
        val egg = data.addEggNow(EggGrade.COMMON, EggSource.SHOP, colorVariant = 2)
        data.putOnIncubator(egg, remainingTaps = 0)

        val result = hatchEgg(FixedRandom(0))(egg.eggId) as HatchResult.Hatched

        assertEquals(2, result.eggColorVariant)
    }
}
