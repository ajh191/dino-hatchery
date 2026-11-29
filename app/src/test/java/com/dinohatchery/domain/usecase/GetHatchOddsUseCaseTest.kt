package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.TestCatalog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** 명세 9절 확률 공개: 상점에 보여 주는 목록·확률이 실제 부화와 같아야 한다. */
class GetHatchOddsUseCaseTest {

    private val getHatchOdds = GetHatchOddsUseCase(FakeCatalogRepository())

    @Test
    fun `등급 순서대로 명세 7절 분포(일반 14 희귀 11 전설 5)를 돌려준다`() = runTest {
        val odds = getHatchOdds()

        assertEquals(EggGrade.entries, odds.map { it.grade })
        assertEquals(listOf(14, 11, 5), odds.map { it.speciesCount })
        assertEquals(TestCatalog.all.size, odds.sumOf { it.speciesCount })
        odds.forEach { o -> o.species.forEach { assertEquals(o.grade, it.grade) } }
    }

    @Test
    fun `한 등급 안에서는 모두 같은 확률이고 합치면 100퍼센트다`() = runTest {
        val odds = getHatchOdds().associateBy { it.grade }

        assertEquals(100.0 / 14, odds.getValue(EggGrade.COMMON).chancePercentEach, 1e-9)
        assertEquals(100.0 / 11, odds.getValue(EggGrade.RARE).chancePercentEach, 1e-9)
        assertEquals(20.0, odds.getValue(EggGrade.LEGENDARY).chancePercentEach, 1e-9)
        odds.values.forEach { assertEquals(100.0, it.chancePercentEach * it.speciesCount, 1e-9) }
    }

    @Test
    fun `공개한 목록의 i번째 공룡이 실제로 i번째 결과로 부화한다(목록 = 부화 풀)`() = runTest {
        for (o in getHatchOdds()) {
            val hatched = o.species.indices.map { index -> hatchOne(o.grade, index) }
            assertEquals(o.species.map { it.id }, hatched)
        }
    }

    /** [grade] 알 하나를 랜덤 결과 [index] 로 부화시키고 나온 공룡 id. */
    private suspend fun hatchOne(grade: EggGrade, index: Int): String {
        val data = FakeGameData()
        val egg = data.addEggNow(grade)
        data.putOnIncubator(egg, remainingTaps = 0)
        val random = FixedRandom(index)
        val hatch = HatchEggUseCase(
            transactionRunner = data.transactionRunner,
            incubatorRepository = data.incubatorRepository,
            eggRepository = data.eggRepository,
            ownedDinosaurRepository = data.ownedDinosaurRepository,
            affectionRepository = data.affectionRepository,
            catalogRepository = FakeCatalogRepository(),
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, random),
            clock = data.clock,
            random = random,
            gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
        )
        return (hatch(egg.eggId) as HatchResult.Hatched).species.id
    }
}
