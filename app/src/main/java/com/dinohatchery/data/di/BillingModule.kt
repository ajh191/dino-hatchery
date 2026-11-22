package com.dinohatchery.data.di

import com.dinohatchery.BuildConfig
import com.dinohatchery.data.billing.PlayLicenseKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** FN-SHOP-004 결제 검증용 라이선스 키(local.properties → BuildConfig). */
@Module
@InstallIn(SingletonComponent::class)
object BillingModule {
    @Provides
    fun providePlayLicenseKey(): PlayLicenseKey = PlayLicenseKey(BuildConfig.PLAY_LICENSE_KEY)
}
