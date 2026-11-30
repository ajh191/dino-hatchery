package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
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

/** 클라우드 저장(SaveSnapshot)에 담는 진행 데이터 행 전부. */
data class SaveSnapshotRows(
    val wallet: WalletEntity?,
    val items: List<ItemInventoryEntity>,
    val eggs: List<EggEntity>,
    val incubator: IncubatorEntity?,
    val dinosaurs: List<OwnedDinosaurEntity>,
    val collectionRewards: List<CollectionRewardEntity>,
    val expeditions: List<ExpeditionEntity>,
    val miniGameRecords: List<MiniGameRecordEntity>,
    /** 13절(D-235): 오늘의 퀴즈 푼 기록·일일 미션·보너스·러닝 기록 달성. */
    val quizDays: List<QuizDayEntity> = emptyList(),
    val dailyMissions: List<DailyMissionEntity> = emptyList(),
    val dailyBonuses: List<DailyBonusEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    /** 16절(D-291): 호감도·오늘 쓰다듬기 횟수. */
    val affections: List<AffectionEntity> = emptyList(),
    val dailyPets: List<DailyPetEntity> = emptyList(),
    /** FN-SYS-006(D-309): 프로필 공룡. 고른 적이 없으면 null. */
    val profile: ProfileEntity? = null,
)

/**
 * 클라우드 저장용으로 진행 데이터 전체를 한 번에 읽고 바꾼다 (FN-SYS-004).
 * 결정(D-157): 읽기·바꾸기 모두 한 트랜잭션이다 → 부화 중에 읽어도 지갑과 알이 서로 다른 순간의 값이 섞이지 않고,
 * 바꾸다가 실패하면 기기 기록이 그대로 남는다(반쪽 기록 없음). 다른 DAO 는 건드리지 않는다.
 */
@Dao
abstract class SaveSnapshotDao {

    @Transaction
    open suspend fun readAll(): SaveSnapshotRows = SaveSnapshotRows(
        wallet = wallet(),
        items = items(),
        eggs = eggs(),
        incubator = incubator(),
        dinosaurs = dinosaurs(),
        collectionRewards = collectionRewards(),
        expeditions = expeditions(),
        miniGameRecords = miniGameRecords(),
        quizDays = quizDays(),
        dailyMissions = dailyMissions(),
        dailyBonuses = dailyBonuses(),
        milestones = milestones(),
        affections = affections(),
        dailyPets = dailyPets(),
        profile = profile(),
    )

    /**
     * 진행 데이터를 [rows] 로 통째로 바꾼다.
     *
     * 결정(D-168): 알·탐험 id 는 새로 매기고(AUTOINCREMENT → 이 기기에서 한 번도 쓰지 않은 번호) 부화대가 새 알 id 를 가리키게 고친다.
     * 기기마다 시드 알 id 가 같아서(1, 2) 그대로 넣으면, 화면이 메모리에 들고 있던 옛 알의 탭 진행이나 예약해 둔 알림이
     * 같은 번호의 다른 알·탐험에 붙을 수 있다. 번호가 달라지면 옛 저장·알림은 "알이 바뀜" 으로 무시된다.
     * 부화대가 가리키는 알이 사본에 없으면(깨진 기록) 빈 부화대로 넣는다.
     */
    @Transaction
    open suspend fun replaceAll(rows: SaveSnapshotRows) {
        clearAll()
        rows.wallet?.let { insertWallet(it) }
        insertItems(rows.items)
        val newEggIds = rows.eggs.sortedBy { it.eggId }.associate { egg -> egg.eggId to insertEgg(egg.copy(eggId = 0)) }
        rows.incubator?.let { incubator ->
            val newEggId = incubator.eggId?.let(newEggIds::get)
            insertIncubator(
                if (newEggId != null) {
                    incubator.copy(eggId = newEggId)
                } else {
                    IncubatorEntity(
                        eggId = null,
                        grade = null,
                        totalTaps = 0,
                        remainingTaps = 0,
                        autoHammerStartAt = null,
                        autoHammerEndAt = null,
                        lastSettledAt = incubator.lastSettledAt,
                    )
                },
            )
        }
        insertDinosaurs(rows.dinosaurs)
        insertCollectionRewards(rows.collectionRewards)
        rows.expeditions.sortedBy { it.expeditionId }.forEach { insertExpedition(it.copy(expeditionId = 0)) }
        insertMiniGameRecords(rows.miniGameRecords)
        insertQuizDays(rows.quizDays)
        insertDailyMissions(rows.dailyMissions)
        insertDailyBonuses(rows.dailyBonuses)
        insertMilestones(rows.milestones)
        insertAffections(rows.affections)
        insertDailyPets(rows.dailyPets)
        rows.profile?.let { insertProfile(it) }
    }

    /** 진행 데이터를 모두 지운다(로그아웃 초기화·기록 바꾸기). */
    @Transaction
    open suspend fun clearAll() {
        deleteWallet()
        deleteItems()
        deleteEggs()
        deleteIncubator()
        deleteDinosaurs()
        deleteCollectionRewards()
        deleteExpeditions()
        deleteMiniGameRecords()
        deleteQuizDays()
        deleteDailyMissions()
        deleteDailyBonuses()
        deleteMilestones()
        deleteAffections()
        deleteDailyPets()
        deleteProfile()
    }

