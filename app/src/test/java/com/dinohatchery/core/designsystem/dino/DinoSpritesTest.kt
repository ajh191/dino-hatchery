package com.dinohatchery.core.designsystem.dino

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 등록된 도트 스프라이트가 명세 11-1·11-2 규칙을 지키는지 (공룡을 추가하면 자동으로 함께 검사된다). */
class DinoSpritesTest {

    private val sprites = DinoSprites.all

    private fun frame(sprite: DinoSprite, pose: DinoPose) = DinoSpriteComposer.compose(sprite, pose)
    private fun bounds(sprite: DinoSprite, pose: DinoPose) = requireNotNull(DinoSpriteComposer.opaqueBounds(frame(sprite, pose)))

    @Test
    fun `샘플 3종이 등록돼 있다`() {
        assertEquals(listOf("velociraptor", "triceratops", "brachiosaurus"), sprites.map { it.speciesId })
        assertEquals(sprites.size, sprites.map { it.speciesId }.toSet().size)
    }

    @Test
    fun `모든 공룡의 6프레임이 도트 규칙을 지킨다`() {
        val problems = sprites.flatMap { DinoSpriteValidator.validateSprite(it) }
        assertTrue(problems.take(20).joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `합친 프레임은 64줄 64글자다`() {
        sprites.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                val grid = frame(sprite, pose)
                assertEquals(DinoSpriteSpec.SIZE, grid.size)
                assertTrue(grid.all { it.length == DinoSpriteSpec.SIZE })
            }
        }
    }

    @Test
    fun `서 있거나 달리거나 숙일 때 발이 바닥줄 y=59 에 닿는다`() {
        val grounded = DinoPose.entries - DinoPose.JUMP
        sprites.forEach { sprite ->
            grounded.forEach { pose ->
                assertEquals("${sprite.speciesId} $pose", DinoSpriteSpec.BASELINE_Y, bounds(sprite, pose).bottom)
            }
        }
    }

    @Test
    fun `점프는 발이 바닥에서 떨어진다`() {
        sprites.forEach { sprite ->
            assertTrue(sprite.speciesId, bounds(sprite, DinoPose.JUMP).bottom < DinoSpriteSpec.BASELINE_Y)
        }
    }

    @Test
    fun `공룡이 칸의 약 80퍼센트를 채운다`() {
        // 긴 쪽 길이가 64 의 70~92% (45~59px).
        sprites.forEach { sprite ->
            val b = bounds(sprite, DinoPose.IDLE_A)
            val longSide = maxOf(b.width, b.height)
            assertTrue("${sprite.speciesId} 긴 쪽 $longSide", longSide in 45..59)
        }
    }

    @Test
    fun `슬라이딩 높이는 IDLE 의 약 60퍼센트다`() {
        sprites.forEach { sprite ->
            val ratio = bounds(sprite, DinoPose.SLIDE).height.toDouble() / bounds(sprite, DinoPose.IDLE_A).height
            assertTrue("${sprite.speciesId} 비율 $ratio", ratio in 0.5..0.7)
        }
    }

    @Test
    fun `애니메이션 두 프레임은 서로 다르다`() {
        sprites.forEach { sprite ->
            DinoAnimation.entries.forEach { animation ->
                val (a, b) = animation.frames.map { frame(sprite, it) }
                assertNotEquals("${sprite.speciesId} $animation", a, b)
            }
        }
    }

    @Test
    fun `실루엣만 봐도 서로 구분된다`() {
        // 불투명 영역끼리 겹치는 비율(IoU)이 낮아야 한다 → 모양이 충분히 다르다.
        val masks = sprites.associate { s -> s.speciesId to mask(frame(s, DinoPose.IDLE_A)) }
        val ids = masks.keys.toList()
        for (i in ids.indices) {
            for (j in i + 1 until ids.size) {
                val a = masks.getValue(ids[i])
                val b = masks.getValue(ids[j])
                val iou = (a intersect b).size.toDouble() / (a union b).size
                assertTrue("${ids[i]} vs ${ids[j]} IoU $iou", iou < 0.75)
            }
        }
    }

    @Test
    fun `팔레트 문자를 모두 색으로 바꿀 수 있고 투명 외에는 불투명이다`() {
        sprites.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                val pixels = DinoSpriteComposer.toArgb(frame(sprite, pose), sprite.palette)
                assertEquals(DinoSpriteSpec.SIZE * DinoSpriteSpec.SIZE, pixels.size)
                assertTrue(pixels.all { it == 0 || (it ushr 24) == 0xFF })
            }
        }
    }

    @Test
    fun `볼터치는 그리지 않는다`() {
        // 결정 D-194: 사용자 피드백으로 볼터치를 없앴다. 팔레트 규칙('K')은 남아 있지만 격자에서는 쓰지 않는다.
        sprites.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                assertTrue("${sprite.speciesId} $pose", frame(sprite, pose).none { DinoPixel.BLUSH in it })
            }
        }
    }

    private fun mask(grid: List<String>): Set<Int> = buildSet {
        grid.forEachIndexed { y, line -> line.forEachIndexed { x, c -> if (c != DinoPixel.TRANSPARENT) add(y * DinoSpriteSpec.SIZE + x) } }
    }
}
