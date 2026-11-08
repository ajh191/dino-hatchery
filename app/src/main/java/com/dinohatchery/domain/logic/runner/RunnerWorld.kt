package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner.Size
import com.dinohatchery.core.config.GameConfig.Runner.Spawn

/*
 * 공룡 러닝 월드 (FN-GAME-001). 순수 Kotlin 이라 Android 없이 단위 테스트한다.
 * 좌표계: x = 오른쪽(+), y = 위(+), 땅 높이 = 0, 단위 m. 카메라 x = 달린 거리.
 */

/** 월드 좌표의 상자. 충돌·코인 판정에 쓴다. */
data class Box(val left: Double, val bottom: Double, val right: Double, val top: Double) {
    val width: Double get() = right - left
    val height: Double get() = top - bottom

    /** 모서리가 딱 닿기만 한 것은 겹친 것으로 보지 않는다. */
    fun intersects(other: Box): Boolean =
        left < other.right && other.left < right && bottom < other.top && other.bottom < top

    /** 사방으로 너비·높이의 [percent]% 씩 줄인 상자 (아동 배려 히트박스). */
    fun shrink(percent: Int): Box {
        val dx = width * percent / PERCENT
        val dy = height * percent / PERCENT
        return Box(left + dx, bottom + dy, right - dx, top - dy)
    }

    fun expand(margin: Double): Box = Box(left - margin, bottom - margin, right + margin, top + margin)

    private companion object {
        const val PERCENT = 100.0
    }
}

/**
 * 장애물 종류. [bottom] = 장애물 아래쪽 높이, [ownSpeed] = 땅보다 더 빨리 다가오는 속도(m/s).
 * 운석·나무는 점프로, 익룡은 슬라이딩으로 피한다.
 */
enum class ObstacleKind(
    val width: Double,
    val height: Double,
    val bottom: Double,
    val ownSpeed: Double,
    val weight: Int,
) {
    METEOR(Size.METEOR_DIAMETER, Size.METEOR_DIAMETER, 0.0, Size.METEOR_ROLL_SPEED, Spawn.METEOR_WEIGHT),
    TREE(Size.TREE_WIDTH, Size.TREE_HEIGHT, 0.0, 0.0, Spawn.TREE_WEIGHT),
    PTEROSAUR(
        Size.PTEROSAUR_WIDTH,
        Size.PTEROSAUR_HEIGHT,
        Size.PTEROSAUR_ALTITUDE,
        Size.PTEROSAUR_FLY_SPEED,
        Spawn.PTEROSAUR_WEIGHT,
    ),
}

/** 장애물 하나. [x] = 왼쪽 끝. [prevX] = 직전 스텝 위치(그릴 때 보간용). */
class Obstacle internal constructor(val id: Long, val kind: ObstacleKind, x: Double) {
    var x: Double = x
        internal set
    var prevX: Double = x
        internal set

    val box: Box get() = Box(x, kind.bottom, x + kind.width, kind.bottom + kind.height)
}

/** 코인 하나. 땅에 대해 가만히 있다. */
class Coin internal constructor(val id: Long, val centerX: Double, val centerY: Double) {
    var collected: Boolean = false
        internal set

    val box: Box
        get() {
            val r = Size.COIN_DIAMETER / 2
            return Box(centerX - r, centerY - r, centerX + r, centerY + r)
        }
}

/** 한 스텝 동안 일어난 일. 화면이 효과음·진동으로 바꾼다. */
enum class RunnerEvent { JUMP, COIN, CRASH }

/** 그리기용 공룡 상태 (읽기 전용). */
interface RunnerPlayerView {
    /** 발 높이. 0 = 땅. */
    val y: Double
    val prevY: Double
    val isOnGround: Boolean
    val isSliding: Boolean
    val width: Double
    val height: Double
}

/**
 * 그리기용 월드 (읽기 전용). 화면은 이 값을 프레임마다 읽어 그리기만 한다.
 * 결정: 프레임마다 복사본을 만들지 않고 엔진을 그대로 읽는다(물리와 그리기가 모두 메인 스레드라 안전).
 */
interface RunnerWorldView {
    val elapsedSeconds: Double

    /** 달린 거리 = 카메라 왼쪽 끝 x. */
    val distance: Double
    val prevDistance: Double
    val speed: Double
    val player: RunnerPlayerView
    val obstacles: List<Obstacle>
    val coins: List<Coin>
    val coinsCollected: Int

    /** 점수: 달린 거리(m, 버림). */
    val distanceMeters: Int

    /** 부딪혔거나 그만해서 끝났다. */
    val isOver: Boolean

    /** 부딪힌 장애물. 그만해서 끝났으면 null. */
    val crashedObstacleId: Long?
}
