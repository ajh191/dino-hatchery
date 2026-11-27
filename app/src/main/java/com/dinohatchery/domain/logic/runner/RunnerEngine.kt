package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.config.GameConfig.Runner.Size
import com.dinohatchery.core.config.GameConfig.Runner.Speed
import com.dinohatchery.domain.ability.AbilityAction
import com.dinohatchery.domain.ability.AbilityEvent
import com.dinohatchery.domain.ability.AbilityFx
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.CollisionContact
import com.dinohatchery.domain.ability.CollisionOutcome
import com.dinohatchery.domain.ability.RunnerAbilityEngine
import com.dinohatchery.domain.ability.RunnerAbilityView
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 공룡 러닝 물리·규칙 엔진 (FN-GAME-001). 순수 Kotlin.
 *
 * 한 판 = 엔진 하나. 화면은 고정 타임스텝([Physics.STEP_SECONDS])마다 [step] 을 부르고,
 * 입력은 [jump]·[releaseJump]·[pressSlide]·[releaseSlide]·[activateAbility] 로 넣는다(다음 스텝에 반영).
 * 끝나면 [isOver] 가 true 가 된다.
 *
 * - 점프(중력 적용). 착지 직전 [Physics.JUMP_BUFFER_SECONDS] 안에 누른 점프는 착지하자마자 뛴다.
 * - 슬라이딩: 누르고 있는 동안 계속 숙이고, 떼면 일어난다. 결정: 짧게 눌러도 0.6초
 *   ([Runner.SLIDE_DURATION_MILLIS])는 숙인다 → 아이가 톡 눌러도 익룡 밑을 지나갈 수 있다.
 *   공중에서 누르면 빠르게 내려와 착지하자마자 숙인다.
 * - 슬라이딩 중 점프 = 일어나서 점프. 슬라이딩 버튼을 계속 누르고 있으면 착지한 뒤 다시 숙인다.
 * - 익룡은 공룡이 뛰면 따라 오르내린다 → 점프로는 못 피하고 슬라이딩으로만 피한다(결정 D-220).
 * - 속도는 시간이 지날수록 빨라진다([Speed]).
 * - 공룡 모양은 [character](도트 프레임의 불투명 픽셀 영역): 땅에서는 RUN_A ↔ RUN_B, 공중은 JUMP, 숙이면 SLIDE 프레임으로
 *   그리고 부딪힌다. 공룡 히트박스 = 그 프레임의 가운데 80%, 장애물 히트박스 = 그림보다 [Runner.HITBOX_INSET_PERCENT]% 작게.
 *   코인은 그림보다 넓게 먹는다.
 *
 * 특수 능력(명세 12절): 이 엔진은 능력 종류를 모른다. [abilities] 에게 묻고(점프 높이·히트박스·게임 속도·코인 배율 …),
 * 충돌하면 [RunnerAbilityEngine.onCollision] 의 답(통과·부수기·보호막·부활·게임 오버)대로, 능력 버튼은
 * [AbilityAction](앞 장애물 쳐 내기·화면 정리·코인)대로 처리한다. 능력이 없으면 예전 그대로 충돌 1번 = 게임 오버.
 * 결정(D-222 → D-231): SLOW_TIME 은 판 전체를 슬로 모션으로 늦춘다(땅·장애물·속도 증가·장애물 배치 시계·공룡 점프·슬라이딩·익룡·자석).
 * 능력의 지속시간·쿨타임·연출만 실제 시간으로 흐른다. (예전처럼 월드만 늦추면 점프가 덮는 땅이 반으로 줄어 긴 공룡이 나무를 못 넘었다.)
 *
 * @param autoSpawn false 면 장애물·코인을 스스로 놓지 않는다(테스트에서 직접 놓을 때).
 * @param character 플레이 공룡 모양. 판 중간에 바꿔도 되지만(그림을 늦게 불러온 경우) 보통은 시작 전에 정해진다.
 * @param abilities 플레이 공룡의 러닝 능력. 기본은 능력 없음.
 */
