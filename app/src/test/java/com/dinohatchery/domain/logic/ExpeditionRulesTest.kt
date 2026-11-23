package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.ChanceReward
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.ExpeditionStartError
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.FixedRandom
import com.dinohatchery.testutil.TestCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SHOP-003: 탐험 시간(기기 시간)·보상(시간 비례, 공룡 수 보너스)·출발 조건. */
class ExpeditionRulesTest {

    private val hour = GameConfig.Expedition.HOUR_MILLIS
    private val start = 1_700_000_000_000L
    private val catalog = TestCatalog.all

    private fun expedition(
        hours: Int = 4,
        dinoIds: List<String> = listOf("velociraptor"),
        destinationId: String = "volcano",
        claimed: Boolean = false,
        id: Long = 1,
    ) = Expedition(id, destinationId, dinoIds, startAt = start, durationHours = hours, claimed = claimed)

    private fun owned(vararg ids: String) = ids.map { OwnedDinosaur(it, count = 1, firstObtainedAt = 0) }

    @Test
    fun `끝나는 시각은 시작 시각 더하기 시간이고 그 순간부터 끝난 것이다`() {
        val e = expedition(hours = 4)
        assertEquals(start + 4 * hour, ExpeditionRules.endAt(e))
        assertFalse(ExpeditionRules.isFinished(e, start + 4 * hour - 1))
        assertTrue(ExpeditionRules.isFinished(e, start + 4 * hour))
    }

    @Test
    fun `남은 시간은 0 과 전체 시간 사이로 자른다`() {
        val e = expedition(hours = 1)
        assertEquals(hour, ExpeditionRules.remainingMillis(e, start))
        assertEquals(hour / 2, ExpeditionRules.remainingMillis(e, start + hour / 2))
        assertEquals(0L, ExpeditionRules.remainingMillis(e, start + 5 * hour)) // 기기 시간을 앞으로 돌림
        assertEquals(hour, ExpeditionRules.remainingMillis(e, start - 10 * hour)) // 기기 시간을 뒤로 돌림
        assertEquals(0.5f, ExpeditionRules.progressFraction(e, start + hour / 2), 0.0001f)
    }

    @Test
    fun `골드는 시간표대로이고 공룡 1마리 추가마다 20퍼센트 늘어난다`() {
        val gold = { hours: Int, dinos: Int -> ExpeditionRules.preview(hours, dinos)!!.gold.amount }
        assertEquals(listOf(300L, 360L, 420L), (1..3).map { gold(1, it) })
        assertEquals(listOf(1_000L, 1_200L, 1_400L), (1..3).map { gold(4, it) })
        assertEquals(listOf(2_000L, 2_400L, 2_800L), (1..3).map { gold(8, it) })
    }

    @Test
    fun `알 확률과 개수는 공룡 수와 상관없다`() {
        val four = ExpeditionRules.preview(4, 3)!!
        assertEquals(emptyList<Reward>(), four.guaranteed)
        assertEquals(listOf(ChanceReward(30, Reward.Egg(EggGrade.COMMON))), four.chances)
        val eight = ExpeditionRules.preview(8, 3)!!
        assertEquals(listOf<Reward>(Reward.Egg(EggGrade.COMMON)), eight.guaranteed)
        assertEquals(
            listOf(ChanceReward(10, Reward.Egg(EggGrade.RARE)), ChanceReward(1, Reward.Egg(EggGrade.LEGENDARY))),
            eight.chances,
        )
        assertNull(ExpeditionRules.preview(2, 1))
    }

    @Test
    fun `확률 보상은 0~99 중 확률보다 작게 뽑히면 받는다`() {
        assertEquals(listOf<Reward>(Reward.Gold(300)), ExpeditionRules.roll(1, 1, FixedRandom(0)))
        assertEquals(
            listOf(Reward.Gold(1_000), Reward.Egg(EggGrade.COMMON)),
            ExpeditionRules.roll(4, 1, FixedRandom(29)),
        )
        assertEquals(listOf<Reward>(Reward.Gold(1_000)), ExpeditionRules.roll(4, 1, FixedRandom(30)))
        assertEquals(
            listOf(Reward.Gold(2_800), Reward.Egg(EggGrade.COMMON), Reward.Egg(EggGrade.RARE)),
            ExpeditionRules.roll(8, 3, FixedRandom(9)),
        )
        assertEquals(
            listOf(Reward.Gold(2_800), Reward.Egg(EggGrade.COMMON)),
            ExpeditionRules.roll(8, 3, FixedRandom(10)),
        )
    }

