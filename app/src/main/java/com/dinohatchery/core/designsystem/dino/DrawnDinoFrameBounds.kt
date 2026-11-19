package com.dinohatchery.core.designsystem.dino

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 화면에 실제로 그리는 프레임([DinoSpriteCache]: PNG 시트가 있으면 그 그림, 없으면 코드 격자)의 불투명 픽셀 영역.
 * 결정(D-212): 히트박스를 그림과 같은 곳에서 계산한다 → 디자이너가 PNG 시트로 바꿔도 히트박스가 그 그림을 따라간다.
 */
@Singleton
class DrawnDinoFrameBounds @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : DinoFrameBoundsSource {
    override fun opaqueBounds(speciesId: String, pose: DinoPose): PixelBounds? =
        DinoSpriteCache.opaqueBounds(context, speciesId, pose)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DinoSpriteModule {
    @Binds
    abstract fun bindDinoFrameBoundsSource(impl: DrawnDinoFrameBounds): DinoFrameBoundsSource
}
