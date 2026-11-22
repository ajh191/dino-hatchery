package com.dinohatchery.data.local.db

import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.entity.WalletEntity
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.domain.model.Wallet

/** Room Entity ↔ 도메인 모델 변환. 도메인 계층이 Room 을 모르게 하는 경계. */

fun WalletEntity.toDomain(): Wallet = Wallet(gold = gold, freeDiamond = freeDiamond, paidDiamond = paidDiamond)

fun Wallet.toEntity(): WalletEntity = WalletEntity(gold = gold, freeDiamond = freeDiamond, paidDiamond = paidDiamond)

fun EggEntity.toDomain(): Egg = Egg(
    eggId = eggId,
    grade = grade,
    colorVariant = colorVariant,
    source = source,
    acquiredAt = acquiredAt,
)

fun IncubatorEntity.toDomain(): Incubator = Incubator(
    eggId = eggId,
    grade = grade,
    totalTaps = totalTaps,
    remainingTaps = remainingTaps,
    autoHammerStartAt = autoHammerStartAt,
    autoHammerEndAt = autoHammerEndAt,
    lastSettledAt = lastSettledAt,
)

fun Incubator.toEntity(): IncubatorEntity = IncubatorEntity(
    eggId = eggId,
    grade = grade,
    totalTaps = totalTaps,
    remainingTaps = remainingTaps,
    autoHammerStartAt = autoHammerStartAt,
    autoHammerEndAt = autoHammerEndAt,
    lastSettledAt = lastSettledAt,
)

fun OwnedDinosaurEntity.toDomain(): OwnedDinosaur = OwnedDinosaur(
    speciesId = speciesId,
    count = count,
    firstObtainedAt = firstObtainedAt,
)

fun ExpeditionEntity.toDomain(): Expedition = Expedition(
    expeditionId = expeditionId,
    destinationId = destinationId,
    dinoIds = dinoIds,
    startAt = startAt,
    durationHours = durationHours,
    claimed = claimed,
)
