package com.dinohatchery.domain.logic.runner

/**
 * 늘 같은 반응 속도로 피하는 로봇(공정성 테스트용): 다음 장애물이 공룡 그림 앞쪽 끝에
 * [BOT_JUMP_SECONDS] 안에 닿으면 점프, 익룡은 [BOT_SLIDE_SECONDS] 안에 닿으면 슬라이딩 버튼을 꾹 누른다.
 */
internal fun RunnerEngine.autoPilot() {
    val front = player.box.right
    val next = obstacles.filter { it.x + it.kind.width > player.box.left }.minByOrNull { it.x } ?: return
    val timeToReach = (next.x - front) / (speed + next.kind.ownSpeed)
    when (next.kind) {
        // 익룡이 다가오면 슬라이딩 버튼을 꾹 누르고, 다 지나갈 때까지 누르고 있다.
        ObstacleKind.PTEROSAUR -> if (timeToReach < BOT_SLIDE_SECONDS && !player.isSliding) pressSlide()
        ObstacleKind.TREE, ObstacleKind.METEOR -> {
            releaseSlide()
            if (timeToReach < BOT_JUMP_SECONDS && player.isOnGround) jump()
        }
    }
}

internal const val BOT_JUMP_SECONDS = 0.12
internal const val BOT_SLIDE_SECONDS = 0.15
