package com.dinohatchery.data.di

import android.content.Context
import androidx.room.Room
import com.dinohatchery.data.local.db.DinoDatabase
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
        Room.databaseBuilder(context, DinoDatabase::class.java, DinoDatabase.NAME).build()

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
    fun provideAdWatchDao(db: DinoDatabase): AdWatchDao = db.adWatchDao()

    @Provides
    fun provideMiniGameRecordDao(db: DinoDatabase): MiniGameRecordDao = db.miniGameRecordDao()

    @Provides
    fun provideSaveSnapshotDao(db: DinoDatabase): SaveSnapshotDao = db.saveSnapshotDao()
}
