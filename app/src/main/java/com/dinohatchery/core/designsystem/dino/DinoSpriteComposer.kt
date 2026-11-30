package com.dinohatchery.core.designsystem.dino

/** 불투명 픽셀이 있는 영역 (양 끝 포함). */
data class PixelBounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left + 1
    val height: Int get() = bottom - top + 1
}

/**
 * 레이어 → 64×64 문자 격자 → ARGB 픽셀. Android 의존성이 없어 단위 테스트한다.
 * Android 비트맵 변환과 캐시는 [DinoSpriteCache].
 */
object DinoSpriteComposer {

    /** 프로필 얼굴용 IDLE_A 격자: [ProfileCrop.hiddenSlots] 칸을 빼고 겹친다(자르기는 그릴 때, [DinoSpriteLayout.placeCrop]). */
    fun composeFace(sprite: DinoSprite): List<String> =
        compose(sprite, DinoPose.IDLE_A, hiddenSlots = sprite.profileCrop.hiddenSlots)

    /**
     * [pose] 의 레이어를 칸 순서(뒤 → 앞)대로 겹쳐 64줄 × 64글자 격자를 만든다. 칸 밖으로 나간 픽셀은 버린다(검증에서 걸림).
     * [hiddenSlots] 칸의 레이어는 그리지 않는다.
     */
    fun compose(
        sprite: DinoSprite,
        pose: DinoPose,
        hiddenSlots: Set<DinoLayerSlot> = emptySet(),
    ): List<String> {
        val size = DinoSpriteSpec.SIZE
        val grid = Array(size) { CharArray(size) { DinoPixel.TRANSPARENT } }
        val placements = sprite.poses[pose].orEmpty().filterNot { it.slot in hiddenSlots }.sortedBy { it.slot.ordinal }
        for (placement in placements) {
            val layer = placement.layer
            layer.rows.forEachIndexed { row, line ->
                line.forEachIndexed { col, pixel ->
                    val x = layer.x + col + placement.dx
                    val y = layer.y + row + placement.dy
                    if (pixel != DinoPixel.TRANSPARENT && x in 0 until size && y in 0 until size) grid[y][x] = pixel
                }
            }
        }
        return grid.map { String(it) }
    }

    /** 격자 → ARGB 배열(가로줄 순서). 투명은 0. 팔레트에 없는 문자도 투명으로 둔다(검증에서 걸림). */
    fun toArgb(grid: List<String>, palette: DinoPalette): IntArray {
        val width = grid.firstOrNull()?.length ?: 0
        val pixels = IntArray(width * grid.size)
        grid.forEachIndexed { y, line ->
            line.forEachIndexed { x, pixel -> pixels[y * width + x] = palette.colorOf(pixel)?.toInt() ?: 0 }
        }
        return pixels
    }

    /** 불투명 픽셀 영역. 모두 투명이면 null. (러닝 게임 히트박스·검증에 쓴다) */
    fun opaqueBounds(grid: List<String>): PixelBounds? {
        val width = grid.firstOrNull()?.length ?: return null
        return boundsOf(width, grid.size) { x, y -> grid[y][x] != DinoPixel.TRANSPARENT }
    }

    /** ARGB 픽셀 배열(가로줄 순서)의 불투명 픽셀 영역. 알파가 0 이 아니면 불투명으로 본다. 모두 투명이면 null. */
    fun opaqueBounds(argb: IntArray, width: Int): PixelBounds? {
        if (width <= 0) return null
        return boundsOf(width, argb.size / width) { x, y -> (argb[y * width + x] ushr ALPHA_SHIFT) != 0 }
    }

    private inline fun boundsOf(width: Int, height: Int, isOpaque: (x: Int, y: Int) -> Boolean): PixelBounds? {
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (isOpaque(x, y)) {
                    left = minOf(left, x)
                    right = maxOf(right, x)
                    top = minOf(top, y)
                    bottom = maxOf(bottom, y)
                }
            }
        }
        return if (right < 0) null else PixelBounds(left, top, right, bottom)
    }

    private const val ALPHA_SHIFT = 24
}
