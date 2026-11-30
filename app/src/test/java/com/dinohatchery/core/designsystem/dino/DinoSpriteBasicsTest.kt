package com.dinohatchery.core.designsystem.dino

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DinoSpriteBasicsTest {

    @Test
    fun `외곽선은 메인 색을 45퍼센트, 그림자는 20퍼센트 어둡게 한 색이다`() {
        val palette = DinoPalette(main = 0xFFB5763E, belly = 0xFFFFF0DA)
        // B5,76,3E = 181,118,62 → ×0.55 = 100(99.55),65(64.9),34(34.1) / ×0.8 = 145(144.8),94(94.4),50(49.6)
        assertEquals(0xFF644122, palette.outline)
        assertEquals(0xFF915E32, palette.shadow)
    }

    @Test
    fun `공통 색과 문자 규칙`() {
        val palette = DinoPalette(main = 0xFF8FD3E8, belly = 0xFFFFFDE8, accent1 = 0xFF5FAFCB)
        assertEquals(0xFFFFFFFF, palette.colorOf('W'))
        assertEquals(0xFF2B2B2B, palette.colorOf('P'))
        assertEquals(0xFFF7A1B5, palette.colorOf('K'))
        assertEquals(0xFF5FAFCB, palette.colorOf('A'))
        assertNull(palette.colorOf('C')) // 포인트2 없음
        assertNull(palette.colorOf('.'))
        assertNull(palette.colorOf('Z'))
    }

    @Test
    fun `레이어는 여러 줄 문자열의 들여쓰기와 빈 줄을 지운다`() {
        val layer = PixelLayer(
            x = 3,
            y = 4,
            rows = """
                .OO.
                OMMO
            """,
        )
        assertEquals(listOf(".OO.", "OMMO"), layer.rows)
        assertEquals(4, layer.width)
        assertEquals(2, layer.height)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `줄 길이가 다른 레이어는 만들 수 없다`() {
        PixelLayer(x = 0, y = 0, rows = "OOO\nOO")
    }

    @Test
    fun `레이어는 칸 순서대로 겹치고 오프셋만큼 옮겨진다`() {
        val back = PixelLayer(x = 0, y = 0, rows = "OO\nOO")
        val front = PixelLayer(x = 0, y = 0, rows = "M.")
        val sprite = object : DinoSprite {
            override val speciesId = "test"
            override val palette = DinoPalette(main = 0xFF000000, belly = 0xFF000000)
            override val profileCrop = ProfileCrop(x = 0, y = 0)

            // 앞 칸을 먼저 적어도 칸 순서(뒤 → 앞)대로 그린다.
            override val poses = mapOf(
                DinoPose.IDLE_A to listOf(
                    LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, front, dx = 1, dy = 1),
                    LayerPlacement(DinoLayerSlot.BODY_HEAD, back),
                ),
            )
        }
        val grid = DinoSpriteComposer.compose(sprite, DinoPose.IDLE_A)
        assertEquals("OO..", grid[0].take(4))
        assertEquals("OM..", grid[1].take(4))
        assertEquals(PixelBounds(0, 0, 1, 1), DinoSpriteComposer.opaqueBounds(grid))
    }

    @Test
    fun `가장 큰 정수 배율을 고르고 가운데 정렬한다`() {
        // 300×200 칸 → 200/64 = 3배(192px), 가로 (300-192)/2 = 54, 세로 (200-192)/2 = 4
        assertEquals(SpritePlacement(left = 54, top = 4, size = 192, scale = 3), DinoSpriteLayout.place(300, 200))
        assertEquals(SpritePlacement(left = 0, top = 0, size = 64, scale = 1), DinoSpriteLayout.place(64, 64))
        assertEquals(SpritePlacement(left = 0, top = 0, size = 512, scale = 8), DinoSpriteLayout.place(512, 512))
        // 127px 는 아직 1배
        assertEquals(1, DinoSpriteLayout.place(127, 127).scale)
    }

    @Test
    fun `칸이 64px 보다 작으면 칸에 맞게 줄인다`() {
        assertEquals(SpritePlacement(left = 5, top = 0, size = 40, scale = 0), DinoSpriteLayout.place(50, 40))
    }

    @Test
    fun `스프라이트 시트 칸 순서와 크기`() {
        assertEquals(
            listOf(DinoPose.IDLE_A, DinoPose.IDLE_B, DinoPose.RUN_A, DinoPose.RUN_B, DinoPose.JUMP, DinoPose.SLIDE),
            DinoPose.entries.sortedBy { it.sheetIndex },
        )
        assertEquals(384, DinoSpriteSpec.SHEET_WIDTH)
        assertEquals(64, DinoSpriteSpec.SHEET_HEIGHT)
    }
}