    @Test
    fun `8시간 탐험은 1% 확률로 전설 알을 하나 더 받는다`() {
        // 0 → 희귀 10%·전설 1% 둘 다 당첨(따로 뽑는다).
        assertEquals(
            listOf(Reward.Gold(2_000), Reward.Egg(EggGrade.COMMON), Reward.Egg(EggGrade.RARE), Reward.Egg(EggGrade.LEGENDARY)),
            ExpeditionRules.roll(8, 1, FixedRandom(0)),
        )
        // 1~4시간에는 전설 알이 없다.
        listOf(1, 4).forEach { hours ->
            val preview = ExpeditionRules.preview(hours, 1)!!
            assertTrue(Reward.Egg(EggGrade.LEGENDARY) !in preview.guaranteed + preview.chances.map { it.reward })
        }
    }

    @Test
    fun `한 번에 최대 3마리이고 1마리는 집에 남긴다`() {
        assertEquals(0, ExpeditionRules.maxSelectable(0))
        assertEquals(0, ExpeditionRules.maxSelectable(1))
        assertEquals(1, ExpeditionRules.maxSelectable(2))
        assertEquals(3, ExpeditionRules.maxSelectable(4))
        assertEquals(3, ExpeditionRules.maxSelectable(30))
    }

    @Test
    fun `판은 탐험지 순서대로 진행 중인 탐험을 붙이고 받은 탐험은 뺀다`() {
        val active = expedition(destinationId = "ancient_forest", dinoIds = listOf("eoraptor"))
        val done = expedition(destinationId = "volcano", dinoIds = listOf("coelophysis"), claimed = true, id = 2)
        val board = ExpeditionRules.board(catalog, owned("velociraptor", "eoraptor", "coelophysis"), listOf(active, done))

        assertEquals(GameConfig.Expedition.DESTINATION_IDS, board.parties.map { it.first })
        assertEquals(listOf(null, active, null), board.parties.map { it.second })
        // 보유 공룡(도감 순) + 탐험 중 여부. 받은 탐험의 공룡은 돌아와 있다.
        assertEquals(listOf("eoraptor", "coelophysis", "velociraptor"), board.dinos.map { it.species.id })
        assertEquals(listOf(true, false, false), board.dinos.map { it.isAway })
    }

    @Test
    fun `출발 조건을 모두 확인한다`() {
        val owned = owned("velociraptor", "eoraptor", "coelophysis", "plateosaurus")
        val away = expedition(destinationId = "ancient_forest", dinoIds = listOf("plateosaurus"))
        fun check(destination: String = "volcano", ids: List<String> = listOf("eoraptor"), hours: Int = 1) =
            ExpeditionRules.validate(destination, ids, hours, catalog, owned, listOf(away))

        assertNull(check())
        assertNull(check(ids = listOf("eoraptor", "coelophysis"))) // 4마리 중 1마리 탐험 중 → 2마리까지(1마리는 집에)
        assertEquals(ExpeditionStartError.UNKNOWN_DESTINATION, check(destination = "moon"))
        assertEquals(ExpeditionStartError.INVALID_DURATION, check(hours = 2))
        assertEquals(ExpeditionStartError.INVALID_DINO_COUNT, check(ids = emptyList()))
        assertEquals(ExpeditionStartError.INVALID_DINO_COUNT, check(ids = listOf("eoraptor", "eoraptor")))
        assertEquals(
            ExpeditionStartError.INVALID_DINO_COUNT,
            check(ids = listOf("eoraptor", "coelophysis", "velociraptor", "plateosaurus")),
        )
        assertEquals(ExpeditionStartError.DESTINATION_BUSY, check(destination = "ancient_forest"))
        assertEquals(ExpeditionStartError.DINO_UNAVAILABLE, check(ids = listOf("plateosaurus"))) // 탐험 중
        assertEquals(ExpeditionStartError.DINO_UNAVAILABLE, check(ids = listOf("tyrannosaurus"))) // 보유 안 함
        assertEquals(
            ExpeditionStartError.NO_DINO_LEFT_HOME,
            check(ids = listOf("eoraptor", "coelophysis", "velociraptor")),
        )
    }

    @Test
    fun `공룡이 한 마리뿐이면 보낼 수 없다`() {
        assertEquals(
            ExpeditionStartError.NO_DINO_LEFT_HOME,
            ExpeditionRules.validate("volcano", listOf("velociraptor"), 1, catalog, owned("velociraptor"), emptyList()),
        )
    }
}
