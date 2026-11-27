package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig.Ability.Runner as Cfg
import com.dinohatchery.domain.logic.runner.ObstacleKind
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** 충돌 순간의 공룡 상태. 위치 계산(위에서 밟았는지 등)은 러닝 엔진이 해서 넘긴다. */
data class CollisionContact(
    /** 떨어지면서 장애물 위에 내려앉았다(STOMP). */
    val fromAbove: Boolean = false,
)

/** [RunnerAbilityEngine.onCollision] 의 답. 러닝 엔진은 능력 종류를 모른 채 이 답대로만 처리한다. */
sealed interface CollisionOutcome {
    /** 그냥 통과한다(땅굴, 부활 직후 무적). 그 장애물과는 다시 부딪히지 않는다. */
    data object Ignore : CollisionOutcome

    /** 장애물이 부서져 날아가고 코인을 받는다. [bounce] 면 공룡이 튕겨 오른다(STOMP). */
    data class Break(val coins: Int, val bounce: Boolean = false) : CollisionOutcome

    /** 보호막이 막았다. 장애물은 날아간다. */
    data object ShieldUsed : CollisionOutcome

    /** 부활: 이번 충돌을 무시하고 잠깐 무적. 장애물은 그냥 통과한다. */
    data object Revived : CollisionOutcome

    data object GameOver : CollisionOutcome
}

/** 능력이 월드에 시키는 일. 러닝 엔진은 능력 종류가 아니라 이 명령 종류로만 처리한다. */
sealed interface AbilityAction {
    /** 바로 앞(화면 안) 장애물 1개를 쳐서 날린다. */
    data object KnockFrontObstacle : AbilityAction

    /** 화면 안의 장애물을 날려 보내고 하나마다 그 자리에 코인을 놓는다. [groundOnly] 면 땅 장애물만. */
    data class ClearObstacles(val groundOnly: Boolean) : AbilityAction

    /** 코인을 바로 준다(코인 배율 적용). */
    data class AddCoins(val amount: Int) : AbilityAction
}

/** 공룡 둘레에 잠깐 보이는 도트 연출 (명세 12-2). 그리는 쪽이 모양을 정한다. */
enum class AbilityFx {
    /** 포효: 퍼지는 고리 픽셀. */
    ROAR,

    /** 땅굴: 튀는 흙 픽셀. */
    DIRT,

    /** 거품(부활): 동그란 물방울 픽셀. */
    BUBBLES,

    /** 보호막이 깨짐: 흩어지는 테두리 조각. */
    SHIELD_BREAK,

    /** 장애물이 부서짐: 반짝 별. */
    SMASH,
}

/** 능력에서 일어난 일. 러닝 엔진이 효과음·연출로 바꾼다. */
sealed interface AbilityEvent {
    data class Activated(val type: RunnerAbilityType, val fx: AbilityFx?) : AbilityEvent
    data class Ended(val type: RunnerAbilityType, val fx: AbilityFx?) : AbilityEvent

    /** 쿨타임이 끝나 다시 쓸 수 있다(반짝 + ability_ready). */
    data object Ready : AbilityEvent
    data object ShieldBroken : AbilityEvent
    data object Revived : AbilityEvent
    data class BonusItemCollected(val kind: BonusItemKind) : AbilityEvent

    /** 오래 슬라이딩해서 모래 보호막이 생겼다(SAND_SHIELD). */
    data object SandShieldGained : AbilityEvent
}

/** 화면(HUD·그리기)이 읽는 능력 상태. */
interface RunnerAbilityView {
    /** 능력 버튼으로 쓰는 액티브 능력. 패시브만 있으면 null. */
    val activeType: RunnerAbilityType?
    val passiveTypes: List<RunnerAbilityType>

    /** 남은 보호막 수(START_SHIELD·나뭇잎·모래 보호막). */
    val shields: Int

    /** 남은 부활 수. */
    val revives: Int

    /** 버튼을 누르면 바로 쓸 수 있다. */
    val isReady: Boolean

    /** 쿨타임 진행(0 = 방금 씀 → 1 = 다 참). 액티브가 없으면 1. 버튼 둘레 표시에 쓴다. */
    val cooldownProgress: Double

