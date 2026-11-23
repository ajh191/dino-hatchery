package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner.Size
import com.dinohatchery.core.config.GameConfig.Runner.Spawn
import com.dinohatchery.domain.ability.AbilityFx
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.RunnerAbilityView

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

    /** 가운데를 기준으로 너비·높이를 각각 [factor] 배로 (SMALL_BODY 능력). */
    fun scaled(factor: Double): Box {
        if (factor == 1.0) return this
        val dx = width * (1 - factor) / 2
        val dy = height * (1 - factor) / 2
        return Box(left + dx, bottom + dy, right - dx, top - dy)
    }

    private companion object {
        const val PERCENT = 100.0
    }
}

/**
 * 장애물 종류. [ownSpeed] = 땅보다 더 빨리 다가오는 속도(m/s).
 * 운석·나무는 땅 위에서 점프로, 익룡은 공중에서 슬라이딩으로 피한다([flies]).
 */
enum class ObstacleKind(
    val width: Double,
    val height: Double,
    val ownSpeed: Double,
    val weight: Int,
    val flies: Boolean = false,
) {
    METEOR(Size.METEOR_DIAMETER, Size.METEOR_DIAMETER, Size.METEOR_ROLL_SPEED, Spawn.METEOR_WEIGHT),
    TREE(Size.TREE_WIDTH, Size.TREE_HEIGHT, 0.0, Spawn.TREE_WEIGHT),
    PTEROSAUR(
        Size.PTEROSAUR_WIDTH,
        Size.PTEROSAUR_HEIGHT,
        Size.PTEROSAUR_FLY_SPEED,
        Spawn.PTEROSAUR_WEIGHT,
        flies = true,
    ),
}

/** 장애물 상태. 능력으로 통과하거나 부순 장애물은 다시 부딪히지 않는다(명세 12-6). */
enum class ObstacleState {
    /** 부딪히면 능력 엔진(RunnerAbilityEngine.onCollision)에 어떻게 할지 묻는다. */
    ACTIVE,

    /** 능력으로 그냥 통과했다(땅굴·무적·부활). 제자리에서 계속 다가오지만 부딪히지 않는다. */
    PASSED,

    /** 부서져(또는 쳐 내져) 앞쪽 위로 빙글빙글 날아간다. 화면 위로 나가면 지운다. */
    KNOCKED,
}

/**
 * 장애물 하나. [x] = 왼쪽 끝. [prevX]·[prevBottom] = 직전 스텝 위치(그릴 때 보간용).
 * [bottom] = 아래쪽 높이. 땅 장애물은 0, 익룡은 플레이 공룡에 맞춘 높이(결정 D-210)이고 공룡이 뛰면 따라 오르내린다(D-220).
 */
class Obstacle internal constructor(val id: Long, val kind: ObstacleKind, x: Double, bottom: Double = 0.0) {
    var x: Double = x
        internal set
    var prevX: Double = x
        internal set
    var bottom: Double = bottom
        internal set
    var prevBottom: Double = bottom
        internal set
    var state: ObstacleState = ObstacleState.ACTIVE
        internal set

    /** 날아가기 시작한 시각([RunnerWorldView.realSeconds]). 빙글 도는 그림에 쓴다. */
    var knockedAtSeconds: Double = 0.0
        internal set
    internal var knockVx = 0.0
    internal var knockVy = 0.0

    val box: Box get() = Box(x, bottom, x + kind.width, bottom + kind.height)
}

/** 코인 하나. 보통은 땅에 대해 가만히 있고, 자석(MAGNET)이 켜지면 공룡에게 끌려온다. */
class Coin internal constructor(val id: Long, centerX: Double, centerY: Double) {
    var centerX: Double = centerX
        internal set
    var centerY: Double = centerY
        internal set

    /** 직전 스텝 위치(자석으로 움직일 때 그릴 때 보간용). */
    var prevCenterX: Double = centerX
        internal set
    var prevCenterY: Double = centerY
        internal set
    var collected: Boolean = false
        internal set

    val box: Box
        get() {
            val r = Size.COIN_DIAMETER / 2
            return Box(centerX - r, centerY - r, centerX + r, centerY + r)
        }
}

/** 특별 아이템(BONUS_ITEM 능력을 가진 공룡일 때만 나온다): 나뭇잎 = 보호막 1개, 알 = 골드 +20. */
class BonusItem internal constructor(val id: Long, val kind: BonusItemKind, val centerX: Double, val centerY: Double) {
    var collected: Boolean = false
        internal set

