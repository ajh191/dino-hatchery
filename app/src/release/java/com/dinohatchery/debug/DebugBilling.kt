package com.dinohatchery.debug

import com.dinohatchery.data.billing.BillingRepository
import com.dinohatchery.data.billing.PlayBillingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 릴리스 빌드는 늘 진짜 Google Play 결제만 쓴다(가짜 결제 코드는 연결하지 않는다, 결정 D-238). */
@Module
@InstallIn(SingletonComponent::class)
abstract class BillingBindingModule {
    @Binds
    abstract fun bindBillingRepository(impl: PlayBillingRepository): BillingRepository
}
