package com.dinohatchery.data.di

import com.dinohatchery.data.auth.CloudAuth
import com.dinohatchery.data.auth.NoCloudAuth
import com.dinohatchery.data.remote.CloudSaveDataSource
import com.dinohatchery.data.remote.NoCloudSaveDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 게스트 빌드(D-320): 로그인·클라우드 저장 자리에 빈 구현을 묶는다. 클라우드 빌드는 src/cloud 의 같은 이름 모듈을 쓴다. */
@Module
@InstallIn(SingletonComponent::class)
abstract class CloudModule {
    @Binds
    abstract fun bindCloudAuth(impl: NoCloudAuth): CloudAuth

    @Binds
    abstract fun bindCloudSaveDataSource(impl: NoCloudSaveDataSource): CloudSaveDataSource
}
