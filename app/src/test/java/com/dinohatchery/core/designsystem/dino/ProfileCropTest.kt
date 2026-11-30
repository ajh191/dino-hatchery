package com.dinohatchery.core.designsystem.dino

import com.dinohatchery.core.config.GameConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SYS-005 프로필 얼굴: 얼굴 영역과 정수 배율 배치. */
class ProfileCropTest {

    @Test
    fun `얼굴 영역이 칸에 다 들어오는 가장 큰 정수 배율로 가운데에 놓는다`() {
        val crop = ProfileCrop(x = 32, y = 12, size = 28)

        // 132px(44dp × 3.0) / 28 = 4배, 얼굴 112px → 왼쪽·위 여백 10px. 프레임은 얼굴 자리만큼 왼쪽·위로 당긴다.
        assertEquals(
            SpritePlacement(left = 10 - 32 * 4, top = 10 - 12 * 4, size = 64 * 4, scale = 4),
            DinoSpriteLayout.placeCrop(132, 132, crop),
        )
        // 88px(44dp × 2.0) / 28 = 3배, 얼굴 84px → 여백 2px.
        assertEquals(
            SpritePlacement(left = 2 - 32 * 3, top = 2 - 12 * 3, size = 64 * 3, scale = 3),
            DinoSpriteLayout.placeCrop(88, 88, crop),
        )
    }

    @Test
    fun `모든 화면 밀도에서 얼굴 영역이 칸 밖으로 나가지 않는다`() {
        val crop = ProfileCrop(x = 32, y = 12, size = 28)
        for (side in 28..300) {
            val placement = DinoSpriteLayout.placeCrop(side, side, crop)
            val left = placement.left + crop.x * placement.scale
            val top = placement.top + crop.y * placement.scale
            val length = crop.size * placement.scale
            assertTrue("side=$side", left >= 0 && top >= 0 && left + length <= side && top + length <= side)
        }
    }

    @Test
    fun `아주 작은 칸에서도 1배보다 작게 줄이지 않는다`() {
        assertEquals(1, DinoSpriteLayout.placeCrop(10, 10, ProfileCrop(x = 0, y = 0, size = 28)).scale)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `프레임 밖으로 나가는 얼굴 영역은 만들 수 없다`() {
        ProfileCrop(x = 40, y = 0, size = 28)
    }

    @Test
    fun `기본 캐릭터의 얼굴 영역에 눈과 주둥이 끝이 모두 들어 있다`() {
        val sprite = DinoSprites.find(GameConfig.Character.DEFAULT_SPECIES_ID)!!
        val crop = sprite.profileCrop
        assertNotNull(crop)
        val grid = DinoSpriteComposer.compose(sprite, DinoPose.IDLE_A)
        val xs = crop!!.x until crop.x + crop.size
        val ys = crop.y until crop.y + crop.size

        // 눈동자는 하나도 빠짐없이 얼굴 영역 안에 있다.
        val pupils = grid.indices.flatMap { y -> grid[y].indices.filter { grid[y][it] == 'P' }.map { it to y } }
        assertTrue(pupils.isNotEmpty())
        assertTrue(pupils.all { (x, y) -> x in xs && y in ys })
        // 가장 오른쪽 도트(주둥이 끝)와 가장 위 도트(머리 깃털)도 영역 안이다.
        val rightmost = grid.indices.maxOf { y -> grid[y].indexOfLast { it != '.' } }
        assertTrue(rightmost in xs)
        assertTrue(grid.indexOfFirst { row -> row.any { it != '.' } } in ys)
    }
}