    /** 지금 켜져 있는 지속형 액티브(돌진·자석·느리게·땅굴·보호막). 없으면 null. */
    val runningType: RunnerAbilityType?

    /** 켜져 있는 액티브의 남은 시간 비율(1 → 0). */
    val runningProgress: Double

    /** 부활 직후 무적(깜빡임). */
    val isInvincible: Boolean

    /** 지금 활공 중(날개를 편 그림). */
    val isGliding: Boolean

    /** 일시정지 중이면 시간이 흐르지 않는다. */
    val isPaused: Boolean
}

/**
 * 러닝 능력 엔진 (명세 12-3·12-6). 순수 Kotlin, Android 의존성 없음.
 *
 * 한 판 = 엔진 하나. 능력 상태(쿨타임·지속시간·보호막 수·부활 수·활공 시간)를 들고 있고,
 * 러닝 게임 루프가 묻는 질문에 답한다 — 게임 루프에는 능력별 if 문이 없다.
 * - 시간은 [tick] 으로만 흐른다(게임 루프의 실제 시간, SLOW_TIME 으로 느려지지 않음). [pause] 중에는 멈춘다.
 * - 코인 배율이 여러 개면 곱하지 않고 더한다(+20% 와 2배 → 2.2배, 명세 12-3).
 * - 결정(D-221): 쿨타임은 버튼을 누른 순간부터 센다(지속시간 포함). 판을 시작할 때는 바로 쓸 수 있다.
 * - 결정(D-221): 충돌 판정 순서 = 공룡에게 가장 좋은 쪽부터: 땅굴(통과) → 돌진(부숨) → 부활 무적
 *   → 밟기 → 특정 장애물 무시 → 시간 보호막 → 보호막 개수 → 부활 → 게임 오버. 보호막·부활은 다른 방법이 없을 때만 쓴다.
 * - 결정(D-281): 모래 보호막(SAND_SHIELD)은 보통 보호막보다 먼저 깨진다(다시 생기는 보호막이라 아낄 이유가 없다).
 *   다시 생기기까지 15초는 깨진 순간부터 센다.
 */
