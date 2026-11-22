package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.core.time.GameDay
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.DailyMissionRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.mission.DailyMissionPicker
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.MissionProgressTracker
import com.dinohatchery.domain.model.ClaimMissionResult
import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.DailyMissionBoard
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import javax.inject.Inject

/**
 * [FN-ECON-002] 그날의 미션을 준비한다: 지난 날의 미션·보너스를 지우고(못 한 미션은 조용히 사라진다),
 * 오늘 미션이 없으면 날짜 시드로 3개를 골라 저장한다([DailyMissionPicker]). 이미 있으면 그대로 돌려준다.
 */
class EnsureDailyMissionsUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val missionRepository: DailyMissionRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val abilityCatalog: AbilityCatalogRepository,
) {
    suspend operator fun invoke(date: LocalDate): List<DailyMission> {
        val abilities = loadAbilities()
        return transactionRunner { ensureInTransaction(date, abilities) }
    }

    /** 에셋 읽기가 DB 트랜잭션을 붙잡지 않도록 트랜잭션 밖에서 먼저 읽는다(캐시됨). */
    suspend fun loadAbilities(): Map<String, DinoAbilities> = loadAbilitiesOrEmpty(abilityCatalog)

    /** 반드시 호출하는 쪽의 TransactionRunner 안에서 부른다. */
    suspend fun ensureInTransaction(date: LocalDate, abilities: Map<String, DinoAbilities>): List<DailyMission> {
        val key = GameDay.keyOf(date)
        missionRepository.deleteOtherDays(key)
        val existing = missionRepository.getMissions(key)
        if (existing.isNotEmpty()) return existing
        val ownedIds = ownedDinosaurRepository.getAll().mapTo(mutableSetOf()) { it.speciesId }
        missionRepository.insertMissions(DailyMissionPicker.pick(date, DailyMissionPicker.availableTypes(ownedIds, abilities)))
        return missionRepository.getMissions(key)
    }
}

/** 오늘의 미션 + 보너스 구독. 자정이 지나면(앱을 켜 둔 채여도) 새 날의 미션으로 바뀐다. */
class ObserveDailyMissionsUseCase @Inject constructor(
    private val ensureDailyMissions: EnsureDailyMissionsUseCase,
    private val missionRepository: DailyMissionRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<DailyMissionBoard> = GameDay.observeToday(clock).flatMapLatest { date ->
        flow {
            ensureDailyMissions(date)
            val key = GameDay.keyOf(date)
            emitAll(
                combine(missionRepository.missions(key), missionRepository.bonusClaimed(key)) { missions, bonus ->
                    DailyMissionBoard(dateKey = key, missions = missions, bonusClaimed = bonus)
                },
            )
        }
    }
}

/**
 * 게임 이벤트 하나를 오늘의 미션 진행에 반영한다([MissionProgressTracker]). 한 트랜잭션에서 미션 준비 → 진행 올리기.
 * @return 이번 이벤트로 막 다 한 미션.
 */
class RecordGameEventUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val ensureDailyMissions: EnsureDailyMissionsUseCase,
    private val missionRepository: DailyMissionRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(event: GameEvent): List<DailyMission> {
        val date = GameDay.today(clock)
        val abilities = ensureDailyMissions.loadAbilities()
        return transactionRunner {
            val missions = ensureDailyMissions.ensureInTransaction(date, abilities)
            val updated = MissionProgressTracker.apply(missions, event)
            updated.forEach { missionRepository.raiseProgress(it.dateKey, it.slot, it.progress) }
            MissionProgressTracker.newlyCompleted(missions, updated)
        }
    }
}

/**
 * 미션 [받기] (FN-ECON-002). 한 트랜잭션에서 수령 표시(다 했고 아직 안 받았을 때만 바뀌는 조건부 UPDATE) + 다이아 지급.
 * 연타해도 한 번만 받고, 지급이 실패하면 수령 표시도 되돌린다. 그 사이 자정이 지났으면 받지 않는다.
 */
class ClaimMissionUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val missionRepository: DailyMissionRepository,
    private val grantReward: GrantRewardUseCase,
    private val clock: Clock,
) {
    suspend operator fun invoke(dateKey: String, slot: Int): ClaimMissionResult {
        if (GameDay.todayKey(clock) != dateKey) return ClaimMissionResult.DayChanged
        return transactionRunner {
            val mission = missionRepository.getMissions(dateKey).firstOrNull { it.slot == slot }
            when {
                mission == null -> ClaimMissionResult.DayChanged
                mission.claimed -> ClaimMissionResult.AlreadyClaimed
                !mission.isComplete -> ClaimMissionResult.NotReady
                !missionRepository.claimMission(dateKey, slot) -> ClaimMissionResult.AlreadyClaimed
                else -> {
                    val diamonds = GameConfig.Mission.DIAMONDS_PER_MISSION
                    grantReward(Reward.Diamond(diamonds), EggSource.REWARD)
                    ClaimMissionResult.Claimed(diamonds)
                }
            }
        }
    }
}

/** 미션 3개를 모두 받으면 주는 보너스 받기. 하루에 한 번만. */
class ClaimDailyBonusUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val missionRepository: DailyMissionRepository,
    private val grantReward: GrantRewardUseCase,
    private val clock: Clock,
) {
    suspend operator fun invoke(dateKey: String): ClaimMissionResult {
        if (GameDay.todayKey(clock) != dateKey) return ClaimMissionResult.DayChanged
        return transactionRunner {
            val missions = missionRepository.getMissions(dateKey)
            when {
                missions.isEmpty() -> ClaimMissionResult.DayChanged
                !missions.all { it.claimed } -> ClaimMissionResult.NotReady
                !missionRepository.claimBonus(dateKey) -> ClaimMissionResult.AlreadyClaimed
                else -> {
                    val diamonds = GameConfig.Mission.ALL_CLEAR_BONUS_DIAMONDS
                    grantReward(Reward.Diamond(diamonds), EggSource.REWARD)
                    ClaimMissionResult.Claimed(diamonds)
                }
            }
        }
    }
}
