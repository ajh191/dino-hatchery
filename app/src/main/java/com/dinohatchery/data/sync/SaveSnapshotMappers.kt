package com.dinohatchery.data.sync

import com.dinohatchery.data.local.db.dao.SaveSnapshotRows
import com.dinohatchery.data.local.db.entity.AffectionEntity
import com.dinohatchery.data.local.db.entity.CollectionRewardEntity
import com.dinohatchery.data.local.db.entity.DailyPetEntity
import com.dinohatchery.data.local.db.entity.DailyBonusEntity
import com.dinohatchery.data.local.db.entity.DailyMissionEntity
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.data.local.db.entity.MilestoneEntity
import com.dinohatchery.data.local.db.entity.MiniGameRecordEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.entity.ProfileEntity
import com.dinohatchery.data.local.db.entity.QuizDayEntity
import com.dinohatchery.data.local.db.entity.WalletEntity
import com.dinohatchery.domain.logic.ProfileRules

/** Room 행 ↔ [SaveSnapshot] 변환. 순수 Kotlin 이라 단위 테스트로 왕복을 확인한다. */

/** 지갑이 아직 없으면(시드 전) 0 / 0, 부화대 행이 없으면 빈 부화대로 담는다. */
fun SaveSnapshotRows.toSnapshot(updatedAt: Long): SaveSnapshot = SaveSnapshot(
    updatedAt = updatedAt,
    wallet = WalletSnapshot(gold = wallet?.gold ?: 0, diamond = wallet?.diamond ?: 0),
    items = items.map { ItemSnapshot(type = it.itemType, count = it.count) },
    eggs = eggs.map {
        EggSnapshot(
            eggId = it.eggId,
            grade = it.grade,
            colorVariant = it.colorVariant,
            source = it.source,
            acquiredAt = it.acquiredAt,
        )
    },
    incubator = incubator?.let {
        IncubatorSnapshot(
            eggId = it.eggId,
            grade = it.grade,
            totalTaps = it.totalTaps,
            remainingTaps = it.remainingTaps,
            autoHammerStartAt = it.autoHammerStartAt,
            autoHammerEndAt = it.autoHammerEndAt,
            lastSettledAt = it.lastSettledAt,
        )
    } ?: IncubatorSnapshot.EMPTY,
    dinosaurs = dinosaurs.map {
        DinosaurSnapshot(speciesId = it.speciesId, count = it.count, firstObtainedAt = it.firstObtainedAt)
    },
    collectionRewards = collectionRewards.map {
        CollectionRewardSnapshot(rewardId = it.rewardId, claimed = it.claimed, claimedAt = it.claimedAt)
    },
    expeditions = expeditions.map {
        ExpeditionSnapshot(
            expeditionId = it.expeditionId,
            destinationId = it.destinationId,
            dinoIds = it.dinoIds,
            startAt = it.startAt,
            durationHours = it.durationHours,
            claimed = it.claimed,
        )
    },
    miniGameRecords = miniGameRecords.map { MiniGameRecordSnapshot(gameType = it.gameType, bestScore = it.bestScore) },
    quizDays = quizDays.map { QuizDaySnapshot(it.dateKey, it.questionIndex, it.answered, it.correct) },
    dailyMissions = dailyMissions.map { DailyMissionSnapshot(it.dateKey, it.slot, it.missionType, it.target, it.progress, it.claimed) },
    dailyBonuses = dailyBonuses.map { DailyBonusSnapshot(it.dateKey, it.claimed) },
    milestones = milestones.map { MilestoneSnapshot(it.milestoneId, it.achievedAt, it.claimed) },
    affections = affections.map { AffectionSnapshot(it.speciesId, it.points, it.level, it.rewardedLevel) },
    dailyPets = dailyPets.map { DailyPetSnapshot(it.dateKey, it.count) },
    profileSpeciesId = ProfileRules.resolve(
        savedId = profile?.profileSpeciesId,
        ownedIds = dinosaurs.filter { it.count > 0 }.map { it.speciesId }.toSet(),
    ),
)

/**
 * 결정(D-157): 복원하면 지갑·부화대 행이 늘 생긴다 → 시드 완료로 보여(RoomInitialSeedStore) 다시 시드되지 않는다.
 * 결정(D-310): 사본의 프로필 공룡을 사본에서 보유하지 않으면 벨로키랍토르로 바꿔 넣는다.
 */
fun SaveSnapshot.toRows(): SaveSnapshotRows = SaveSnapshotRows(
    wallet = WalletEntity(gold = wallet.gold, diamond = wallet.diamond),
    items = items.map { ItemInventoryEntity(itemType = it.type, count = it.count) },
    eggs = eggs.map {
        EggEntity(
            eggId = it.eggId,
            grade = it.grade,
            colorVariant = it.colorVariant,
            source = it.source,
            acquiredAt = it.acquiredAt,
        )
    },
    incubator = IncubatorEntity(
        eggId = incubator.eggId,
        grade = incubator.grade,
        totalTaps = incubator.totalTaps,
        remainingTaps = incubator.remainingTaps,
        autoHammerStartAt = incubator.autoHammerStartAt,
        autoHammerEndAt = incubator.autoHammerEndAt,
        lastSettledAt = incubator.lastSettledAt,
    ),
    dinosaurs = dinosaurs.map {
        OwnedDinosaurEntity(speciesId = it.speciesId, count = it.count, firstObtainedAt = it.firstObtainedAt)
    },
    collectionRewards = collectionRewards.map {
        CollectionRewardEntity(rewardId = it.rewardId, claimed = it.claimed, claimedAt = it.claimedAt)
    },
    expeditions = expeditions.map {
        ExpeditionEntity(
            expeditionId = it.expeditionId,
            destinationId = it.destinationId,
            dinoIds = it.dinoIds,
            startAt = it.startAt,
            durationHours = it.durationHours,
            claimed = it.claimed,
        )
    },
    miniGameRecords = miniGameRecords.map { MiniGameRecordEntity(gameType = it.gameType, bestScore = it.bestScore) },
    quizDays = quizDays.map { QuizDayEntity(it.dateKey, it.questionIndex, it.answered, it.correct) },
    dailyMissions = dailyMissions.map { DailyMissionEntity(it.dateKey, it.slot, it.missionType, it.target, it.progress, it.claimed) },
    dailyBonuses = dailyBonuses.map { DailyBonusEntity(it.dateKey, it.claimed) },
    milestones = milestones.map { MilestoneEntity(it.milestoneId, it.achievedAt, it.claimed) },
    affections = affections.map { AffectionEntity(it.speciesId, it.points, it.level, it.rewardedLevel) },
    dailyPets = dailyPets.map { DailyPetEntity(it.dateKey, it.count) },
    profile = ProfileEntity(
        profileSpeciesId = ProfileRules.resolve(
            savedId = profileSpeciesId,
            ownedIds = dinosaurs.filter { it.count > 0 }.map { it.speciesId }.toSet(),
        ),
    ),
)
