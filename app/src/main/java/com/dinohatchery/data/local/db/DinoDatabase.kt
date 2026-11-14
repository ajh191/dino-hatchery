package com.dinohatchery.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dinohatchery.data.local.db.dao.AdWatchDao
import com.dinohatchery.data.local.db.dao.CollectionRewardDao
import com.dinohatchery.data.local.db.dao.EggDao
import com.dinohatchery.data.local.db.dao.ExpeditionDao
import com.dinohatchery.data.local.db.dao.IncubatorDao
import com.dinohatchery.data.local.db.dao.ItemInventoryDao
import com.dinohatchery.data.local.db.dao.MiniGameRecordDao
import com.dinohatchery.data.local.db.dao.OwnedDinosaurDao
import com.dinohatchery.data.local.db.dao.SaveSnapshotDao
import com.dinohatchery.data.local.db.dao.WalletDao
import com.dinohatchery.data.local.db.entity.AdWatchEntity
import com.dinohatchery.data.local.db.entity.CollectionRewardEntity
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.data.local.db.entity.MiniGameRecordEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.entity.WalletEntity

/**
 * 사용자 진행 데이터 DB (명세 6절, FN-SYS-001).
 * 결정: 아이의 진행 데이터가 날아가지 않도록 fallbackToDestructiveMigration 은 쓰지 않는다.
 * 스키마를 바꾸면 version 을 올리고 Migration 을 작성한다 (스키마 JSON: app/schemas).
 */
@Database(
    entities = [
        WalletEntity::class,
        ItemInventoryEntity::class,
        EggEntity::class,
        IncubatorEntity::class,
        OwnedDinosaurEntity::class,
        CollectionRewardEntity::class,
        ExpeditionEntity::class,
        AdWatchEntity::class,
        MiniGameRecordEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class DinoDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun itemInventoryDao(): ItemInventoryDao
    abstract fun eggDao(): EggDao
    abstract fun incubatorDao(): IncubatorDao
    abstract fun ownedDinosaurDao(): OwnedDinosaurDao
    abstract fun collectionRewardDao(): CollectionRewardDao
    abstract fun expeditionDao(): ExpeditionDao
    abstract fun adWatchDao(): AdWatchDao
    abstract fun miniGameRecordDao(): MiniGameRecordDao

    /** 클라우드 저장용 전체 읽기·바꾸기 (FN-SYS-004). 테이블을 더하지 않아 스키마 버전은 그대로다. */
    abstract fun saveSnapshotDao(): SaveSnapshotDao

    companion object {
        /** backup_rules.xml / data_extraction_rules.xml 의 파일 이름과 맞춘다. */
        const val NAME = "dino_hatchery.db"
    }
}
