package com.dinohatchery.data.local.seed

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet

/** 시드로 넣을 알 한 개. */
data class SeedEgg(
    val grade: EggGrade,
    val colorVariant: Int,
)

/**
 * 명세 6절 "신규 유저 초기 상태". 값은 전부 GameConfig.NewUser 에서 온다.
 * 골드 1,000 / 다이아 50 / 벨로키랍토르 1마리 / 부화대에 일반 알 1개 / 인벤토리 일반 알 1개 / 부화 물약 1개.
 */
data class NewUserSeed(
    val wallet: Wallet,
    val starterSpeciesIds: List<String>,
    /** 튜토리얼용으로 부화대에 올려 둘 알. null 이면 빈 부화대. */
    val incubatorEgg: SeedEgg?,
    val inventoryEggs: List<SeedEgg>,
    /** 모든 [ItemType] 을 키로 가진다(지급하지 않는 아이템은 0) → 아이템 행이 처음부터 다 있다. */
    val items: Map<ItemType, Int>,
    val createdAt: Long,
) {
    companion object {
        fun fromConfig(now: Long): NewUserSeed = with(GameConfig.NewUser) {
            NewUserSeed(
                wallet = Wallet(gold = GOLD, freeDiamond = DIAMOND),
                starterSpeciesIds = listOf(STARTER_SPECIES_ID),
                incubatorEgg = SeedEgg(INCUBATOR_EGG, EGG_COLOR_VARIANT),
                inventoryEggs = INVENTORY_EGGS.map { SeedEgg(it, EGG_COLOR_VARIANT) },
                items = ItemType.entries.associateWith { ITEMS[it] ?: 0 },
                createdAt = now,
            )
        }
    }
}