class RunnerAbilityEngine(
    abilities: List<RunnerAbility> = emptyList(),
    private val random: Random = Random.Default,
) : RunnerAbilityView {

    val abilities: List<RunnerAbility> = abilities.toList()
    private val byType: Map<RunnerAbilityType, RunnerAbility> = this.abilities.associateBy { it.type }
    private val active: RunnerAbility? = this.abilities.firstOrNull { it.type.isActive }

    init {
        require(byType.size == this.abilities.size) { "같은 능력이 두 번 있어요: ${this.abilities.map { it.type }}" }
        require(this.abilities.count { it.type.isActive } <= 1) { "액티브 능력은 하나만 가질 수 있어요" }
    }

    override val activeType: RunnerAbilityType? get() = active?.type
    override val passiveTypes: List<RunnerAbilityType> = this.abilities.filterNot { it.type.isActive }.map { it.type }

    /** START_SHIELD·나뭇잎 보호막. */
    private var baseShields: Int = min(byType[RunnerAbilityType.START_SHIELD]?.count ?: 0, Cfg.MAX_SHIELDS)

    /** SAND_SHIELD 로 생긴 모래 보호막(최대 [Cfg.SAND_SHIELD_MAX]). */
    private var sandShields: Int = 0

    /** 모래 보호막이 다시 생길 수 있기까지 남은 시간. */
    private var sandRechargeLeft = 0.0

    /** 지금 슬라이딩 중인지([onSlideHeld] 로 받는다). SLIDE_COIN 이 쓴다. */
    private var sliding = false

    override val shields: Int get() = baseShields + sandShields
    override var revives: Int = byType[RunnerAbilityType.REVIVE]?.count ?: 0
        private set
    override var isPaused: Boolean = false
        private set
    override var isGliding: Boolean = false
        private set

    /** 알(BONUS_ITEM)로 받은 골드. 정산 때 그대로 더한다. */
    var bonusGold: Long = 0
        private set

    private var cooldownLeft = 0.0
    private var runningLeft = 0.0
    private var invincibleLeft = 0.0
    private var airJumpsLeft = byType[RunnerAbilityType.DOUBLE_JUMP]?.count ?: 0
    private var glideLeft = byType[RunnerAbilityType.GLIDE]?.durationSeconds ?: 0.0

    private val events = ArrayList<AbilityEvent>()
    private val actions = ArrayList<AbilityAction>()

    override val isReady: Boolean get() = active != null && cooldownLeft <= 0.0 && runningLeft <= 0.0

    override val cooldownProgress: Double
        get() {
            val total = active?.cooldownSeconds ?: return 1.0
            if (total <= 0.0) return 1.0
            return (1.0 - cooldownLeft / total).coerceIn(0.0, 1.0)
        }

    override val runningType: RunnerAbilityType? get() = if (runningLeft > 0.0) active?.type else null

    override val runningProgress: Double
        get() {
            val total = active?.durationSeconds ?: return 0.0
            if (runningLeft <= 0.0 || total <= 0.0) return 0.0
            return (runningLeft / total).coerceIn(0.0, 1.0)
        }

    override val isInvincible: Boolean get() = invincibleLeft > 0.0

    private fun has(type: RunnerAbilityType) = type in byType

    private fun isRunning(type: RunnerAbilityType) = runningType == type

    // ─── 게임 루프가 묻는 질문 ───

    /** 코인 하나의 가치. 배율은 더해서 계산한다: COIN_BONUS +N% + 돌진 중 코인 배율 + 슬라이딩 중 코인 배율. */
    fun coinMultiplier(): Double {
        var bonus = 0.0
        byType[RunnerAbilityType.COIN_BONUS]?.let { bonus += it.percent / PERCENT }
        if (isRunning(RunnerAbilityType.CHARGE)) bonus += active!!.coinMultiplier - 1.0
        if (sliding) byType[RunnerAbilityType.SLIDE_COIN]?.let { bonus += it.coinMultiplier - 1.0 }
        return 1.0 + bonus
    }

    /** 점프 최고 높이 배율(HIGH_JUMP). */
    fun jumpHeightScale(): Double = 1.0 + (byType[RunnerAbilityType.HIGH_JUMP]?.percent ?: 0) / PERCENT

    /** 공중에서 한 번 더 뛸 수 있다(DOUBLE_JUMP, 착지하면 다시 채워진다). */
    fun canDoubleJump(): Boolean = airJumpsLeft > 0

    /** 공중에서 뛰었다. */
    fun onAirJump() {
        if (airJumpsLeft > 0) airJumpsLeft--
    }

    /** 땅(또는 밟은 장애물)에 내려앉았다 → 2단 점프·활공 시간이 다시 찬다. */
    fun onLanded() {
        airJumpsLeft = byType[RunnerAbilityType.DOUBLE_JUMP]?.count ?: 0
        glideLeft = byType[RunnerAbilityType.GLIDE]?.durationSeconds ?: 0.0
        isGliding = false
    }

    /**
     * 활공(GLIDE): 공룡이 [wantsGlide](점프 중 떨어지면서 버튼을 누르고 있음) 이면 활공 시간을 [dt] 만큼 쓰고 true.
     * true 인 동안 게임 루프는 낙하 속도를 [glideFallSpeed] 로 묶는다.
     */
    fun glide(dt: Double, wantsGlide: Boolean): Boolean {
        isGliding = !isPaused && wantsGlide && glideLeft > 0.0
        if (isGliding) glideLeft = max(0.0, glideLeft - dt)
        return isGliding
    }

    val glideFallSpeed: Double get() = Cfg.GLIDE_FALL_SPEED

    /** 공룡 히트박스 배율(SMALL_BODY: 가운데 기준으로 가로·세로 각각 줄인다). */
    fun hitboxScale(): Double = 1.0 - (byType[RunnerAbilityType.SMALL_BODY]?.percent ?: 0) / PERCENT

    /** 게임(월드) 속도 배율(SLOW_TIME 이 켜져 있는 동안 늦춘다). 공룡의 점프·슬라이딩에는 쓰지 않는다. */
    fun gameSpeedScale(): Double =
        if (isRunning(RunnerAbilityType.SLOW_TIME)) active!!.speedPercent / PERCENT else 1.0

    /** 공중 코인을 먹는 범위 배율(REACH: 그림 높이의 N배까지 위로 닿는다). */
    fun coinPickupRadiusScale(): Double = byType[RunnerAbilityType.REACH]?.multiplier ?: 1.0

    /** 코인을 끌어당기는 범위(m). MAGNET 이 꺼져 있으면 0. */
    fun coinMagnetRadius(): Double = if (isRunning(RunnerAbilityType.MAGNET)) Cfg.MAGNET_RADIUS else 0.0

    /** 거리 보상 배율(DISTANCE_BONUS). */
    fun distanceRewardScale(): Double = byType[RunnerAbilityType.DISTANCE_BONUS]?.multiplier ?: 1.0

    /** 코인 줍는 상자 배율(SLIDE_COIN: 슬라이딩하는 동안 가운데 기준으로 가로·세로 N배). */
    fun coinPickupBoxScale(): Double =
        if (sliding) byType[RunnerAbilityType.SLIDE_COIN]?.multiplier ?: 1.0 else 1.0

    /**
     * 게임 루프가 스텝마다 알려 준다: 지금까지 [seconds] 초 동안 계속 슬라이딩 중(숙이지 않았으면 0).
     * SAND_SHIELD: [Cfg.SAND_SHIELD_SLIDE_SECONDS] 를 넘으면 모래 보호막 1개(최대 [Cfg.SAND_SHIELD_MAX], 깨진 뒤 15초 지나야 다시).
     */
    fun onSlideHeld(seconds: Double) {
        if (isPaused) return
        sliding = seconds > 0.0
        if (!has(RunnerAbilityType.SAND_SHIELD)) return
        if (seconds > Cfg.SAND_SHIELD_SLIDE_SECONDS && sandShields < Cfg.SAND_SHIELD_MAX && sandRechargeLeft <= 0.0) {
            sandShields++
            events += AbilityEvent.SandShieldGained
        }
    }

    /** 다음 장애물이 나오기 전에 느낌표로 알려 준다(WARNING). */
    fun showsObstacleWarning(): Boolean = has(RunnerAbilityType.WARNING)

    val warningLeadSeconds: Double get() = Cfg.WARNING_LEAD_SECONDS

    /** 이 공룡에게 나오는 특별 아이템(BONUS_ITEM). 없으면 null → 아이템이 나오지 않는다. */
    val bonusItemKind: BonusItemKind? get() = byType[RunnerAbilityType.BONUS_ITEM]?.params?.item

    /** 장애물이 하나 나올 때 묻는다: 이번에 특별 아이템도 놓을까? (BONUS_ITEM 이 없으면 늘 false) */
    fun shouldSpawnBonusItem(): Boolean =
        bonusItemKind != null && random.nextInt(PERCENT_INT) < Cfg.BONUS_ITEM_CHANCE_PERCENT

    /** 특별 아이템을 먹었다: 나뭇잎 = 보호막 +1(최대 [Cfg.MAX_SHIELDS]), 알 = 골드 +20. */
    fun onBonusItemCollected(kind: BonusItemKind) {
        when (kind) {
            BonusItemKind.LEAF -> baseShields = min(Cfg.MAX_SHIELDS, baseShields + Cfg.BONUS_LEAF_SHIELDS)
            BonusItemKind.EGG -> bonusGold += Cfg.BONUS_EGG_GOLD
        }
        events += AbilityEvent.BonusItemCollected(kind)
    }

    /** 장애물과 부딪혔다. 답에 따라 게임 루프가 통과·부수기·보호막·부활·게임 오버를 처리한다. */
    fun onCollision(obstacle: ObstacleKind, contact: CollisionContact = CollisionContact()): CollisionOutcome = when {
        isRunning(RunnerAbilityType.DIG) -> CollisionOutcome.Ignore
        isRunning(RunnerAbilityType.CHARGE) -> CollisionOutcome.Break(Cfg.CHARGE_COINS)
        isInvincible -> CollisionOutcome.Ignore
        has(RunnerAbilityType.STOMP) && contact.fromAbove -> CollisionOutcome.Break(Cfg.STOMP_COINS, bounce = true)
        byType[RunnerAbilityType.IGNORE_OBSTACLE]?.params?.obstacle == obstacle ->
            CollisionOutcome.Break(Cfg.IGNORE_OBSTACLE_COINS)
        isRunning(RunnerAbilityType.TIMED_SHIELD) -> CollisionOutcome.ShieldUsed
        sandShields > 0 -> {
            sandShields--
            sandRechargeLeft = Cfg.SAND_SHIELD_RECHARGE_SECONDS
            events += AbilityEvent.ShieldBroken
            CollisionOutcome.ShieldUsed
        }
        baseShields > 0 -> {
            baseShields--
            events += AbilityEvent.ShieldBroken
            CollisionOutcome.ShieldUsed
        }
        revives > 0 -> {
            revives--
            invincibleLeft = Cfg.REVIVE_INVINCIBLE_SECONDS
            events += AbilityEvent.Revived
            CollisionOutcome.Revived
        }
        else -> CollisionOutcome.GameOver
    }

    /**
     * 능력 버튼. 액티브가 없거나, 쿨타임·지속시간 중이거나, 일시정지 중이면 무시하고 false.
     * 순간 능력(SMASH_FRONT·CLEAR_SCREEN)은 [drainActions] 로 월드에 할 일을 남긴다.
     */
    fun activate(): Boolean {
        val ability = active ?: return false
        if (isPaused || !isReady) return false
        cooldownLeft = ability.cooldownSeconds
        if (ability.type.hasDuration) runningLeft = ability.durationSeconds
        when (ability.type) {
            RunnerAbilityType.SMASH_FRONT -> actions += AbilityAction.KnockFrontObstacle
            RunnerAbilityType.CLEAR_SCREEN ->
                actions += AbilityAction.ClearObstacles(groundOnly = ability.target == ClearTarget.GROUND)
            else -> Unit
        }
        events += AbilityEvent.Activated(ability.type, startFx(ability.type))
        return true
    }

    /** 시간이 [dt] 초 흘렀다(게임 루프 한 스텝). 일시정지 중이면 아무것도 바뀌지 않는다. */
    fun tick(dt: Double) {
        if (isPaused || dt <= 0.0) return
        if (runningLeft > 0.0) {
            runningLeft -= dt
            if (runningLeft <= 0.0) {
                runningLeft = 0.0
                val type = active!!.type
                if (type == RunnerAbilityType.DIG) actions += AbilityAction.AddCoins(Cfg.DIG_TREASURE_COINS)
                events += AbilityEvent.Ended(type, endFx(type))
            }
        }
        if (cooldownLeft > 0.0) {
            cooldownLeft -= dt
            if (cooldownLeft <= 0.0) {
                cooldownLeft = 0.0
                events += AbilityEvent.Ready
            }
        }
        invincibleLeft = max(0.0, invincibleLeft - dt)
        sandRechargeLeft = max(0.0, sandRechargeLeft - dt)
    }

    /** 앱이 백그라운드로 가거나 일시정지 → 쿨타임·지속시간·무적 시간이 멈춘다. */
    fun pause() {
        isPaused = true
        isGliding = false
        sliding = false
    }

    fun resume() {
        isPaused = false
    }

    /** 지난번 이후 일어난 일. */
    fun drainEvents(): List<AbilityEvent> = drain(events)

    /** 지난번 이후 월드에 시킬 일. */
    fun drainActions(): List<AbilityAction> = drain(actions)

    private fun <T> drain(list: ArrayList<T>): List<T> {
        if (list.isEmpty()) return emptyList()
        val drained = list.toList()
        list.clear()
        return drained
    }

    private fun startFx(type: RunnerAbilityType): AbilityFx? = when (type) {
        RunnerAbilityType.CLEAR_SCREEN -> AbilityFx.ROAR
        RunnerAbilityType.DIG -> AbilityFx.DIRT
        else -> null
    }

    private fun endFx(type: RunnerAbilityType): AbilityFx? = if (type == RunnerAbilityType.DIG) AbilityFx.DIRT else null

    companion object {
        private const val PERCENT = 100.0
        private const val PERCENT_INT = 100

        /** 이 공룡의 능력으로 새 판을 시작한다. 능력 정보를 못 읽었으면 능력 없이. */
        fun forAbilities(abilities: DinoAbilities?, random: Random = Random.Default): RunnerAbilityEngine =
            RunnerAbilityEngine(abilities?.runnerAbilities.orEmpty(), random)
    }
}
