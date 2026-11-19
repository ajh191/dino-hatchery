package com.dinohatchery.core.designsystem.dino

/**
 * PNG 스프라이트 시트 배치 (명세 11-2): 가로 384 × 세로 64 = 64×64 칸 6개를 가로로,
 * 왼쪽부터 IDLE_A, IDLE_B, RUN_A, RUN_B, JUMP, SLIDE ([DinoPose.sheetIndex]). 순수 Kotlin(ARGB 정수 배열, 가로줄 순서).
 *
 * 디버그 "스프라이트 시트 PNG 내보내기" 가 [compose] 로 만들고, 앱은 drawable-nodpi 의 시트를 [frame] 으로 자른다
 * → 내보낸 PNG 를 그대로 넣으면 지금과 똑같은 그림이 된다(단위 테스트로 확인).
 */
object DinoSpriteSheet {
    val WIDTH: Int = DinoSpriteSpec.SHEET_WIDTH
    const val HEIGHT: Int = DinoSpriteSpec.SHEET_HEIGHT

    /** 반투명 픽셀은 이 알파 이상이면 불투명, 미만이면 투명으로 바꾼다(도트 규칙: 반투명 금지). */
    private const val ALPHA_THRESHOLD = 0x80
    private const val ALPHA_SHIFT = 24
    private const val OPAQUE = 0xFF shl ALPHA_SHIFT

    /** 코드 격자 스프라이트 6포즈 → 시트 한 장. */
    fun compose(sprite: DinoSprite): IntArray {
        val size = DinoSpriteSpec.SIZE
        val sheet = IntArray(WIDTH * HEIGHT)
        for (pose in DinoPose.entries) {
            val frame = DinoSpriteComposer.toArgb(DinoSpriteComposer.compose(sprite, pose), sprite.palette)
            for (y in 0 until size) {
                System.arraycopy(frame, y * size, sheet, y * WIDTH + pose.sheetIndex * size, size)
            }
        }
        return sheet
    }

    /**
     * 시트에서 [pose] 칸(64×64)을 잘라 낸다. 결정(D-187): 도구로 내보낸 PNG 에 반투명 픽셀이 섞여 있어도
     * 도트 규칙을 지키도록 알파를 0 또는 255 로 맞춘다(투명 픽셀은 색도 0).
     */
    fun frame(sheet: IntArray, pose: DinoPose): IntArray {
        require(sheet.size == WIDTH * HEIGHT) { "시트는 ${WIDTH}×$HEIGHT 이어야 해요" }
        val size = DinoSpriteSpec.SIZE
        val frame = IntArray(size * size)
        for (y in 0 until size) {
            System.arraycopy(sheet, y * WIDTH + pose.sheetIndex * size, frame, y * size, size)
        }
        for (i in frame.indices) {
            frame[i] = if ((frame[i] ushr ALPHA_SHIFT) >= ALPHA_THRESHOLD) frame[i] or OPAQUE else 0
        }
        return frame
    }
}
