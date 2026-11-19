package com.dinohatchery.core.designsystem.dino

/**
 * 공룡 프레임의 불투명 픽셀 영역 (러닝 게임 히트박스, 명세 11-2).
 * 앱에서는 실제로 그리는 프레임 기준([DrawnDinoFrameBounds], PNG 시트가 있으면 그 그림), 단위 테스트에서는 [GridDinoFrameBounds].
 */
fun interface DinoFrameBoundsSource {
    /** 그 공룡·포즈 프레임의 불투명 픽셀 영역. 그림이 없거나 완전히 투명하면 null. */
    fun opaqueBounds(speciesId: String, pose: DinoPose): PixelBounds?
}

/** 코드 격자([DinoSprites]) 기준. PNG 시트는 보지 않는다(Android 없이 쓸 수 있다). */
object GridDinoFrameBounds : DinoFrameBoundsSource {
    override fun opaqueBounds(speciesId: String, pose: DinoPose): PixelBounds? {
        val sprite = DinoSprites.find(speciesId) ?: return null
        return DinoSpriteComposer.opaqueBounds(DinoSpriteComposer.compose(sprite, pose))
    }
}
