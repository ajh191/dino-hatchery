package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.PlaceEggResult
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FixedRandom
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 부화대 알 올리기(1.2.1), 탭 진행 저장(FN-SYS-001), 보상 지급. */
class IncubatorUseCasesTest {

    private val data = FakeGameData().seedNewUser()
    private val placeEgg = PlaceEggUseCase(data.transactionRunner, data.incubatorRepository, data.eggRepository, data.clock)
    private val saveProgress = SaveHatchProgressUseCase(data.transactionRunner, data.incubatorRepository)
    private val grantReward = GrantRewardUseCase(
        data.walletRepository,
        data.eggRepository,
        data.itemRepository,
        data.clock,
        FixedRandom(1),
    )

    // ─── PlaceEggUseCase ───

    @Test
    fun `빈 부화대에 알을 올리면 등급별 필요 탭으로 시작한다`() = runTest {
        data.incubatorState.value = Incubator.empty(0)
        val rare = data.addEggNow(EggGrade.RARE)

        assertEquals(PlaceEggResult.PLACED, placeEgg(rare.eggId))

        val incubator = data.incubatorState.value!!
        assertEquals(rare.eggId, incubator.eggId)
        assertEquals(EggGrade.RARE, incubator.grade)
        assertEquals(500, incubator.totalTaps)
        assertEquals(500, incubator.remainingTaps)
    }

    @Test
    fun `부화 중인 알이 있으면 올릴 수 없고 진행 중인 알은 그대로다`() = runTest {
        val before = data.incubatorState.value

        assertEquals(PlaceEggResult.INCUBATOR_BUSY, placeEgg(eggId = 2L))
        assertEquals(before, data.incubatorState.value)
    }

    @Test
    fun `없는 알은 올릴 수 없다`() = runTest {
        data.incubatorState.value = Incubator.empty(0)
        assertEquals(PlaceEggResult.EGG_NOT_FOUND, placeEgg(eggId = 999L))
    }

    // ─── SaveHatchProgressUseCase ───

    @Test
    fun `남은 탭이 줄었으면 저장한다`() = runTest {
        assertTrue(saveProgress(eggId = 1L, remainingTaps = 60))
        assertEquals(60, data.incubatorState.value!!.remainingTaps)
    }

    @Test
    fun `남은 탭은 늘어나지 않는다 - 늦게 도착한 오래된 저장은 무시`() = runTest {
        saveProgress(eggId = 1L, remainingTaps = 60)

        assertFalse(saveProgress(eggId = 1L, remainingTaps = 70))
        assertFalse(saveProgress(eggId = 1L, remainingTaps = 60))
        assertEquals(60, data.incubatorState.value!!.remainingTaps)
    }

    @Test
    fun `부화대 알이 바뀌었으면 저장하지 않는다`() = runTest {
        assertFalse(saveProgress(eggId = 2L, remainingTaps = 10))
        assertEquals(100, data.incubatorState.value!!.remainingTaps)
    }

    @Test
    fun `음수는 0으로 저장한다`() = runTest {
        saveProgress(eggId = 1L, remainingTaps = -5)
        assertEquals(0, data.incubatorState.value!!.remainingTaps)
    }

    // ─── GrantRewardUseCase ───

    @Test
    fun `골드 다이아 아이템 알 보상을 각각 지급한다`() = runTest {
        grantReward(Reward.Gold(200), EggSource.REWARD)
        grantReward(Reward.Diamond(10), EggSource.REWARD)
        grantReward(Reward.Item(ItemType.HATCH_HAMMER, 2), EggSource.REWARD)
        grantReward(Reward.Egg(EggGrade.RARE, count = 2), EggSource.AD)

        assertEquals(1_200L, data.walletState.value.gold)
        assertEquals(60L, data.walletState.value.diamond)
        assertEquals(2, data.itemsState.value[ItemType.HATCH_HAMMER])
        val newEggs = data.eggsState.value.filter { it.source == EggSource.AD }
        assertEquals(2, newEggs.size)
        assertTrue(newEggs.all { it.grade == EggGrade.RARE && it.colorVariant == 1 })
    }
}
