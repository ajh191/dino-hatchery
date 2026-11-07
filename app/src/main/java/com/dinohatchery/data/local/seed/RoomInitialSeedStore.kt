package com.dinohatchery.data.local.seed

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.local.db.dao.EggDao
import com.dinohatchery.data.local.db.dao.IncubatorDao
import com.dinohatchery.data.local.db.dao.ItemInventoryDao
import com.dinohatchery.data.local.db.dao.OwnedDinosaurDao
import com.dinohatchery.data.local.db.dao.WalletDao
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.toEntity
import com.dinohatchery.domain.model.EggSource
import javax.inject.Inject

/**
 * Room 에 초기 데이터를 쓴다. 반드시 InitialDataSeeder 의 트랜잭션 안에서 불려야 한다.
 * 결정: 지갑(wallet) 행이 있으면 시드 완료로 본다. 지갑은 시드에서만 만들고 지우지 않는다.
 * 안전망: 지갑·보유 공룡·아이템은 일반 @Insert(충돌 시 ABORT)라 혹시 두 번 써지면 예외 → 롤백된다.
 */
class RoomInitialSeedStore @Inject constructor(
    private val walletDao: WalletDao,
    private val ownedDinosaurDao: OwnedDinosaurDao,
    private val itemInventoryDao: ItemInventoryDao,
    private val eggDao: EggDao,
    private val incubatorDao: IncubatorDao,
) : InitialSeedStore {

    override suspend fun isSeeded(): Boolean = walletDao.count() > 0

    override suspend fun write(seed: NewUserSeed) {
        walletDao.insert(seed.wallet.toEntity())

        seed.starterSpeciesIds.forEach { speciesId ->
            ownedDinosaurDao.insert(
                OwnedDinosaurEntity(speciesId = speciesId, count = 1, firstObtainedAt = seed.createdAt),
            )
        }

        itemInventoryDao.insertAll(seed.items.map { (type, count) -> ItemInventoryEntity(type, count) })

        seed.inventoryEggs.forEach { insertEgg(it, seed.createdAt) }

        val incubator = seed.incubatorEgg?.let { egg ->
            val taps = GameConfig.Egg.requiredTaps(egg.grade)
            IncubatorEntity(
                eggId = insertEgg(egg, seed.createdAt),
                grade = egg.grade,
                totalTaps = taps,
                remainingTaps = taps,
                autoHammerStartAt = null,
                autoHammerEndAt = null,
                lastSettledAt = seed.createdAt,
            )
        } ?: IncubatorEntity(
            eggId = null,
            grade = null,
            totalTaps = 0,
            remainingTaps = 0,
            autoHammerStartAt = null,
            autoHammerEndAt = null,
            lastSettledAt = seed.createdAt,
        )
        incubatorDao.upsert(incubator)
    }

    private suspend fun insertEgg(egg: SeedEgg, now: Long): Long = eggDao.insert(
        EggEntity(grade = egg.grade, colorVariant = egg.colorVariant, source = EggSource.START, acquiredAt = now),
    )
}
