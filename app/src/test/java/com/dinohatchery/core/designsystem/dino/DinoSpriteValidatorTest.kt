package com.dinohatchery.core.designsystem.dino

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DinoSpriteValidatorTest {

    private val palette = DinoPalette(main = 0xFF8FD3E8, belly = 0xFFFFFDE8, accent1 = 0xFF5FAFCB)

    /** 64×64 빈 격자에 [block] 줄들을 (x, y) 에 찍는다. */
    private fun grid(x: Int = 10, y: Int = 10, vararg block: String): List<String> {
        val rows = Array(DinoSpriteSpec.SIZE) { CharArray(DinoSpriteSpec.SIZE) { '.' } }
        block.forEachIndexed { j, line -> line.forEachIndexed { i, c -> rows[y + j][x + i] = c } }
        return rows.map { String(it) }
    }

    private val goodBlock = arrayOf(
        "OOOO",
        "OMBO",
        "OSWO",
        "OOOO",
    )

    @Test
    fun `깨끗한 격자는 문제가 없다`() {
        assertEquals(emptyList<String>(), DinoSpriteValidator.validateFrame(grid(block = goodBlock), palette))
    }

    @Test
    fun `모든 줄이 64글자가 아니면 알려 준다`() {
        val rows = grid(block = goodBlock).toMutableList()
        rows[3] = rows[3].dropLast(1)
        val problems = DinoSpriteValidator.validateFrame(rows, palette)
        assertTrue(problems.single(), problems.single().contains("3번째 줄이 63글자"))
    }

    @Test
    fun `줄 수가 64가 아니면 알려 준다`() {
        val problems = DinoSpriteValidator.validateFrame(grid(block = goodBlock).drop(1), palette)
        assertTrue(problems.any { it.contains("줄 수가 63개") })
    }

    @Test
    fun `팔레트에 없는 문자를 찾는다`() {
        // 'C'(포인트2)는 이 팔레트에 없고, 'X' 는 규칙에 없는 문자다.
        val problems = DinoSpriteValidator.validateFrame(grid(block = arrayOf("OOOO", "OCXO", "OMMO", "OOOO")), palette)
        assertTrue(problems.toString(), problems.any { it.contains("팔레트에 없는 문자") && it.contains("C") && it.contains("X") })
    }

    @Test
    fun `볼터치를 빼고 색을 세어 제한을 넘으면 알려 준다`() {
        val full = DinoPalette(main = 0xFF8FD3E8, belly = 0xFFFFFDE8, accent1 = 0xFF5FAFCB, accent2 = 0xFF6CC0DC)
        // 8가지 문자 + 볼터치 = 볼터치 빼고 8색 → 통과.
        val eight = grid(block = arrayOf("OOOOOO", "OMSBAO", "OCWPKO", "OOOOOO"))
        assertEquals(8, DinoSpriteValidator.countColors(eight, full))
        assertEquals(emptyList<String>(), DinoSpriteValidator.validateFrame(eight, full))
        // 제한이 7색이면 걸린다 (문자 9개 규칙에서는 8색을 넘을 수 없어서, 세는 로직을 제한을 낮춰 확인한다).
        val problems = DinoSpriteValidator.validateFrame(eight, full, maxColors = 7)
        assertTrue(problems.toString(), problems.contains("색이 8개예요 (볼터치 빼고 7색 이하)"))
    }

    @Test
    fun `같은 색은 한 번만 센다`() {
        // 포인트1 과 배가 같은 색이면 외곽선·배(=포인트1) 2색이다.
        val same = DinoPalette(main = 0xFF8FD3E8, belly = 0xFF5FAFCB, accent1 = 0xFF5FAFCB)
        assertEquals(2, DinoSpriteValidator.countColors(grid(block = arrayOf("OOOO", "OBAO", "OOOO")), same))
    }

    @Test
    fun `반투명 색을 찾는다`() {
        val translucent = DinoPalette(main = 0x808FD3E8, belly = 0xFFFFFDE8)
        val problems = DinoSpriteValidator.validateFrame(grid(block = arrayOf("OOOO", "OMBO", "OOOO")), translucent)
        assertTrue(problems.toString(), problems.any { it.contains("반투명") })
    }

    @Test
    fun `혼자 떨어진 픽셀을 찾는다`() {
        val rows = grid(block = goodBlock).toMutableList()
        rows[40] = rows[40].replaceRange(40, 41, "O")
        val problems = DinoSpriteValidator.validateFrame(rows, palette)
        assertTrue(problems.toString(), problems.contains("(40, 40) 혼자 떨어진 픽셀이에요"))
    }

    @Test
    fun `대각선으로 이어진 픽셀은 고립이 아니다`() {
        val problems = DinoSpriteValidator.validateFrame(grid(block = arrayOf("O.", ".O")), palette)
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `바깥 테두리에 외곽선이 아닌 색이 있으면 알려 준다`() {
        val problems = DinoSpriteValidator.validateFrame(grid(x = 5, y = 7, block = arrayOf("OOOO", "OMMB", "OOOO")), palette)
        assertTrue(problems.toString(), problems.contains("(8, 8) 바깥 테두리인데 외곽선이 아니에요('B')"))
    }

    @Test
    fun `레이어가 칸 밖으로 나가면 알려 준다`() {
        val layer = PixelLayer(x = 62, y = 10, rows = "OOOO\nOOOO")
        val sprite = object : DinoSprite {
            override val speciesId = "test"
            override val palette = this@DinoSpriteValidatorTest.palette
            override val profileCrop = ProfileCrop(x = 0, y = 0)
            override val poses = DinoPose.entries.associateWith { listOf(LayerPlacement(DinoLayerSlot.BODY_HEAD, layer)) }
        }
        val problems = DinoSpriteValidator.validateSprite(sprite)
        assertTrue(problems.toString(), problems.any { it.contains("칸 밖으로") })
    }

    @Test
    fun `포즈가 빠지면 알려 준다`() {
        val layer = PixelLayer(x = 10, y = 10, rows = "OO\nOO")
        val sprite = object : DinoSprite {
            override val speciesId = "test"
            override val palette = this@DinoSpriteValidatorTest.palette
            override val profileCrop = ProfileCrop(x = 0, y = 0)
            override val poses = mapOf(DinoPose.IDLE_A to listOf(LayerPlacement(DinoLayerSlot.BODY_HEAD, layer)))
        }
        val problems = DinoSpriteValidator.validateSprite(sprite)
        assertEquals(DinoPose.entries.size - 1, problems.count { it.contains("포즈가 없어요") })
    }
}
