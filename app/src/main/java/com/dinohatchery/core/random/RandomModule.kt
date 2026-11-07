package com.dinohatchery.core.random

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlin.random.Random

/**
 * 결정: 공룡 결정·확률 보상 등 무작위 로직은 [Random] 을 주입받는다.
 * 테스트에서는 시드를 고정한 Random 이나 정해진 값을 돌려주는 가짜로 바꿔 끼운다.
 */
@Module
@InstallIn(SingletonComponent::class)
object RandomModule {
    @Provides
    fun provideRandom(): Random = Random.Default
}
