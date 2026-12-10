package com.dinohatchery.data.di

import com.dinohatchery.data.auth.CloudAuth
import com.dinohatchery.data.auth.FirebaseCloudAuth
import com.dinohatchery.data.remote.CloudSaveDataSource
import com.dinohatchery.data.remote.FirestoreSaveDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 클라우드 빌드(D-320): Google 로그인·클라우드 저장을 Firebase 로 묶는다. 게스트 빌드는 src/guest 의 같은 이름 모듈을 쓴다. */
@Module
@InstallIn(SingletonComponent::class)
abstract class CloudModule {
    @Binds
    abstract fun bindCloudAuth(impl: FirebaseCloudAuth): CloudAuth

    @Binds
    abstract fun bindCloudSaveDataSource(impl: FirestoreSaveDataSource): CloudSaveDataSource
}
