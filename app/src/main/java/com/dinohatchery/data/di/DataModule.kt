package com.dinohatchery.data.di

import com.dinohatchery.data.repository.InMemoryWalletRepository
import com.dinohatchery.data.repository.WalletRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun bindWalletRepository(impl: InMemoryWalletRepository): WalletRepository
}
