package com.dinohatchery.data.di

import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.auth.DataStoreAuthRepository
import com.dinohatchery.data.local.db.RoomTransactionRunner
import com.dinohatchery.data.local.seed.InitialSeedStore
import com.dinohatchery.data.local.seed.RoomInitialSeedStore
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.AbilityTipRepository
import com.dinohatchery.data.repository.DataStoreAbilityTipRepository
import com.dinohatchery.data.repository.AssetAbilityCatalogRepository
import com.dinohatchery.data.repository.AssetDinosaurCatalogRepository
import com.dinohatchery.data.repository.CollectionRewardRepository
import com.dinohatchery.data.repository.DailyMissionRepository
import com.dinohatchery.data.repository.MilestoneRepository
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.RoomAffectionRepository
import com.dinohatchery.data.repository.QuizRepository
import com.dinohatchery.data.repository.RoomDailyMissionRepository
import com.dinohatchery.data.repository.RoomMilestoneRepository
import com.dinohatchery.data.repository.RoomQuizRepository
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
import com.dinohatchery.data.repository.ProfileRepository
import com.dinohatchery.data.repository.RoomCollectionRewardRepository
import com.dinohatchery.data.repository.RoomEggRepository
import com.dinohatchery.data.repository.RoomExpeditionRepository
import com.dinohatchery.data.repository.RoomIncubatorRepository
import com.dinohatchery.data.repository.RoomItemRepository
import com.dinohatchery.data.repository.RoomMiniGameRecordRepository
import com.dinohatchery.data.repository.RoomOwnedDinosaurRepository
import com.dinohatchery.data.repository.RoomProfileRepository
import com.dinohatchery.data.repository.RoomWalletRepository
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.DataStoreTutorialHintRepository
import com.dinohatchery.data.repository.TutorialHintRepository
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.data.sync.LocalChangeSource
import com.dinohatchery.data.sync.RoomLocalChangeSource
import com.dinohatchery.data.sync.RoomSaveSnapshotStore
import com.dinohatchery.data.sync.SaveSnapshotStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Repository 인터페이스 → 구현 바인딩.
 * 클라우드 저장(FN-SYS-004)도 인터페이스(AuthRepository, CloudSaveDataSource) 뒤에 있어 테스트에서 가짜로 바꿔 끼운다.
 * 빌드마다 다른 클라우드 구현(CloudAuth, CloudSaveDataSource)은 src/cloud·src/guest 의 CloudModule 이 묶는다(D-320).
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
    abstract fun bindMiniGameRecordRepository(impl: RoomMiniGameRecordRepository): MiniGameRecordRepository

    @Binds
    abstract fun bindQuizRepository(impl: RoomQuizRepository): QuizRepository

    @Binds
    abstract fun bindDailyMissionRepository(impl: RoomDailyMissionRepository): DailyMissionRepository

    @Binds
    abstract fun bindMilestoneRepository(impl: RoomMilestoneRepository): MilestoneRepository

    @Binds
    abstract fun bindAffectionRepository(impl: RoomAffectionRepository): AffectionRepository

    @Binds
    abstract fun bindProfileRepository(impl: RoomProfileRepository): ProfileRepository

    @Binds
    abstract fun bindDinosaurCatalogRepository(impl: AssetDinosaurCatalogRepository): DinosaurCatalogRepository

    @Binds
    abstract fun bindAbilityCatalogRepository(impl: AssetAbilityCatalogRepository): AbilityCatalogRepository

    @Binds
    abstract fun bindAbilityTipRepository(impl: DataStoreAbilityTipRepository): AbilityTipRepository

    @Binds
    abstract fun bindTutorialHintRepository(impl: DataStoreTutorialHintRepository): TutorialHintRepository

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindPlayCharacterRepository(impl: DataStorePlayCharacterRepository): PlayCharacterRepository

    @Binds
    abstract fun bindSaveSnapshotStore(impl: RoomSaveSnapshotStore): SaveSnapshotStore

    @Binds
    abstract fun bindAuthRepository(impl: DataStoreAuthRepository): AuthRepository

    @Binds
    abstract fun bindLocalChangeSource(impl: RoomLocalChangeSource): LocalChangeSource
}
