package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.config.GameConfig.Runner.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RunnerCharacterTest {

    private val m = 1.0 / Size.SPRITE_PIXELS_PER_METER

    /** 바닥줄에 발이 닿은 36 × 36 픽셀(1m × 1m) 네모. */
    private val square = FrameRect(left = 10, top = 24, right = 45, bottom = 59)
    private val character = RunnerCharacter(
        mapOf(
            RunnerPose.RUN_A to square,
            RunnerPose.RUN_B to square.copy(top = 23),
            RunnerPose.JUMP to square.copy(bottom = 54),
            RunnerPose.SLIDE to FrameRect(left = 10, top = 42, right = 45, bottom = 59),
        ),
    )

    @Test
    fun `프레임 픽셀 영역을 월드 상자로 바꾼다 - 칸 왼쪽이 x, 바닥줄이 발 높이`() {
        val box = character.box(RunnerPose.RUN_A, x = 2.0, y = 0.5)
        assertEquals(2.0 + 10 * m, box.left, 1e-9)
        assertEquals(2.0 + 46 * m, box.right, 1e-9)
        assertEquals(0.5, box.bottom, 1e-9)
        assertEquals(0.5 + 1.0, box.top, 1e-9)

        // 점프 프레임은 발을 5픽셀 들었다.
        assertEquals(5 * m, character.box(RunnerPose.JUMP, 0.0, 0.0).bottom, 1e-9)
    }

    @Test
    fun `히트박스는 가로 세로 가운데 80퍼센트`() {
        val hit = character.hitbox(RunnerPose.RUN_A, 0.0, 0.0)
        assertEquals(0.8, hit.width, 1e-9)
        assertEquals(0.8, hit.height, 1e-9)
        assertEquals(0.1, hit.bottom, 1e-9)
        assertEquals(Runner.PLAYER_HITBOX_PERCENT / 100.0, hit.height, 1e-9)
    }

    @Test
    fun `익룡 히트박스 아래는 숙인 히트박스 위와 선 히트박스 위의 한가운데`() {
        // 숙임: 18px → 히트박스 위 = 0.9 × 0.5m = 0.45m. 섬: RUN_A(36px)가 RUN_B(37px)보다 낮다 → 0.9m.
        val expectedHitBottom = (0.45 + 0.9) / 2
        val inset = Size.PTEROSAUR_HEIGHT * Runner.HITBOX_INSET_PERCENT / 100.0
        assertEquals(expectedHitBottom - inset, character.pterosaurAltitude, 1e-9)
    }

    @Test
    fun `프레임 4개가 모두 있어야 한다`() {
        assertThrows(IllegalArgumentException::class.java) {
            RunnerCharacter(mapOf(RunnerPose.RUN_A to square))
        }
    }

    @Test
    fun `화면 폭에 맞는 가장 큰 정수 배율을 고르고 10m 이상 보인다`() {
        // 720 / 1080 / 1440px 은 딱 10m (도트 2× / 3× / 4×).
        listOf(720 to 2, 1_080 to 3, 1_440 to 4).forEach { (width, scale) ->
            val v = RunnerViewport.forWidth(width)
            assertEquals(scale, v.spriteScale)
            assertEquals(scale * 36f, v.pixelsPerMeter, 0f)
            assertEquals(10.0, v.viewWidthMeters, 1e-9)
        }
        // 그 사이 폭은 아래 배율을 써서 10m 보다 조금 더 보인다(앞을 보는 거리가 줄지 않는다).
        val between = RunnerViewport.forWidth(1_344)
        assertEquals(3, between.spriteScale)
        assertEquals(1_344 / 108.0, between.viewWidthMeters, 1e-9)
        // 아주 좁아도 1배.
        assertEquals(1, RunnerViewport.forWidth(200).spriteScale)
    }
}
