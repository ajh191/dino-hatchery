package com.dinohatchery.core.config

import com.dinohatchery.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * 빌드마다 켜고 끄는 기능 (D-320). 값은 gradle.properties 의 dinohatchery.cloudSave 에서 온다.
 * ViewModel 은 이 값을 주입받아(테스트에서 바꿔 끼울 수 있게) 쓰고, 화면은 [BuildConfig.CLOUD_SAVE] 를 바로 본다.
 *
 * @param cloudSave false(v1 게스트 전용)면 시작 화면 없이 게스트로 시작하고 로그인·계정 관리를 보이지 않는다.
 */
data class BuildFeatures(val cloudSave: Boolean)

@Module
@InstallIn(SingletonComponent::class)
object BuildFeaturesModule {
    @Provides
    fun provideBuildFeatures(): BuildFeatures = BuildFeatures(cloudSave = BuildConfig.CLOUD_SAVE)
}