    val box: Box
        get() {
            val r = Size.BONUS_ITEM_SIZE / 2
            return Box(centerX - r, centerY - r, centerX + r, centerY + r)
        }
}

/** 잠깐 보이는 능력 연출 하나. [x]·[y] = 월드 좌표(m), [startSeconds] = 시작 시각([RunnerWorldView.realSeconds]). */
class RunnerFx internal constructor(val kind: AbilityFx, val x: Double, val y: Double, val startSeconds: Double)

/** 한 스텝 동안 일어난 일. 화면이 효과음·진동으로 바꾼다. */
enum class RunnerEvent {
    JUMP,

    /** 공중에서 한 번 더 뛰었다(DOUBLE_JUMP). */
    DOUBLE_JUMP,

    /** 땅에 내려섰다. */
    LAND,

    /** 땅에서 슬라이딩을 시작했다(내려오며 예약한 슬라이딩이 땅에서 시작될 때 포함). */
    SLIDE,

    /** 활공을 시작했다(GLIDE). */
    GLIDE,
    COIN,
    CRASH,

    /** 능력 버튼을 써서 능력이 켜졌다(ability_use). */
    ABILITY_USE,

    /** 쿨타임이 끝났다(ability_ready). */
    ABILITY_READY,

    /** 보호막이 충돌을 막고 깨졌다(shield_break). */
    SHIELD_BREAK,

    /** 부활했다(revive). */
    REVIVE,

    /** 능력으로 장애물을 부쉈다. */
    SMASH,

    /** 위에서 밟아 장애물을 부쉈다(STOMP). [SMASH] 대신 온다. */
    STOMP,

    /** 보호막이 생겼다(나뭇잎 아이템). 버튼으로 켜는 보호막(TIMED_SHIELD)은 [ABILITY_USE] 로 온다. */
    SHIELD_ON,

    /** 특별 아이템을 먹었다. */
    BONUS_ITEM,
}

/** 그리기용 공룡 상태 (읽기 전용). */
interface RunnerPlayerView {
    /** 발 높이(스프라이트 바닥줄의 높이). 0 = 땅. */
    val y: Double
    val prevY: Double
    val isOnGround: Boolean
    val isSliding: Boolean

    /** 지금 그리는 프레임: 땅에서 RUN_A ↔ RUN_B, 공중 JUMP, 숙이면 SLIDE. 히트박스도 이 프레임으로 정한다. */
    val pose: RunnerPose

    /** 지금 프레임의 그림(불투명 픽셀 영역) 상자, 월드 좌표. 코인은 이 상자 둘레로 먹는다. */
    val box: Box

    /** 지금 프레임의 히트박스 = [box] 의 가운데 80% (명세 11-2), SMALL_BODY 면 더 작게. 장애물과는 이 상자로 부딪힌다. */
    val hitbox: Box
}

/**
 * 그리기용 월드 (읽기 전용). 화면은 이 값을 프레임마다 읽어 그리기만 한다.
 * 결정: 프레임마다 복사본을 만들지 않고 엔진을 그대로 읽는다(물리와 그리기가 모두 메인 스레드라 안전).
 */
interface RunnerWorldView {
    /** 게임(월드) 시간. SLOW_TIME 이 켜지면 느리게 흐른다. 속도·장애물 배치가 이 시간을 따른다. */
    val elapsedSeconds: Double

    /** 실제로 달린 시간(느려지지 않음). 능력 연출 시각에 쓴다. */
    val realSeconds: Double

    /** 달린 거리 = 카메라 왼쪽 끝 x. */
    val distance: Double
    val prevDistance: Double
    val speed: Double
    val player: RunnerPlayerView
    val obstacles: List<Obstacle>
    val coins: List<Coin>

    /** 모은 코인(코인 배율을 더한 값, 버림). 보상은 이 수 × 5골드. */
    val coinsCollected: Int

    /** 점수: 달린 거리(m, 버림). */
    val distanceMeters: Int

    /** 부딪혔거나 그만해서 끝났다. */
    val isOver: Boolean

    /** 부딪힌 장애물. 그만해서 끝났으면 null. */
    val crashedObstacleId: Long?

    /** 이 판의 능력 상태(버튼 쿨타임, 보호막·부활 수, 켜진 능력). */
    val abilities: RunnerAbilityView

    /** 특별 아이템(BONUS_ITEM 공룡일 때만). */
    val bonusItems: List<BonusItem>

    /** 지금 보이는 능력 연출. */
    val effects: List<RunnerFx>

    /** WARNING 능력: 곧(1초 안에) 화면에 나올 장애물 종류. 없거나 능력이 없으면 null. */
    val upcomingObstacle: ObstacleKind?
}
