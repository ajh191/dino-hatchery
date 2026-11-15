package com.dinohatchery.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.dinohatchery.core.coroutine.IoDispatcher
import com.dinohatchery.data.local.datastore.AccountDataStore
import com.dinohatchery.data.local.datastore.AccountPreferences
import com.dinohatchery.data.local.datastore.SettingsDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    /** 같은 파일에 DataStore 가 두 개 생기면 안 되므로 반드시 @Singleton. */
    @Provides
    @Singleton
    fun provideSettingsPreferences(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(SettingsDataStore.FILE_NAME) },
    )

    /** 계정 상태(FN-SYS-003). 설정과 다른 파일이라 자동 백업에서 빠진다(D-164). */
    @Provides
    @Singleton
    @AccountPreferences
    fun provideAccountPreferences(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(AccountDataStore.FILE_NAME) },
    )
}
