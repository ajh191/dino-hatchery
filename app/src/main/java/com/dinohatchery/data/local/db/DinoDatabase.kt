package com.dinohatchery.data.local.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import com.dinohatchery.data.local.db.dao.AffectionDao
import com.dinohatchery.data.local.db.dao.CollectionRewardDao
import com.dinohatchery.data.local.db.dao.DailyMissionDao
import com.dinohatchery.data.local.db.dao.EggDao
import com.dinohatchery.data.local.db.dao.ExpeditionDao
import com.dinohatchery.data.local.db.dao.IncubatorDao
import com.dinohatchery.data.local.db.dao.ItemInventoryDao
import com.dinohatchery.data.local.db.dao.MilestoneDao
import com.dinohatchery.data.local.db.dao.MiniGameRecordDao
import com.dinohatchery.data.local.db.dao.OwnedDinosaurDao
import com.dinohatchery.data.local.db.dao.ProfileDao
import com.dinohatchery.data.local.db.dao.QuizDayDao
import com.dinohatchery.data.local.db.dao.SaveSnapshotDao
import com.dinohatchery.data.local.db.dao.WalletDao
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

/**
 * 사용자 진행 데이터 DB (명세 6절, FN-SYS-001).
 * 결정: 아이의 진행 데이터가 날아가지 않도록 fallbackToDestructiveMigration 은 쓰지 않는다.
 * 스키마를 바꾸면 version 을 올리고 Migration 을 작성한다 (스키마 JSON: app/schemas).
 *
 * 버전 기록:
 * - 2: 광고 시청 횟수 표(ad_watch)를 지웠다(D-182, 명세 9절: 광고 코드 금지). 다른 표의 진행 데이터는 그대로다.
 * - 3: 13절 다이아 수급 표 4개(quiz_day, daily_mission, daily_bonus, milestone)를 더했다(D-235). 표만 늘어서 자동 마이그레이션.
 * - 4: 유료 다이아(wallet.freeDiamond·paidDiamond, purchase 표)가 있던 버전. 그 기능은 없앴다(D-242).
 * - 5: 다시 3 과 같은 모양. 4 → 5 는 다이아 합계를 diamond 한 칸에 남기고 purchase 표를 지운다([DatabaseMigrations]).
 * - 6: 16절 호감도 표 2개(affection, daily_pet)를 더했다(D-290). 이미 보유한 공룡은 하트 1 로 시작한다([DatabaseMigrations.MIGRATION_5_6]).
 * - 7: 프로필 공룡 표(profile)를 더했다(FN-SYS-006, D-309). 표만 늘어서 자동 마이그레이션이고, 행이 없으면 벨로키랍토르다.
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
        MiniGameRecordEntity::class,
        QuizDayEntity::class,
        DailyMissionEntity::class,
        DailyBonusEntity::class,
        MilestoneEntity::class,
        AffectionEntity::class,
        DailyPetEntity::class,
        ProfileEntity::class,
    ],
    version = 7,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2, spec = DinoDatabase.DropAdWatch::class),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 6, to = 7),
    ],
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
    abstract fun miniGameRecordDao(): MiniGameRecordDao
    abstract fun quizDayDao(): QuizDayDao
    abstract fun dailyMissionDao(): DailyMissionDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun affectionDao(): AffectionDao
    abstract fun profileDao(): ProfileDao

    /** 클라우드 저장용 전체 읽기·바꾸기 (FN-SYS-004). */
    abstract fun saveSnapshotDao(): SaveSnapshotDao

    /** 1 → 2: 광고 시청 횟수 표만 지운다(D-182). */
    @DeleteTable(tableName = "ad_watch")
    class DropAdWatch : AutoMigrationSpec

    companion object {
        /** backup_rules.xml / data_extraction_rules.xml 의 파일 이름과 맞춘다. */
        const val NAME = "dino_hatchery.db"
    }
}
