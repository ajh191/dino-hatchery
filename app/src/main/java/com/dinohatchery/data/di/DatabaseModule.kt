package com.dinohatchery.data.di

import android.content.Context
import androidx.room.Room
import com.dinohatchery.data.local.db.DatabaseMigrations
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.data.local.db.dao.AffectionDao
import com.dinohatchery.data.local.db.dao.CollectionRewardDao
import com.dinohatchery.data.local.db.dao.DailyMissionDao
import com.dinohatchery.data.local.db.dao.MilestoneDao
import com.dinohatchery.data.local.db.dao.QuizDayDao
import com.dinohatchery.data.local.db.dao.EggDao
import com.dinohatchery.data.local.db.dao.ExpeditionDao
import com.dinohatchery.data.local.db.dao.IncubatorDao
import com.dinohatchery.data.local.db.dao.ItemInventoryDao
import com.dinohatchery.data.local.db.dao.MiniGameRecordDao
import com.dinohatchery.data.local.db.dao.OwnedDinosaurDao
import com.dinohatchery.data.local.db.dao.ProfileDao
import com.dinohatchery.data.local.db.dao.SaveSnapshotDao
import com.dinohatchery.data.local.db.dao.WalletDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DinoDatabase =
        Room.databaseBuilder(context, DinoDatabase::class.java, DinoDatabase.NAME)
            .addMigrations(*DatabaseMigrations.ALL)
            .build()

    @Provides
    fun provideWalletDao(db: DinoDatabase): WalletDao = db.walletDao()

    @Provides
    fun provideItemInventoryDao(db: DinoDatabase): ItemInventoryDao = db.itemInventoryDao()

    @Provides
    fun provideEggDao(db: DinoDatabase): EggDao = db.eggDao()

    @Provides
    fun provideIncubatorDao(db: DinoDatabase): IncubatorDao = db.incubatorDao()

    @Provides
    fun provideOwnedDinosaurDao(db: DinoDatabase): OwnedDinosaurDao = db.ownedDinosaurDao()

    @Provides
    fun provideCollectionRewardDao(db: DinoDatabase): CollectionRewardDao = db.collectionRewardDao()

    @Provides
    fun provideExpeditionDao(db: DinoDatabase): ExpeditionDao = db.expeditionDao()

    @Provides
    fun provideMiniGameRecordDao(db: DinoDatabase): MiniGameRecordDao = db.miniGameRecordDao()

    @Provides
    fun provideQuizDayDao(db: DinoDatabase): QuizDayDao = db.quizDayDao()

    @Provides
    fun provideDailyMissionDao(db: DinoDatabase): DailyMissionDao = db.dailyMissionDao()

    @Provides
    fun provideMilestoneDao(db: DinoDatabase): MilestoneDao = db.milestoneDao()

    @Provides
    fun provideAffectionDao(db: DinoDatabase): AffectionDao = db.affectionDao()

    @Provides
    fun provideProfileDao(db: DinoDatabase): ProfileDao = db.profileDao()

    @Provides
    fun provideSaveSnapshotDao(db: DinoDatabase): SaveSnapshotDao = db.saveSnapshotDao()
}
