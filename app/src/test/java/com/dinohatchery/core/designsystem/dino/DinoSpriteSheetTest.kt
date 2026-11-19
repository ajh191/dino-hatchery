package com.dinohatchery.core.designsystem.dino

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 디버그 "스프라이트 시트 PNG 내보내기" ↔ 앱의 drawable-nodpi 시트 읽기 (결정 D-217). */
class DinoSpriteSheetTest {

    @Test
    fun `시트는 384 x 64`() {
        assertEquals(384, DinoSpriteSheet.WIDTH)
        assertEquals(64, DinoSpriteSheet.HEIGHT)
    }

    @Test
    fun `30종 모두 내보낸 시트를 다시 자르면 지금 그림과 픽셀까지 같다`() {
        DinoSprites.all.forEach { sprite ->
            val sheet = DinoSpriteSheet.compose(sprite)
            assertEquals(DinoSpriteSheet.WIDTH * DinoSpriteSheet.HEIGHT, sheet.size)
            DinoPose.entries.forEach { pose ->
                val expected = DinoSpriteComposer.toArgb(DinoSpriteComposer.compose(sprite, pose), sprite.palette)
                assertArrayEquals("${sprite.speciesId} $pose", expected, DinoSpriteSheet.frame(sheet, pose))
            }
        }
    }

    @Test
    fun `내보낸 시트는 완전 불투명 아니면 완전 투명 픽셀뿐이다`() {
        DinoSprites.all.forEach { sprite ->
            val alphas = DinoSpriteSheet.compose(sprite).map { it ushr 24 }.toSet()
            assertTrue("${sprite.speciesId}: $alphas", alphas.all { it == 0 || it == 0xFF })
        }
    }

    @Test
    fun `칸 순서는 IDLE_A IDLE_B RUN_A RUN_B JUMP SLIDE`() {
        assertEquals(
            listOf("IDLE_A", "IDLE_B", "RUN_A", "RUN_B", "JUMP", "SLIDE"),
            DinoPose.entries.sortedBy { it.sheetIndex }.map { it.name },
        )
        // 같은 줄의 다음 칸은 64픽셀 오른쪽.
        val sheet = IntArray(DinoSpriteSheet.WIDTH * DinoSpriteSheet.HEIGHT)
        sheet[5 * 64 + 3] = 0xFF123456.toInt() // SLIDE 칸 (3, 0)
        assertEquals(0xFF123456.toInt(), DinoSpriteSheet.frame(sheet, DinoPose.SLIDE)[3])
    }

    @Test
    fun `도구가 섞어 넣은 반투명 픽셀은 알파 128 기준으로 불투명 또는 투명이 된다`() {
        val sheet = IntArray(DinoSpriteSheet.WIDTH * DinoSpriteSheet.HEIGHT)
        sheet[0] = 0x80FF0000.toInt()
        sheet[1] = 0x7FFF0000
        val frame = DinoSpriteSheet.frame(sheet, DinoPose.IDLE_A)
        assertEquals(0xFFFF0000.toInt(), frame[0])
        assertEquals(0, frame[1])
    }

    @Test
    fun `ARGB 배열에서도 격자와 같은 불투명 영역을 찾는다`() {
        DinoSprites.all.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                val grid = DinoSpriteComposer.compose(sprite, pose)
                val argb = DinoSpriteComposer.toArgb(grid, sprite.palette)
                assertEquals(
                    "${sprite.speciesId} $pose",
                    DinoSpriteComposer.opaqueBounds(grid),
                    DinoSpriteComposer.opaqueBounds(argb, DinoSpriteSpec.SIZE),
                )
            }
        }
        assertEquals(null, DinoSpriteComposer.opaqueBounds(IntArray(64 * 64), 64))
    }
}
