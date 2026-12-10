package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig

/** 첫 장애물 손가락 안내(R-6, D-322)가 가리킬 버튼. */
enum class ObstacleHintAction { JUMP, SLIDE }

/**
 * 첫 장애물 손가락 안내 규칙 (docs/RELEASE_CHECKLIST.md R-6, D-322). 순수 함수라 엔진 없이 테스트한다.
 *
 * - 보여 주기: 아직 공룡을 지나치지 않은 가장 가까운 장애물이 [GameConfig.Runner.Hint.LEAD_SECONDS] 안에 닿을 때,
 *   그 장애물을 피하는 버튼(땅 장애물 → 점프, 익룡 → 슬라이딩)을 가리킨다.
 * - 해냄: 부딪히지 않은 장애물(ACTIVE)이 공룡 뒤로 완전히 지나갔다. 능력으로 통과·부순 장애물(PASSED·KNOCKED)은
 *   아이가 버튼으로 피한 것이 아니라 세지 않는다.
 *   지나간 장애물은 화면 왼쪽 밖([GameConfig.Runner.Size.OFFSCREEN_MARGIN])에서 지워지므로 프레임마다 확인해야 한다.
 *   공룡 뒤 ~ 지워지는 곳은 2.5m 넘게 떨어져 있고 한 프레임(최대 0.1초)에 장애물은 1.4m 안쪽으로 움직여 놓치지 않는다.
 */
object ObstacleHintRules {

    fun hintFor(world: RunnerWorldView): ObstacleHintAction? {
        if (world.isOver) return null
        val player = world.player.box
        val next = world.obstacles
            .filter { it.state == ObstacleState.ACTIVE && it.x + it.kind.width >= player.left }
            .minByOrNull { it.x } ?: return null
        val gap = next.x - player.right
        val closingSpeed = world.speed + next.kind.ownSpeed
        if (closingSpeed <= 0.0 || gap / closingSpeed > GameConfig.Runner.Hint.LEAD_SECONDS) return null
        return if (next.kind.flies) ObstacleHintAction.SLIDE else ObstacleHintAction.JUMP
    }

    fun clearedObstacle(world: RunnerWorldView): Boolean {
        if (world.isOver) return false
        val playerLeft = world.player.box.left
        return world.obstacles.any { it.state == ObstacleState.ACTIVE && it.x + it.kind.width < playerLeft }
    }
}
