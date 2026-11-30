package com.dinohatchery.core.designsystem.dino

import com.dinohatchery.core.designsystem.component.PROFILE_RING_FRACTION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/** FN-SYS-005·006 프로필 얼굴: 30종의 얼굴 영역과 정수 배율 배치. */
class ProfileCropTest {

    /** 화면에 나오는 칸 크기(px): 44·64·96dp × 밀도 2.0·2.625·3.0·3.5. */
    private val cellSizes = listOf(44, 64, 96).flatMap { dp -> listOf(2.0, 2.625, 3.0, 3.5).map { (dp * it).toInt() } }

    /** 공룡 눈동자의 도트. 가장 위 눈만 본다(아르헨티노사우루스 발밑의 작은 새 눈은 뺀다). */
    private fun pupils(grid: List<String>): List<Pair<Int, Int>> {
        val all = grid.flatMapIndexed { y, row -> row.indices.filter { row[it] == DinoPixel.PUPIL }.map { it to y } }
        val top = all.minOf { it.second }
        return all.filter { it.second <= top + 1 }
    }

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
    fun `30종 모두 얼굴 영역에 눈과 주둥이 끝이 들어 있다`() {
        assertEquals(30, DinoSprites.all.size)
        DinoSprites.all.forEach { sprite ->
            val crop = sprite.profileCrop
            val xs = crop.x until crop.x + crop.size
            val ys = crop.y until crop.y + crop.size
            val grid = DinoSpriteComposer.composeFace(sprite)
            val pupils = pupils(grid)
            assertTrue(sprite.speciesId, pupils.isNotEmpty() && pupils.all { (x, y) -> x in xs && y in ys })

            // 주둥이 끝 = 눈 높이부터 8줄 안의 가장 오른쪽 도트(모든 공룡이 오른쪽을 본다).
            val eyeTop = pupils.minOf { it.second }
            val snout = (eyeTop..eyeTop + 8).maxOf { y -> grid[y].indexOfLast { it != DinoPixel.TRANSPARENT } }
            assertTrue("${sprite.speciesId} 주둥이 x=$snout", snout in xs)
        }
    }

    @Test
    fun `30종 모두 어느 크기의 둥근 칸에서도 눈이 테두리에 가려지지 않는다`() {
        DinoSprites.all.forEach { sprite ->
            val pupils = pupils(DinoSpriteComposer.composeFace(sprite))
            cellSizes.forEach { side ->
                val placement = DinoSpriteLayout.placeCrop(side, side, sprite.profileCrop)
                val visibleRadius = side / 2.0 - side * PROFILE_RING_FRACTION
                pupils.forEach { (x, y) ->
                    // 눈동자 도트의 네 모서리가 모두 테두리 안쪽에 있다.
                    for (cornerX in x..x + 1) for (cornerY in y..y + 1) {
                        val dx = placement.left + cornerX * placement.scale - side / 2.0
                        val dy = placement.top + cornerY * placement.scale - side / 2.0
                        assertTrue("${sprite.speciesId} ${side}px", hypot(dx, dy) <= visibleRadius)
                    }
                }
            }
        }
    }

    @Test
    fun `얼굴이 칸을 채운다 - 얼굴 영역의 30퍼센트 이상이 공룡이다`() {
        DinoSprites.all.forEach { sprite ->
            val crop = sprite.profileCrop
            val grid = DinoSpriteComposer.composeFace(sprite)
            val filled = (crop.y until crop.y + crop.size).sumOf { y ->
                (crop.x until crop.x + crop.size).count { x -> grid[y][x] != DinoPixel.TRANSPARENT }
            }
            val percent = filled * 100 / (crop.size * crop.size)
            assertTrue("${sprite.speciesId} $percent%", percent >= 30)
        }
    }

    @Test
    fun `테리지노사우루스는 프로필에서만 얼굴을 가리는 팔을 빼고 도감 그림은 그대로다`() {
        val sprite = DinoSprites.find("therizinosaurus")!!
        val face = DinoSpriteComposer.composeFace(sprite)
        val idle = DinoSpriteComposer.compose(sprite, DinoPose.IDLE_A)
        assertTrue(face.none { DinoPixel.ACCENT2 in it }) // 발톱
        assertTrue(idle.any { DinoPixel.ACCENT2 in it })
    }
}
