package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.dinohatchery.data.local.db.entity.CollectionRewardEntity
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.data.local.db.entity.MiniGameRecordEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.entity.WalletEntity

/** 클라우드 저장(SaveSnapshot)에 담는 진행 데이터 행 전부. 광고 시청 횟수(ad_watch)는 없다(D-157). */
data class SaveSnapshotRows(
    val wallet: WalletEntity?,
    val items: List<ItemInventoryEntity>,
    val eggs: List<EggEntity>,
    val incubator: IncubatorEntity?,
    val dinosaurs: List<OwnedDinosaurEntity>,
    val collectionRewards: List<CollectionRewardEntity>,
    val expeditions: List<ExpeditionEntity>,
    val miniGameRecords: List<MiniGameRecordEntity>,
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
    )

    /** 진행 데이터를 [rows] 로 통째로 바꾼다. 알·탐험 id 도 그대로 넣는다. */
    @Transaction
    open suspend fun replaceAll(rows: SaveSnapshotRows) {
        deleteWallet()
        deleteItems()
        deleteEggs()
        deleteIncubator()
        deleteDinosaurs()
        deleteCollectionRewards()
        deleteExpeditions()
        deleteMiniGameRecords()
        rows.wallet?.let { insertWallet(it) }
        insertItems(rows.items)
        insertEggs(rows.eggs)
        rows.incubator?.let { insertIncubator(it) }
        insertDinosaurs(rows.dinosaurs)
        insertCollectionRewards(rows.collectionRewards)
        insertExpeditions(rows.expeditions)
        insertMiniGameRecords(rows.miniGameRecords)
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

    @Insert
    protected abstract suspend fun insertEggs(entities: List<EggEntity>)

    @Insert
    protected abstract suspend fun insertIncubator(entity: IncubatorEntity)

    @Insert
    protected abstract suspend fun insertDinosaurs(entities: List<OwnedDinosaurEntity>)

    @Insert
    protected abstract suspend fun insertCollectionRewards(entities: List<CollectionRewardEntity>)

    @Insert
    protected abstract suspend fun insertExpeditions(entities: List<ExpeditionEntity>)

    @Insert
    protected abstract suspend fun insertMiniGameRecords(entities: List<MiniGameRecordEntity>)
}