    @Query("SELECT * FROM wallet WHERE id = 0")
    protected abstract suspend fun wallet(): WalletEntity?

    @Query("SELECT * FROM item_inventory ORDER BY itemType")
    protected abstract suspend fun items(): List<ItemInventoryEntity>

    @Query("SELECT * FROM egg ORDER BY eggId")
    protected abstract suspend fun eggs(): List<EggEntity>

    @Query("SELECT * FROM incubator WHERE id = 0")
    protected abstract suspend fun incubator(): IncubatorEntity?

    @Query("SELECT * FROM owned_dinosaur ORDER BY firstObtainedAt, speciesId")
    protected abstract suspend fun dinosaurs(): List<OwnedDinosaurEntity>

    @Query("SELECT * FROM collection_reward ORDER BY rewardId")
    protected abstract suspend fun collectionRewards(): List<CollectionRewardEntity>

    @Query("SELECT * FROM expedition ORDER BY expeditionId")
    protected abstract suspend fun expeditions(): List<ExpeditionEntity>

    @Query("SELECT * FROM mini_game_record ORDER BY gameType")
    protected abstract suspend fun miniGameRecords(): List<MiniGameRecordEntity>

    @Query("SELECT * FROM quiz_day ORDER BY dateKey, questionIndex")
    protected abstract suspend fun quizDays(): List<QuizDayEntity>

    @Query("SELECT * FROM daily_mission ORDER BY dateKey, slot")
    protected abstract suspend fun dailyMissions(): List<DailyMissionEntity>

    @Query("SELECT * FROM daily_bonus ORDER BY dateKey")
    protected abstract suspend fun dailyBonuses(): List<DailyBonusEntity>

    @Query("SELECT * FROM milestone ORDER BY milestoneId")
    protected abstract suspend fun milestones(): List<MilestoneEntity>

    @Query("SELECT * FROM affection ORDER BY speciesId")
    protected abstract suspend fun affections(): List<AffectionEntity>

    @Query("SELECT * FROM daily_pet ORDER BY dateKey")
    protected abstract suspend fun dailyPets(): List<DailyPetEntity>

    @Query("SELECT * FROM profile WHERE id = 0")
    protected abstract suspend fun profile(): ProfileEntity?

    @Query("DELETE FROM profile")
    protected abstract suspend fun deleteProfile()

    @Insert
    protected abstract suspend fun insertProfile(entity: ProfileEntity)

    @Query("DELETE FROM affection")
    protected abstract suspend fun deleteAffections()

    @Query("DELETE FROM daily_pet")
    protected abstract suspend fun deleteDailyPets()

    @Insert
    protected abstract suspend fun insertAffections(entities: List<AffectionEntity>)

    @Insert
    protected abstract suspend fun insertDailyPets(entities: List<DailyPetEntity>)

    @Query("DELETE FROM quiz_day")
    protected abstract suspend fun deleteQuizDays()

    @Query("DELETE FROM daily_mission")
    protected abstract suspend fun deleteDailyMissions()

    @Query("DELETE FROM daily_bonus")
    protected abstract suspend fun deleteDailyBonuses()

    @Query("DELETE FROM milestone")
    protected abstract suspend fun deleteMilestones()

    @Insert
    protected abstract suspend fun insertQuizDays(entities: List<QuizDayEntity>)

    @Insert
    protected abstract suspend fun insertDailyMissions(entities: List<DailyMissionEntity>)

    @Insert
    protected abstract suspend fun insertDailyBonuses(entities: List<DailyBonusEntity>)

    @Insert
    protected abstract suspend fun insertMilestones(entities: List<MilestoneEntity>)

    @Query("DELETE FROM wallet")
    protected abstract suspend fun deleteWallet()

    @Query("DELETE FROM item_inventory")
    protected abstract suspend fun deleteItems()

    @Query("DELETE FROM egg")
    protected abstract suspend fun deleteEggs()

    @Query("DELETE FROM incubator")
    protected abstract suspend fun deleteIncubator()

    @Query("DELETE FROM owned_dinosaur")
    protected abstract suspend fun deleteDinosaurs()

    @Query("DELETE FROM collection_reward")
    protected abstract suspend fun deleteCollectionRewards()

    @Query("DELETE FROM expedition")
    protected abstract suspend fun deleteExpeditions()

    @Query("DELETE FROM mini_game_record")
    protected abstract suspend fun deleteMiniGameRecords()

    @Insert
    protected abstract suspend fun insertWallet(entity: WalletEntity)

    @Insert
    protected abstract suspend fun insertItems(entities: List<ItemInventoryEntity>)

    /** @return 새로 매긴 알 id. */
    @Insert
    protected abstract suspend fun insertEgg(entity: EggEntity): Long

    @Insert
    protected abstract suspend fun insertIncubator(entity: IncubatorEntity)

    @Insert
    protected abstract suspend fun insertDinosaurs(entities: List<OwnedDinosaurEntity>)

    @Insert
    protected abstract suspend fun insertCollectionRewards(entities: List<CollectionRewardEntity>)

    @Insert
    protected abstract suspend fun insertExpedition(entity: ExpeditionEntity): Long

    @Insert
    protected abstract suspend fun insertMiniGameRecords(entities: List<MiniGameRecordEntity>)
}
