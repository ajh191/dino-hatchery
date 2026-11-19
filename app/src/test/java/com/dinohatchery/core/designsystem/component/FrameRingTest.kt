package com.dinohatchery.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 도트 카드 테두리의 안쪽 칸 순서 (반짝이·도는 빛 위치, 결정 D-213). */
class FrameRingTest {

    @Test
    fun `모든 칸은 안쪽 테두리 줄 위에 있고 모서리 칸은 쓰지 않는다`() {
        listOf(Triple(280, 300, 8), Triple(283, 301, 8), Triple(100, 100, 3), Triple(41, 41, 8)).forEach { (w, h, p) ->
            val ring = FrameRing(w, h, p)
            (0 until ring.count).forEach { i ->
                val (x, y) = ring.cellAt(i)
                val onTop = y == p && x in 2 * p..w - 3 * p
                val onBottom = y == h - 2 * p && x in 2 * p..w - 3 * p
                val onLeft = x == p && y in 2 * p..h - 3 * p
                val onRight = x == w - 2 * p && y in 2 * p..h - 3 * p
                assertTrue("$w×$h p=$p 칸 $i = ($x, $y)", onTop || onBottom || onLeft || onRight)
            }
        }
    }

    @Test
    fun `시계 방향으로 돌고 한 바퀴 뒤 처음으로 돌아온다`() {
        val ring = FrameRing(200, 120, 8)
        assertEquals(ring.cellAt(0), ring.cellAt(ring.count))
        assertEquals(ring.cellAt(ring.count - 1), ring.cellAt(-1))
        // 처음은 왼쪽 위에서 오른쪽으로.
        val (x0, y0) = ring.cellAt(0)
        val (x1, y1) = ring.cellAt(1)
        assertEquals(y0, y1)
        assertTrue(x1 > x0)
    }

    @Test
    fun `바깥쪽 방향은 테두리 밖을 향한다`() {
        val ring = FrameRing(200, 120, 8)
        assertEquals(0 to -8, ring.outward(0))
        val rightSide = (0 until ring.count).first { ring.cellAt(it).first == 200 - 16 && ring.cellAt(it).second > 16 }
        assertEquals(8 to 0, ring.outward(rightSide))
    }
}
