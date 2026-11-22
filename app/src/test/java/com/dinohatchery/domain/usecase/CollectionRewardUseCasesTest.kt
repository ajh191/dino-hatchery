package com.dinohatchery.domain.usecase

import app.cash.turbine.test
import com.dinohatchery.domain.model.ClaimCollectionResult
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newClaimCollectionReward
import com.dinohatchery.testutil.newObserveCollectionRewards
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-DOCK-004: 조건 달성 시에만 받을 수 있고, 한 번만 받으며, 지급과 수령 표시는 함께 저장된다. */
class CollectionRewardUseCasesTest {

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르, 골드 1,000 / 다이아 50
    private val claim = newClaimCollectionReward(data)

    private val triassic = arrayOf("eoraptor", "coelophysis", "plateosaurus", "herrerasaurus")

    @Test
    fun `조건을 채우지 못했으면 받을 수 없고 아무것도 바뀌지 않는다`() = runTest {
        data.own(*triassic.take(3).toTypedArray())

        assertEquals(ClaimCollectionResult.NotReady, claim("triassic_explorer"))
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), data.walletState.value)
        assertTrue(data.collectionClaimsState.value.isEmpty())
    }

    @Test
    fun `다 모으면 다이아를 받고 수령 시각이 기록된다`() = runTest {
        data.own(*triassic)

        assertEquals(ClaimCollectionResult.Claimed(Reward.Diamond(30)), claim("triassic_explorer"))
        assertEquals(Wallet(gold = 1_000, freeDiamond = 80), data.walletState.value)
        assertEquals(mapOf("triassic_explorer" to data.clock.nowMillis()), data.collectionClaimsState.value)
    }

    @Test
    fun `두 번 눌러도 한 번만 받는다`() = runTest {
        data.own(*triassic)

        claim("triassic_explorer")
        assertEquals(ClaimCollectionResult.AlreadyClaimed, claim("triassic_explorer"))
        assertEquals(80L, data.walletState.value.diamond)
    }

    @Test
    fun `알 보상은 획득 경로 REWARD 로 내 알 목록에 들어간다`() = runTest {
        data.own("plateosaurus", "stegosaurus", "kentrosaurus", "iguanodon", "protoceratops")
        val before = data.eggsState.value.size

        assertEquals(ClaimCollectionResult.Claimed(Reward.Egg(EggGrade.RARE)), claim("herbivore_friends"))
        val added = data.eggsState.value.drop(before).single()
        assertEquals(EggGrade.RARE, added.grade)
        assertEquals(EggSource.REWARD, added.source)
    }

    @Test
    fun `지급이 실패하면 수령 표시도 되돌린다`() = runTest {
        data.own("koreanosaurus", "koreaceratops")
        data.failEarn = true

        val result = runCatching { claim("korean_dinosaurs") }

        assertTrue(result.isFailure)
        assertTrue(data.collectionClaimsState.value.isEmpty())
        data.failEarn = false
        assertEquals(ClaimCollectionResult.Claimed(Reward.Diamond(30)), claim("korean_dinosaurs"))
    }

    @Test
    fun `모르는 보상 id 는 NotFound`() = runTest {
        assertEquals(ClaimCollectionResult.NotFound, claim("no_such_reward"))
    }

    @Test
    fun `목록은 부화로 진행도가 오르고 받으면 받은 상태로 바뀐다`() = runTest {
        newObserveCollectionRewards(data)().test {
            val first = awaitItem()
            assertEquals(7, first.size)
            assertEquals(0 to 2, first.single { it.def.id == "korean_dinosaurs" }.let { it.current to it.target })

            data.ownedDinosaurRepository.addOne("koreanosaurus", now = 0)
            assertEquals(1, awaitItem().single { it.def.id == "korean_dinosaurs" }.current)

            data.ownedDinosaurRepository.addOne("koreaceratops", now = 0)
            val ready = awaitItem().single { it.def.id == "korean_dinosaurs" }
            assertTrue(ready.canClaim)

            claim("korean_dinosaurs")
            val claimed = awaitItem().single { it.def.id == "korean_dinosaurs" }
            assertTrue(claimed.claimed)
            assertFalse(claimed.canClaim)
        }
    }
}