class RunnerEngine(
    random: Random,
    private val autoSpawn: Boolean = true,
    character: RunnerCharacter = RunnerCharacter.Fallback,
    private val abilityEngine: RunnerAbilityEngine = RunnerAbilityEngine(),
) : RunnerWorldView {

    /** 플레이 공룡 모양. 새로 놓는 익룡 높이도 이 공룡에 맞춘다. */
    var character: RunnerCharacter = character

    /** 화면에 보이는 땅 길이(m). 장애물은 이 오른쪽 밖에서 나타난다([setViewWidth]). */
    var viewWidth: Double = Size.VIEW_WIDTH
        private set

    private val spawner = RunnerSpawner(random)

    override var elapsedSeconds: Double = 0.0
        private set
    override var realSeconds: Double = 0.0
        private set
    override var distance: Double = 0.0
        private set
    override var prevDistance: Double = 0.0
        private set
    override var speed: Double = Speed.START
        private set
    override var isOver: Boolean = false
        private set
    override var crashedObstacleId: Long? = null
        private set
    override var upcomingObstacle: ObstacleKind? = null
        private set

    /** 코인 가치를 더한 값(배율 때문에 소수일 수 있다). 보이는 코인 수는 버림. */
    private var coinValue = 0.0
    override val coinsCollected: Int get() = floor(coinValue + COIN_EPSILON).toInt()

    override val distanceMeters: Int get() = floor(distance).toInt()

    override val abilities: RunnerAbilityView get() = abilityEngine

    /** 지금 게임 속도 배율(SLOW_TIME 이면 1 보다 작다). 자동 플레이어(시뮬레이터)가 읽는다. */
    val gameSpeedScale: Double get() = abilityEngine.gameSpeedScale()

    /** 정산용: 거리 보상 배율(DISTANCE_BONUS). */
    val distanceRewardScale: Double get() = abilityEngine.distanceRewardScale()

    /** 정산용: 알(BONUS_ITEM)로 받은 골드. */
    val bonusGold: Long get() = abilityEngine.bonusGold

    private val _player = Player()
    override val player: RunnerPlayerView get() = _player

    private val _obstacles = ArrayList<Obstacle>()
    override val obstacles: List<Obstacle> get() = _obstacles

    private val _coins = ArrayList<Coin>()
    override val coins: List<Coin> get() = _coins

    private val _bonusItems = ArrayList<BonusItem>()
    override val bonusItems: List<BonusItem> get() = _bonusItems

    private val _effects = ArrayList<RunnerFx>()
    override val effects: List<RunnerFx> get() = _effects

    private val events = ArrayList<RunnerEvent>()
    private var nextId = 0L
    private var plan: SpawnPlan? = null
    private var jumpRequested = false
    private var jumpHeld = false

    /** 지난 스텝에 활공 중이었는지 — 활공을 막 시작한 순간에만 GLIDE 이벤트(바람 소리)를 낸다. */
    private var wasGliding = false
    private var slideRequested = false
    private var abilityRequested = false

    /** 계속 숙이고 있는 시간(실제 초). */
    private var slideHeldSeconds = 0.0

    // ─── 입력 ───

    /** 화면이 정한 보이는 땅 길이([RunnerViewport.viewWidthMeters]). 최소 [Size.VIEW_WIDTH]. */
    fun setViewWidth(meters: Double) {
        viewWidth = max(Size.VIEW_WIDTH, meters)
    }

    /** [점프] 버튼을 눌렀다. 누르고 있는 동안은 활공(GLIDE) 능력이 쓰인다. */
    fun jump() {
        if (isOver) return
        jumpRequested = true
        jumpHeld = true
    }

    /** [점프] 버튼에서 손을 뗐다. */
    fun releaseJump() {
        jumpHeld = false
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

    /** 능력 버튼. 쿨타임 중이면 다음 스텝에서 능력 엔진이 무시한다. 점프·슬라이딩과 따로 받는다. */
    fun activateAbility() {
        if (!isOver) abilityRequested = true
    }

    /** 일시정지: 능력의 쿨타임·지속시간도 멈춘다. */
    fun pause() = abilityEngine.pause()

    fun resume() = abilityEngine.resume()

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
        rememberPrevious()

        realSeconds += dt
        if (abilityRequested) {
            abilityRequested = false
            abilityEngine.activate()
        }
        abilityEngine.tick(dt)
        applyAbilityActions()

        val worldDt = dt * abilityEngine.gameSpeedScale()
        elapsedSeconds += worldDt
        speed = min(Speed.START + Speed.GAIN_PER_SECOND * elapsedSeconds, Speed.MAX)
        distance += speed * worldDt
        moveObstacles(worldDt, worldDt)

        updatePlayer(worldDt)
        // SAND_SHIELD·SLIDE_COIN: 계속 숙인 시간을 능력 엔진에 알린다(실제 시간, 일어나면 0부터).
        slideHeldSeconds = if (_player.isSliding) slideHeldSeconds + dt else 0.0
        abilityEngine.onSlideHeld(slideHeldSeconds)
        followPlayer(worldDt)
        advanceRunCycle(worldDt)
        if (autoSpawn) spawnIfDue()
        pullCoins(worldDt, worldDt)
        collectCoins()
        collectBonusItems()
        checkCollisions()
        forwardAbilityEvents()
        removePassed()
    }

    /** 그릴 때 보간하도록 직전 값을 남긴다. */
    private fun rememberPrevious() {
        prevDistance = distance
        _player.prevY = _player.y
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            o.prevX = o.x
            o.prevBottom = o.bottom
        }
        for (i in _coins.indices) {
            val c = _coins[i]
            c.prevCenterX = c.centerX
            c.prevCenterY = c.centerY
        }
    }

    private fun moveObstacles(dt: Double, worldDt: Double) {
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            if (o.state == ObstacleState.KNOCKED) {
                o.x += o.knockVx * dt
                o.bottom += o.knockVy * dt
            } else {
                o.x -= o.kind.ownSpeed * worldDt
            }
        }
    }

    private fun jumpVelocity(): Double = Physics.JUMP_VELOCITY * sqrt(abilityEngine.jumpHeightScale())

    private fun slideSeconds(): Double = SLIDE_SECONDS

    private fun updatePlayer(dt: Double) {
        val p = _player
        if (jumpRequested) {
            jumpRequested = false
            if (!p.isOnGround && abilityEngine.canDoubleJump()) {
                // 공중 점프(DOUBLE_JUMP): 빠른 낙하 중이었어도 다시 뛴다.
                abilityEngine.onAirJump()
                p.vy = jumpVelocity()
                p.slideQueued = false
                p.jumpBuffer = 0.0
                events += RunnerEvent.DOUBLE_JUMP
            } else {
                p.jumpBuffer = Physics.JUMP_BUFFER_SECONDS
            }
        }
        if (slideRequested) {
            slideRequested = false
            p.jumpBuffer = 0.0
            if (p.isOnGround) {
                if (p.slideLeft <= 0.0) events += RunnerEvent.SLIDE
                p.slideLeft = slideSeconds()
            } else {
                p.vy = min(p.vy, -Physics.FAST_FALL_VELOCITY)
                p.slideQueued = true
            }
        }
        if (p.jumpBuffer > 0.0 && p.isOnGround) {
            p.jumpBuffer = 0.0
            p.slideLeft = 0.0
            p.slideQueued = false
            p.vy = jumpVelocity()
            events += RunnerEvent.JUMP
        }
        p.jumpBuffer = max(0.0, p.jumpBuffer - dt)

        val airborne = !p.isOnGround
        // 활공(GLIDE): 떨어지는 중에 점프 버튼을 누르고 있으면 천천히 내려온다.
        val gliding = abilityEngine.glide(dt, wantsGlide = airborne && jumpHeld && p.vy < 0.0 && !p.slideQueued)
        if (gliding && !wasGliding) events += RunnerEvent.GLIDE
        wasGliding = gliding
        if (airborne) {
            // 반암시적 오일러: 속도를 먼저 바꾸고 그 속도로 움직인다(고정 스텝에서 안정적).
            p.vy -= Physics.GRAVITY * dt
            if (gliding) p.vy = max(p.vy, -abilityEngine.glideFallSpeed)
            p.y += p.vy * dt
            if (p.y <= 0.0) {
                p.y = 0.0
                p.vy = 0.0
                abilityEngine.onLanded()
                events += RunnerEvent.LAND
                if (p.slideQueued) {
                    p.slideQueued = false
                    p.slideLeft = slideSeconds()
                    events += RunnerEvent.SLIDE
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
            if (o.kind.flies && o.state != ObstacleState.KNOCKED) {
                o.bottom += (target - o.bottom).coerceIn(-maxMove, maxMove)
            }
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
        val secondsUntilSpawn = current.arrivalSeconds - timeToArrive - elapsedSeconds
        if (secondsUntilSpawn > 0.0) {
            // WARNING: 나오기 [RunnerAbilityEngine.warningLeadSeconds] 전부터 느낌표.
            upcomingObstacle = current.kind.takeIf {
                abilityEngine.showsObstacleWarning() && secondsUntilSpawn <= abilityEngine.warningLeadSeconds
            }
            return
        }
        upcomingObstacle = null

        val obstacle = placeObstacle(current.kind, spawnLeft)
        val next = spawner.next(current)
        plan = next
        val roomSeconds = next.arrivalSeconds - current.arrivalSeconds
        // BONUS_ITEM: 특별 아이템은 그 공룡일 때만, 장애물 뒤 코인 줄 대신 놓는다.
        val item = abilityEngine.bonusItemKind?.takeIf { abilityEngine.shouldSpawnBonusItem() }
        if (item != null && placeBonusItemAfter(item, obstacle, roomSeconds)) return
        placeCoins(current.coins, obstacle, roomSeconds)
    }

    /** 코인 줄을 놓을 수 있는 남은 땅 길이(m). 다음 장애물 앞에 [Size.COIN_ROW_CLEARANCE] 를 남긴다. */
    private fun roomAfter(roomSeconds: Double): Double = roomSeconds * speed - Size.COIN_ROW_OFFSET - Size.COIN_ROW_CLEARANCE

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
                val room = roomAfter(roomSeconds)
                val fit = if (room < 0) 0 else floor(room / Size.COIN_SPACING).toInt() + 1
                val count = min(pattern.count, fit)
                if (count < MIN_ROW_COINS) return
                val startX = obstacle.x + obstacle.kind.width + Size.COIN_ROW_OFFSET
                repeat(count) { i -> placeCoin(startX + i * Size.COIN_SPACING, Size.COIN_ROW_Y) }
            }
        }
    }

    private fun placeBonusItemAfter(kind: BonusItemKind, obstacle: Obstacle, roomSeconds: Double): Boolean {
        if (roomAfter(roomSeconds) < 0) return false
        placeBonusItem(kind, obstacle.x + obstacle.kind.width + Size.COIN_ROW_OFFSET, Size.BONUS_ITEM_Y)
        return true
    }

    /** 코인을 [amount] 개 받는다. 코인 배율(여러 개면 더한 값)을 곱한다. */
    private fun addCoins(amount: Int) {
        if (amount <= 0) return
        coinValue += amount * abilityEngine.coinMultiplier()
        events += RunnerEvent.COIN
    }

    /** 코인을 먹는 범위: 공룡 그림 둘레(SLIDE_COIN 슬라이딩 중이면 가운데 기준 N배) + REACH 면 위로 그림 높이의 N배까지. */
    private fun pickupBox(): Box {
        val boxScale = abilityEngine.coinPickupBoxScale()
        val around = player.box.expand(Size.COIN_PICKUP_MARGIN)
        val b = if (boxScale > 1.0) around.scaled(boxScale) else around
        val reach = abilityEngine.coinPickupRadiusScale()
        return if (reach > 1.0) b.copy(top = b.bottom + b.height * reach) else b
    }

    /** MAGNET: 범위 안 코인이 공룡을 따라오며 끌려온다. */
    private fun pullCoins(dt: Double, worldDt: Double) {
        val radius = abilityEngine.coinMagnetRadius()
        if (radius <= 0.0) return
        val box = player.box
        val cx = (box.left + box.right) / 2
        val cy = (box.bottom + box.top) / 2
        val pull = GameConfig.Ability.Runner.MAGNET_PULL_SPEED * dt
        for (i in _coins.indices) {
            val c = _coins[i]
            if (c.collected) continue
            val dx = cx - c.centerX
            val dy = cy - c.centerY
            val d = hypot(dx, dy)
            if (d > radius) continue
            if (d <= pull) {
                c.centerX = cx
                c.centerY = cy
            } else {
                c.centerX += speed * worldDt + dx / d * pull
                c.centerY += dy / d * pull
            }
        }
    }

    private fun collectCoins() {
        val pickup = pickupBox()
        for (i in _coins.indices) {
            val coin = _coins[i]
            if (!coin.collected && coin.box.intersects(pickup)) {
                coin.collected = true
                addCoins(1)
            }
        }
    }

    private fun collectBonusItems() {
        if (_bonusItems.isEmpty()) return
        val pickup = player.box.expand(Size.COIN_PICKUP_MARGIN)
        for (i in _bonusItems.indices) {
            val item = _bonusItems[i]
            if (!item.collected && item.box.intersects(pickup)) {
                item.collected = true
                abilityEngine.onBonusItemCollected(item.kind)
            }
        }
    }

    /** 부딪힌 장애물마다 능력 엔진에 묻고, 답대로만 처리한다. */
    private fun checkCollisions() {
        val p = _player
        val hitbox = player.hitbox
        // 직전 스텝의 히트박스 아래쪽: 위에서 내려앉았는지(STOMP) 판단한다.
        val prevBottom = hitbox.bottom - (p.y - p.prevY)
        for (i in _obstacles.indices) {
            val o = _obstacles[i]
            if (o.state != ObstacleState.ACTIVE) continue
            val obstacleBox = o.box.shrink(Runner.HITBOX_INSET_PERCENT)
            if (!obstacleBox.intersects(hitbox)) continue
            val contact = CollisionContact(
                fromAbove = p.vy < 0.0 && prevBottom >= obstacleBox.top - GameConfig.Ability.Runner.STOMP_TOLERANCE,
            )
            when (val outcome = abilityEngine.onCollision(o.kind, contact)) {
                CollisionOutcome.Ignore, CollisionOutcome.Revived -> o.state = ObstacleState.PASSED
                is CollisionOutcome.Break -> {
                    knock(o, if (outcome.bounce) RunnerEvent.STOMP else RunnerEvent.SMASH)
                    addCoins(outcome.coins)
                    if (outcome.bounce) bounce()
                }
                CollisionOutcome.ShieldUsed -> knock(o)
                CollisionOutcome.GameOver -> {
                    isOver = true
                    crashedObstacleId = o.id
                    events += RunnerEvent.CRASH
                    return
                }
            }
        }
    }

    /** 밟고 튕겨 오른다. 밟은 것도 착지로 본다(2단 점프·활공이 다시 찬다). */
    private fun bounce() {
        val p = _player
        p.vy = GameConfig.Ability.Runner.STOMP_BOUNCE_VELOCITY
        p.slideQueued = false
        abilityEngine.onLanded()
    }

    /** 장애물을 부숴(쳐 내) 앞쪽 위로 날린다. 더는 부딪히지 않는다. */
    private fun knock(o: Obstacle, event: RunnerEvent = RunnerEvent.SMASH) {
        o.state = ObstacleState.KNOCKED
        o.knockedAtSeconds = realSeconds
        o.knockVx = speed + Size.KNOCK_FORWARD_SPEED
        o.knockVy = Size.KNOCK_UP_SPEED
        addFx(AbilityFx.SMASH, o.x + o.kind.width / 2, o.bottom + o.kind.height / 2)
        events += event
    }

    /**
     * 화면 안(공룡 뒤 제외)에 있는, 아직 부딪힐 수 있는 장애물.
     * 결정(D-222): 막 나타나는 중인 장애물(화면 오른쪽 밖 [Size.OFFSCREEN_MARGIN] 안)도 넣는다 — 아이가 장애물이
     * 보이기 시작하는 순간 눌렀는데 아직 다 안 들어왔다고 능력이 헛되이 쓰이지 않게.
     */
    private fun onScreenActive(o: Obstacle): Boolean =
        o.state == ObstacleState.ACTIVE &&
            o.x + o.kind.width > player.box.left &&
            o.x <= distance + viewWidth + Size.OFFSCREEN_MARGIN

    /** 쳐 낼 장애물이 아직 없을 때 누른 "앞 장애물 쳐 내기". 다음 장애물이 나타나면 바로 쳐 낸다. */
    private var knockPending = false

    private fun applyAbilityActions() {
        if (knockPending) knockFront()
        for (action in abilityEngine.drainActions()) {
            when (action) {
                AbilityAction.KnockFrontObstacle -> {
                    knockPending = true
                    knockFront()
                }
                is AbilityAction.ClearObstacles -> {
                    for (o in _obstacles.filter(::onScreenActive)) {
                        if (action.groundOnly && o.kind.flies) continue
                        knock(o)
                        placeCoin(o.x + o.kind.width / 2, o.bottom + o.kind.height / 2)
                    }
                }
                is AbilityAction.AddCoins -> addCoins(action.amount)
            }
        }
    }

    /**
     * 가장 가까운 앞 장애물 하나를 쳐 낸다. 결정(D-222): 아무것도 없으면(장애물 사이 빈 땅) 버튼이 헛되이 쓰이지 않도록
     * 기다렸다가 다음 장애물이 나타나는 순간 쳐 낸다.
     */
    private fun knockFront() {
        val target = _obstacles.filter(::onScreenActive).minByOrNull { it.x } ?: return
        knock(target)
        knockPending = false
    }

    /** 능력 엔진의 일을 효과음 이벤트·연출로 바꾼다(능력 종류가 아니라 일의 종류로). */
    private fun forwardAbilityEvents() {
        for (event in abilityEngine.drainEvents()) {
            when (event) {
                is AbilityEvent.Activated -> {
                    events += RunnerEvent.ABILITY_USE
                    event.fx?.let(::addFxAtPlayer)
                }
                is AbilityEvent.Ended -> event.fx?.let(::addFxAtPlayer)
                AbilityEvent.Ready -> events += RunnerEvent.ABILITY_READY
                AbilityEvent.ShieldBroken -> {
                    events += RunnerEvent.SHIELD_BREAK
                    addFxAtPlayer(AbilityFx.SHIELD_BREAK)
                }
                AbilityEvent.Revived -> {
                    events += RunnerEvent.REVIVE
                    addFxAtPlayer(AbilityFx.BUBBLES)
                }
                is AbilityEvent.BonusItemCollected -> {
                    events += RunnerEvent.BONUS_ITEM
                    if (event.kind == BonusItemKind.LEAF) events += RunnerEvent.SHIELD_ON
                }
                AbilityEvent.SandShieldGained -> events += RunnerEvent.SHIELD_ON
            }
        }
    }

    private fun addFxAtPlayer(kind: AbilityFx) {
        val b = player.box
        addFx(kind, (b.left + b.right) / 2, (b.bottom + b.top) / 2)
    }

    private fun addFx(kind: AbilityFx, x: Double, y: Double) {
        _effects += RunnerFx(kind, x, y, realSeconds)
    }

    private fun removePassed() {
        val leftEdge = distance - Size.OFFSCREEN_MARGIN
        _obstacles.removeAll {
            it.x + it.kind.width < leftEdge ||
                (it.state == ObstacleState.KNOCKED && it.bottom > Size.KNOCK_REMOVE_HEIGHT)
        }
        _coins.removeAll { it.collected || it.centerX + Size.COIN_DIAMETER < leftEdge }
        _bonusItems.removeAll { it.collected || it.centerX + Size.BONUS_ITEM_SIZE < leftEdge }
        _effects.removeAll { realSeconds - it.startSeconds > Runner.EFFECT_SECONDS }
    }

    // ─── 테스트·배치용 ───

    /** [x] = 장애물 왼쪽 끝 월드 좌표. 익룡은 지금 [character] 에 맞춘 높이로 난다(결정 D-210). */
    internal fun placeObstacle(kind: ObstacleKind, x: Double): Obstacle {
        val bottom = if (kind.flies) character.pterosaurAltitude else 0.0
        return Obstacle(nextId++, kind, x, bottom).also { _obstacles += it }
    }

    internal fun placeCoin(centerX: Double, centerY: Double): Coin =
        Coin(nextId++, centerX, centerY).also { _coins += it }

    internal fun placeBonusItem(kind: BonusItemKind, centerX: Double, centerY: Double): BonusItem =
        BonusItem(nextId++, kind, centerX, centerY).also { _bonusItems += it }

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
        override val hitbox: Box
            get() = character.hitbox(pose, distance + Size.PLAYER_X, y).scaled(abilityEngine.hitboxScale())
    }

    private companion object {
        const val SLIDE_SECONDS = Runner.SLIDE_DURATION_MILLIS / 1_000.0
        const val MIN_ROW_COINS = 2
        const val RUN_FRAME_COUNT = 2.0

        /** 0.2 × 5 = 0.99999… 처럼 더한 코인 값이 정수 바로 아래로 떨어져 1개가 빠지지 않게. */
        const val COIN_EPSILON = 1e-9
    }
}
