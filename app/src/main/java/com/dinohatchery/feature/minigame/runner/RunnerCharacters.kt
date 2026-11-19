package com.dinohatchery.feature.minigame.runner

import com.dinohatchery.core.designsystem.dino.DinoFrameBoundsSource
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.domain.logic.runner.FrameRect
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.domain.logic.runner.RunnerPose

/** 러닝 프레임 → 도트 스프라이트 포즈 (명세 11-2: 달리기 RUN_A/RUN_B, 점프 JUMP, 슬라이딩 SLIDE). */
fun RunnerPose.toDinoPose(): DinoPose = when (this) {
    RunnerPose.RUN_A -> DinoPose.RUN_A
    RunnerPose.RUN_B -> DinoPose.RUN_B
    RunnerPose.JUMP -> DinoPose.JUMP
    RunnerPose.SLIDE -> DinoPose.SLIDE
}

/**
 * 공룡 도트 프레임 4개의 불투명 픽셀 영역 → 러닝 공룡 모양(히트박스, 결정 D-212).
 * 그림이 없거나 한 프레임이라도 완전히 투명하면 null (엔진은 보통 크기 공룡을 쓴다).
 */
fun DinoFrameBoundsSource.runnerCharacter(speciesId: String): RunnerCharacter? {
    val frames = buildMap {
        for (pose in RunnerPose.entries) {
            val bounds = opaqueBounds(speciesId, pose.toDinoPose()) ?: return null
            put(pose, FrameRect(bounds.left, bounds.top, bounds.right, bounds.bottom))
        }
    }
    return RunnerCharacter(frames)
}
