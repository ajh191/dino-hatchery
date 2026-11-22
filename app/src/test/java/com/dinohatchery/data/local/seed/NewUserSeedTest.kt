package com.dinohatchery.data.local.seed

import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import org.junit.Assert.assertEquals
import org.junit.Test

class NewUserSeedTest {

    @Test
    fun `GameConfig 에서 명세 6절 신규 유저 초기 상태를 만든다`() {
        val seed = NewUserSeed.fromConfig(now = 42L)

        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), seed.wallet)
        assertEquals(listOf("velociraptor"), seed.starterSpeciesIds)
        assertEquals(SeedEgg(EggGrade.COMMON, colorVariant = 0), seed.incubatorEgg)
        assertEquals(listOf(SeedEgg(EggGrade.COMMON, colorVariant = 0)), seed.inventoryEggs)
        assertEquals(42L, seed.createdAt)
    }

    @Test
    fun `아이템은 모든 종류를 키로 가지고 부화 물약만 1개다`() {
        val seed = NewUserSeed.fromConfig(now = 0L)

        assertEquals(ItemType.entries.toSet(), seed.items.keys)
        assertEquals(1, seed.items[ItemType.POTION])
        assertEquals(0, seed.items[ItemType.AUTO_HAMMER])
        assertEquals(0, seed.items[ItemType.HATCH_HAMMER])
    }
}
