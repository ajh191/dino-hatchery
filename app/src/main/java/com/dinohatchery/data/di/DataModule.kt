package com.dinohatchery.data.di

import com.dinohatchery.data.local.db.RoomTransactionRunner
import com.dinohatchery.data.local.seed.InitialSeedStore
import com.dinohatchery.data.local.seed.RoomInitialSeedStore
import com.dinohatchery.data.repository.AdWatchRepository
import com.dinohatchery.data.repository.AssetDinosaurCatalogRepository
import com.dinohatchery.data.repository.CollectionRewardRepository
import com.dinohatchery.data.repository.DataStorePlayCharacterRepository
import com.dinohatchery.data.repository.DataStoreSettingsRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.ExpeditionRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.PlayCharacterRepository
import com.dinohatchery.data.repository.RoomAdWatchRepository
import com.dinohatchery.data.repository.RoomCollectionRewardRepository
import com.dinohatchery.data.repository.RoomEggRepository
import com.dinohatchery.data.repository.RoomExpeditionRepository
import com.dinohatchery.data.repository.RoomIncubatorRepository
import com.dinohatchery.data.repository.RoomItemRepository
import com.dinohatchery.data.repository.RoomMiniGameRecordRepository
import com.dinohatchery.data.repository.RoomOwnedDinosaurRepository
import com.dinohatchery.data.repository.RoomWalletRepository
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.data.sync.RoomSaveSnapshotStore
import com.dinohatchery.data.sync.SaveSnapshotStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Repository 인터페이스 → 구현 바인딩.
 * Phase 3 클라우드 동기화 때는 여기서 구현만 바꿔 끼우면 된다.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun bindTransactionRunner(impl: RoomTransactionRunner): TransactionRunner

    @Binds
    abstract fun bindInitialSeedStore(impl: RoomInitialSeedStore): InitialSeedStore

    @Binds
    abstract fun bindWalletRepository(impl: RoomWalletRepository): WalletRepository

    @Binds
    abstract fun bindItemRepository(impl: RoomItemRepository): ItemRepository

    @Binds
    abstract fun bindEggRepository(impl: RoomEggRepository): EggRepository

    @Binds
    abstract fun bindIncubatorRepository(impl: RoomIncubatorRepository): IncubatorRepository

    @Binds
    abstract fun bindOwnedDinosaurRepository(impl: RoomOwnedDinosaurRepository): OwnedDinosaurRepository

    @Binds
    abstract fun bindCollectionRewardRepository(impl: RoomCollectionRewardRepository): CollectionRewardRepository

    @Binds
    abstract fun bindExpeditionRepository(impl: RoomExpeditionRepository): ExpeditionRepository

    @Binds
    abstract fun bindAdWatchRepository(impl: RoomAdWatchRepository): AdWatchRepository

    @Binds
    abstract fun bindMiniGameRecordRepository(impl: RoomMiniGameRecordRepository): MiniGameRecordRepository

    @Binds
    abstract fun bindDinosaurCatalogRepository(impl: AssetDinosaurCatalogRepository): DinosaurCatalogRepository

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindPlayCharacterRepository(impl: DataStorePlayCharacterRepository): PlayCharacterRepository

    @Binds
    abstract fun bindSaveSnapshotStore(impl: RoomSaveSnapshotStore): SaveSnapshotStore
}
