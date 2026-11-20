package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.config.GameConfig.Runner.Size
import kotlin.math.min

/** 러닝 게임에서 쓰는 공룡 프레임 4개 (도트 스프라이트 6포즈 중, 명세 11-2). */
enum class RunnerPose { RUN_A, RUN_B, JUMP, SLIDE }

/**
 * 스프라이트 프레임 한 장에서 불투명 픽셀이 있는 영역. 스프라이트 픽셀 좌표(왼쪽 위 = 0,0, 아래로 +), 양 끝 포함.
 * 결정: 도메인이 그림(Android·디자인 시스템)을 몰라도 되게 숫자 네 개만 받는다.
 */
data class FrameRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    init {
        require(left <= right && top <= bottom) { "빈 영역이에요: $this" }
    }
}

/**
 * 플레이 공룡의 모양 (FN-GAME-001, 명세 11-2 "러닝 게임 히트박스"). 순수 Kotlin.
 *
 * - 포즈마다 프레임의 불투명 픽셀 영역을 월드 상자(m)로 바꾼다: 도트 [Size.SPRITE_PIXELS_PER_METER] 픽셀 = 1m,
 *   스프라이트 칸 왼쪽 = 공룡 x, 스프라이트 바닥줄([Size.SPRITE_FOOT_LINE]) = 발 높이 y.
 * - 히트박스 = 그 상자의 가운데 [Runner.PLAYER_HITBOX_PERCENT]% (아동 배려).
 * - 결정(D-212): 지금 그리고 있는 프레임으로 판정한다 → 숙이면 낮아지고, 뛰면 다리를 모은 모양이 된다(보이는 대로 부딪힌다).
 */
class RunnerCharacter(frames: Map<RunnerPose, FrameRect>) {

    private val frames: Map<RunnerPose, FrameRect> = frames.toMap()

    init {
        require(RunnerPose.entries.all { it in frames }) { "러닝 프레임 4개가 모두 있어야 해요: ${frames.keys}" }
    }

    fun frame(pose: RunnerPose): FrameRect = frames.getValue(pose)

    /** [pose] 그림 상자. [x] = 스프라이트 칸 왼쪽, [y] = 발 높이(바닥줄). */
    fun box(pose: RunnerPose, x: Double, y: Double): Box {
        val f = frame(pose)
        return Box(
            left = x + f.left * METERS_PER_PIXEL,
            bottom = y + (Size.SPRITE_FOOT_LINE - (f.bottom + 1)) * METERS_PER_PIXEL,
            right = x + (f.right + 1) * METERS_PER_PIXEL,
            top = y + (Size.SPRITE_FOOT_LINE - f.top) * METERS_PER_PIXEL,
        )
    }

    /** [pose] 히트박스: 그림 상자의 가운데 80%. */
    fun hitbox(pose: RunnerPose, x: Double, y: Double): Box = box(pose, x, y).shrink(HITBOX_INSET_PERCENT)

    /**
     * 익룡이 나는 높이(익룡 그림 아래쪽, m). 결정(D-210): 숙인 히트박스 위와 서 있는(두 달리기 프레임 중 낮은 쪽)
     * 히트박스 위의 한가운데에 익룡 히트박스 아래가 오게 한다 → 숙이면 그 절반만큼 여유 있게 지나가고,
     * 서 있으면 그 절반만큼 확실히 부딪힌다. 공룡 키와 상관없이 30종 모두 같은 규칙이다.
     * 공룡이 뛰면 익룡이 이 높이 + 공룡 발 높이로 따라온다(D-220, RunnerEngine) → 점프로는 넘을 수 없다.
     */
    val pterosaurAltitude: Double = run {
        val slideTop = hitbox(RunnerPose.SLIDE, 0.0, 0.0).top
        val standTop = min(hitbox(RunnerPose.RUN_A, 0.0, 0.0).top, hitbox(RunnerPose.RUN_B, 0.0, 0.0).top)
        val pterosaurHitboxBottom = (slideTop + standTop) / 2
        val inset = Size.PTEROSAUR_HEIGHT * Runner.HITBOX_INSET_PERCENT / PERCENT
        (pterosaurHitboxBottom - inset).coerceAtLeast(0.0)
    }

    companion object {
        const val METERS_PER_PIXEL: Double = 1.0 / Size.SPRITE_PIXELS_PER_METER
        private const val PERCENT = 100.0
        private const val HITBOX_INSET_PERCENT = (100 - Runner.PLAYER_HITBOX_PERCENT) / 2

        /**
         * 그림을 아직 못 불러왔을 때 쓰는 보통 두 발 공룡 크기(약 1.1m × 1.2m, 숙이면 약 1.3m × 0.6m).
         * 화면은 이때 공룡을 그리지 않으므로 실제로는 거의 쓰이지 않는다.
         */
        val Fallback = RunnerCharacter(
            mapOf(
                RunnerPose.RUN_A to FrameRect(left = 10, top = 17, right = 50, bottom = 59),
                RunnerPose.RUN_B to FrameRect(left = 10, top = 16, right = 50, bottom = 59),
                RunnerPose.JUMP to FrameRect(left = 10, top = 17, right = 50, bottom = 54),
                RunnerPose.SLIDE to FrameRect(left = 8, top = 38, right = 54, bottom = 59),
            ),
        )
    }
}
