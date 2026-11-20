package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.config.GameConfig.Runner.Size
import com.dinohatchery.core.config.GameConfig.Runner.Speed
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 공룡 러닝 물리·규칙 엔진 (FN-GAME-001). 순수 Kotlin.
 *
 * 한 판 = 엔진 하나. 화면은 고정 타임스텝([Physics.STEP_SECONDS])마다 [step] 을 부르고,
 * 입력은 [jump]·[pressSlide]·[releaseSlide] 로 넣는다(다음 스텝에 반영). 끝나면 [isOver] 가 true 가 된다.
 *
 * - 점프(중력 적용). 착지 직전 [Physics.JUMP_BUFFER_SECONDS] 안에 누른 점프는 착지하자마자 뛴다.
 * - 슬라이딩: 누르고 있는 동안 계속 숙이고, 떼면 일어난다. 결정: 짧게 눌러도 0.6초
 *   ([Runner.SLIDE_DURATION_MILLIS])는 숙인다 → 아이가 톡 눌러도 익룡 밑을 지나갈 수 있다.
 *   공중에서 누르면 빠르게 내려와 착지하자마자 숙인다.
 * - 슬라이딩 중 점프 = 일어나서 점프. 슬라이딩 버튼을 계속 누르고 있으면 착지한 뒤 다시 숙인다.
 * - 익룡은 공룡이 뛰면 따라 오르내린다 → 점프로는 못 피하고 슬라이딩으로만 피한다(결정 D-220).
 * - 속도는 시간이 지날수록 빨라지고([Speed]), 충돌 1번이면 끝난다.
 * - 공룡 모양은 [character](도트 프레임의 불투명 픽셀 영역): 땅에서는 RUN_A ↔ RUN_B, 공중은 JUMP, 숙이면 SLIDE 프레임으로
 *   그리고 부딪힌다. 공룡 히트박스 = 그 프레임의 가운데 80%, 장애물 히트박스 = 그림보다 [Runner.HITBOX_INSET_PERCENT]% 작게.
 *   코인은 그림보다 넓게 먹는다.
 *
 * @param autoSpawn false 면 장애물·코인을 스스로 놓지 않는다(테스트에서 직접 놓을 때).
 * @param character 플레이 공룡 모양. 판 중간에 바꿔도 되지만(그림을 늦게 불러온 경우) 보통은 시작 전에 정해진다.
 */
