package com.dinohatchery.core.designsystem.dino

/** 칸 안에 그릴 위치·크기(px). [scale] 은 1 이상이면 정수 배율, 0 이면 칸이 64px 보다 작아 줄여 그린다. */
data class SpritePlacement(val left: Int, val top: Int, val size: Int, val scale: Int)

/**
 * 정수 배율 + 가운데 정렬 계산 (명세 11-2). 소수 배율로 늘리면 픽셀 크기가 들쭉날쭉해지므로
 * 칸에 들어가는 가장 큰 정수 배율만 쓴다. 위치도 정수 px 로 맞춰 픽셀 경계가 흐려지지 않게 한다.
 */
object DinoSpriteLayout {
    fun place(widthPx: Int, heightPx: Int, spriteSize: Int = DinoSpriteSpec.SIZE): SpritePlacement {
        val side = minOf(widthPx, heightPx)
        val scale = side / spriteSize
        // 결정(D-186): 칸이 64px 보다 작으면(정수 배율 불가) 칸에 맞게 줄인다. 잘려서 안 보이는 것보다 낫다.
        val size = if (scale >= 1) spriteSize * scale else side.coerceAtLeast(0)
        return SpritePlacement(left = (widthPx - size) / 2, top = (heightPx - size) / 2, size = size, scale = scale)
    }

    /**
     * 얼굴 영역([crop])이 칸에 다 들어오는 가장 큰 정수 배율로 키우고, 그 영역을 칸 가운데에 둔다 (FN-SYS-005·006).
     * 결정(D-304): 돌려주는 값은 **프레임 전체**의 위치다(칸 밖은 clip 으로 가린다). 얼굴 영역만 그리면 배율이 맞아떨어지지 않는
     * 화면에서 목이 칸 가운데서 뚝 잘려 보이는데, 이렇게 하면 남는 자리에 몸통 도트가 이어진다.
     */
    fun placeCrop(
        widthPx: Int,
        heightPx: Int,
        crop: ProfileCrop,
        spriteSize: Int = DinoSpriteSpec.SIZE,
    ): SpritePlacement {
        val scale = (minOf(widthPx, heightPx) / crop.size).coerceAtLeast(1)
        return SpritePlacement(
            left = (widthPx - crop.size * scale) / 2 - crop.x * scale,
            top = (heightPx - crop.size * scale) / 2 - crop.y * scale,
            size = spriteSize * scale,
            scale = scale,
        )
    }
}