class RunnerEngine(
    random: Random,
    private val autoSpawn: Boolean = true,
    character: RunnerCharacter = RunnerCharacter.Fallback,
) : RunnerWorldView {

    /** 플레이 공룡 모양. 새로 놓는 익룡 높이도 이 공룡에 맞춘다. */
    var character: RunnerCharacter = character

    /** 화면에 보이는 땅 길이(m). 장애물은 이 오른쪽 밖에서 나타난다([setViewWidth]). */
    var viewWidth: Double = Size.VIEW_WIDTH
        private set

    private val spawner = RunnerSpawner(random)

    override var elapsedSeconds: Double = 0.0
        private set
    override var distance: Double = 0.0
        private set
    override var prevDistance: Double = 0.0
        private set
    override var speed: Double = Speed.START
        private set
    override var coinsCollected: Int = 0
        private set
    override var isOver: Boolean = false
        private set
    override var crashedObstacleId: Long? = null
        private set

    override val distanceMeters: Int get() = floor(distance).toInt()

    private val _player = Player()
    override val player: RunnerPlayerView get() = _player

    private val _obstacles = ArrayList<Obstacle>()
    override val obstacles: List<Obstacle> get() = _obstacles

    private val _coins = ArrayList<Coin>()
    override val coins: List<Coin> get() = _coins

    private val events = ArrayList<RunnerEvent>()
    private var nextId = 0L
    private var plan: SpawnPlan? = null
    private var jumpRequested = false
    private var slideRequested = false

    // ─── 입력 ───

    /** 화면이 정한 보이는 땅 길이([RunnerViewport.viewWidthMeters]). 최소 [Size.VIEW_WIDTH]. */
    fun setViewWidth(meters: Double) {
        viewWidth = max(Size.VIEW_WIDTH, meters)
    }

    fun jump() {
        if (!isOver) jumpRequested = true
    }

    /** 슬라이딩 버튼을 눌렀다. [releaseSlide] 할 때까지(최소 0.6초) 숙인다. */
    fun pressSlide() {
        if (isOver) return
        slideRequested = true
        _player.slideHeld = true
    }

    /** 슬라이딩 버튼에서 손을 뗐다. 0.6초가 안 됐으면 채운 뒤 일어난다. */
    fun releaseSlide() {
        _player.slideHeld = false
    }

    /** 그만하기: 부딪히지 않고 끝낸다. 여기까지 달린 만큼 보상을 받는다. */
    fun end() {
        isOver = true
    }

    /** 지난번 이후 일어난 일을 꺼낸다. */
    fun drainEvents(): List<RunnerEvent> {
        if (events.isEmpty()) return emptyList()
        val drained = events.toList()
        events.clear()
        return drained
    }

    // ─── 한 스텝 ───

    fun step(dt: Double) {
        if (isOver) return
        // 그릴 때 보간하도록 직전 값을 남긴다.
        prevDistance = distance
        _player.prevY = _player.y
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            o.prevX = o.x
            o.prevBottom = o.bottom
        }

        elapsedSeconds += dt
        speed = min(Speed.START + Speed.GAIN_PER_SECOND * elapsedSeconds, Speed.MAX)
        distance += speed * dt
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            o.x -= o.kind.ownSpeed * dt
        }

        updatePlayer(dt)
        followPlayer(dt)
        advanceRunCycle(dt)
        if (autoSpawn) spawnIfDue()
        collectCoins()
        checkCrash()
        removePassed()
    }

    private fun updatePlayer(dt: Double) {
        val p = _player
        if (jumpRequested) {
            jumpRequested = false
            p.jumpBuffer = Physics.JUMP_BUFFER_SECONDS
        }
        if (slideRequested) {
            slideRequested = false
            p.jumpBuffer = 0.0
            if (p.isOnGround) {
                p.slideLeft = SLIDE_SECONDS
            } else {
                p.vy = min(p.vy, -Physics.FAST_FALL_VELOCITY)
                p.slideQueued = true
            }
        }
        if (p.jumpBuffer > 0.0 && p.isOnGround) {
            p.jumpBuffer = 0.0
            p.slideLeft = 0.0
            p.slideQueued = false
            p.vy = Physics.JUMP_VELOCITY
            events += RunnerEvent.JUMP
        }
        p.jumpBuffer = max(0.0, p.jumpBuffer - dt)

        if (!p.isOnGround) {
            // 반암시적 오일러: 속도를 먼저 바꾸고 그 속도로 움직인다(고정 스텝에서 안정적).
            p.vy -= Physics.GRAVITY * dt
            p.y += p.vy * dt
            if (p.y <= 0.0) {
                p.y = 0.0
                p.vy = 0.0
                if (p.slideQueued) {
                    p.slideQueued = false
                    p.slideLeft = SLIDE_SECONDS
                }
            }
        } else if (p.slideLeft > 0.0) {
            p.slideLeft = max(0.0, p.slideLeft - dt)
        }
    }

    /**
     * 결정(D-220): 익룡은 공룡이 뛰면 따라 오르내린다 — 목표 높이 = 공룡에 맞춘 높이 + 공룡 발 높이,
     * 한 스텝에 [Size.PTEROSAUR_FOLLOW_SPEED] × dt 까지. 점프 속도보다 빨라서 점프로는 넘을 수 없고 숙여야만 지나간다.
     */
    private fun followPlayer(dt: Double) {
        val target = character.pterosaurAltitude + _player.y
        val maxMove = Size.PTEROSAUR_FOLLOW_SPEED * dt
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            if (o.kind.flies) o.bottom += (target - o.bottom).coerceIn(-maxMove, maxMove)
        }
    }

    /** 땅을 달리는 동안만 다리가 움직인다(RUN_A ↔ RUN_B). 빨라질수록 프레임 간격이 짧아진다(결정 D-211). */
    private fun advanceRunCycle(dt: Double) {
        val p = _player
        if (!p.isOnGround || p.isSliding) return
        val frameSeconds = Runner.RUN_FRAME_SECONDS * sqrt(Speed.START / speed)
        p.runCycle = (p.runCycle + dt / frameSeconds) % RUN_FRAME_COUNT
    }

    private fun spawnIfDue() {
        val current = plan ?: spawner.first().also { plan = it }
        val spawnLeft = distance + viewWidth + Size.OFFSCREEN_MARGIN
        val playerFront = character.box(RunnerPose.RUN_A, distance + Size.PLAYER_X, 0.0).right
        val timeToArrive = (spawnLeft - playerFront) / (speed + current.kind.ownSpeed)
        if (elapsedSeconds + timeToArrive < current.arrivalSeconds) return

        val obstacle = placeObstacle(current.kind, spawnLeft)
        val next = spawner.next(current)
        plan = next
        placeCoins(current.coins, obstacle, roomSeconds = next.arrivalSeconds - current.arrivalSeconds)
    }

    private fun placeCoins(pattern: CoinPattern, obstacle: Obstacle, roomSeconds: Double) {
        when (pattern) {
            CoinPattern.None -> Unit
            CoinPattern.Arc -> {
                val centerX = obstacle.x + obstacle.kind.width / 2
                placeCoin(centerX - Size.COIN_SPACING, Size.COIN_ARC_LOW_Y)
                placeCoin(centerX, Size.COIN_ARC_HIGH_Y)
                placeCoin(centerX + Size.COIN_SPACING, Size.COIN_ARC_LOW_Y)
            }
            is CoinPattern.Row -> {
                // 다음 장애물이 닿기 전에 코인 줄이 끝나도록 들어갈 만큼만 놓는다.
                val room = roomSeconds * speed - Size.COIN_ROW_OFFSET - Size.COIN_ROW_CLEARANCE
                val fit = if (room < 0) 0 else floor(room / Size.COIN_SPACING).toInt() + 1
                val count = min(pattern.count, fit)
                if (count < MIN_ROW_COINS) return
                val startX = obstacle.x + obstacle.kind.width + Size.COIN_ROW_OFFSET
                repeat(count) { i -> placeCoin(startX + i * Size.COIN_SPACING, Size.COIN_ROW_Y) }
            }
        }
    }

    private fun collectCoins() {
        val pickup = player.box.expand(Size.COIN_PICKUP_MARGIN)
        for (i in _coins.indices) {
            val coin = _coins[i]
            if (!coin.collected && coin.box.intersects(pickup)) {
                coin.collected = true
                coinsCollected++
                events += RunnerEvent.COIN
            }
        }
    }

    private fun checkCrash() {
        val hitbox = player.hitbox
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            if (o.box.shrink(Runner.HITBOX_INSET_PERCENT).intersects(hitbox)) {
                isOver = true
                crashedObstacleId = o.id
                events += RunnerEvent.CRASH
                return
            }
        }
    }

    private fun removePassed() {
        val leftEdge = distance - Size.OFFSCREEN_MARGIN
        _obstacles.removeAll { it.x + it.kind.width < leftEdge }
        _coins.removeAll { it.collected || it.centerX + Size.COIN_DIAMETER < leftEdge }
    }

    // ─── 테스트·배치용 ───

    /** [x] = 장애물 왼쪽 끝 월드 좌표. 익룡은 지금 [character] 에 맞춘 높이로 난다(결정 D-210). */
    internal fun placeObstacle(kind: ObstacleKind, x: Double): Obstacle {
        val bottom = if (kind.flies) character.pterosaurAltitude else 0.0
        return Obstacle(nextId++, kind, x, bottom).also { _obstacles += it }
    }

    internal fun placeCoin(centerX: Double, centerY: Double): Coin =
        Coin(nextId++, centerX, centerY).also { _coins += it }

    private inner class Player : RunnerPlayerView {
        override var y = 0.0
        override var prevY = 0.0
        var vy = 0.0
        /** 짧게 눌렀을 때 채워야 하는 남은 최소 슬라이딩 시간. */
        var slideLeft = 0.0
        var slideQueued = false

        /** 슬라이딩 버튼을 누르고 있다. 땅에 있는 동안 계속 숙인다. */
        var slideHeld = false
        var jumpBuffer = 0.0

        /** 달리기 프레임 진행(0 이상 2 미만): 0~1 = RUN_A, 1~2 = RUN_B. */
        var runCycle = 0.0

        override val isOnGround: Boolean get() = y <= 0.0 && vy <= 0.0
        // 공중에서는 숙이지 않는다(점프 중에 버튼을 누르고 있어도 착지한 뒤에 숙인다).
        override val isSliding: Boolean get() = isOnGround && (slideLeft > 0.0 || slideHeld)
        override val pose: RunnerPose
            get() = when {
                isSliding -> RunnerPose.SLIDE
                !isOnGround -> RunnerPose.JUMP
                runCycle < 1.0 -> RunnerPose.RUN_A
                else -> RunnerPose.RUN_B
            }
        override val box: Box get() = character.box(pose, distance + Size.PLAYER_X, y)
        override val hitbox: Box get() = character.hitbox(pose, distance + Size.PLAYER_X, y)
    }

    private companion object {
        const val SLIDE_SECONDS = Runner.SLIDE_DURATION_MILLIS / 1_000.0
        const val MIN_ROW_COINS = 2
        const val RUN_FRAME_COUNT = 2.0
    }
}
