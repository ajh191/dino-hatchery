package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import com.dinohatchery.core.config.GameConfig.Ability.Meteor as Cfg

/** 운석 칸 위 위치. 운석 칸(정사각형) 한 변에 대한 비율이라 0..1 (왼쪽 위 = 0, 0). */
data class MeteorPoint(val x: Float, val y: Float)

/**
 * WEAK_SPOT 약점 하나. [index] 번째로 나타나는 약점이고 플레이 시간 [startMillis] 부터 [endMillis] 전까지 보인다.
 * [center]·[radius] 는 운석 칸 한 변에 대한 비율.
 */
data class MeteorWeakSpot(
    val index: Int,
    val center: MeteorPoint,
    val radius: Float,
    val startMillis: Long,
    val endMillis: Long,
)

/**
 * 탭 1번의 결과.
 * @param weakSpotHit 약점을 눌렀다(WEAK_SPOT).
 * @param comboStageUp 이 탭으로 콤보 단계가 올랐다(10번째·20번째 탭, COMBO).
 */
data class MeteorTapDamage(
    val damage: Int,
    val weakSpotHit: Boolean = false,
    val comboStageUp: Boolean = false,
)

/**
 * 운석 부수기 보너스 (명세 12-4·12-6). 순수 Kotlin.
 *
 * 한 판 = 계산기 하나(탭 수·소수점·콤보·눌러 없앤 약점을 기억한다). 운석 게임은 이 계산기에게만 묻는다:
 * - [damageForTap]: 탭 1번 피해. 탭 위치(WEAK_SPOT)·직전 탭과의 간격(COMBO)·남은 단단함(FINISHER)·BITE 배율을 반영
 * - [weakSpotAt]: 그 플레이 시각에 보이는 약점(WEAK_SPOT). 위치는 시드 고정이라 같은 시드면 늘 같은 자리
 * - [comboAt]: 그 플레이 시각의 콤보 수(COMBO). 0.4초 넘게 쉬면 0
 * - [isFinisherActive]: 마무리 구간인지(FINISHER)
 * - [timeLimitMillis]: 제한 시간(TIME)
 * - [helperIntervalMillis]: 자동으로 두드려 주는 간격(HELPER). 없으면 null
 * - [successGold]: 성공 보상 골드(REWARD). 실패 보상은 보너스와 상관없이 그대로(MeteorRewardCalculator)
 *
 * - 배율(BITE·COMBO·FINISHER)의 소수점은 누적했다가 정수가 될 때 적용 → 1.5배는 1, 2, 1, 2, … (평균 1.5).
 *   결정(D-227): 소수 오차가 없게 "피해 × 퍼센트" 정수로 쌓는다.
 * - 약점 탭은 배율 대신 정해진 피해(5, 전설 8)를 준다.
 * - 자동 탭(HELPER, [auto] = true)은 약점·콤보와 상관없다(사람 손가락만 센다).
 * - 시간은 플레이 시간(쉬는 동안 멈춘다)으로 받는다 → 일시정지하면 약점·콤보 시계도 함께 멈춘다(12-6).
 * - 전설 강화 수치는 [MeteorBonus.legendary] 로 고른다. 공룡 이름으로 갈리지 않는다.
 *
 * @param bonus 플레이 공룡의 보너스. null 이면 보너스 없음(능력 정보를 못 읽었을 때).
 * @param weakSpotSeed 약점 위치를 정하는 시드.
 */
class MeteorBonusCalculator(
    val bonus: MeteorBonus? = null,
    private val weakSpotSeed: Long = Cfg.WEAK_SPOT_SEED,
) {

    private val type: MeteorBonusType? = bonus?.type
    private val legendary: Boolean = bonus?.legendary == true

    /** 약점 1번 피해. WEAK_SPOT 이 아니면 0(약점이 나오지 않는다). */
    val weakSpotDamage: Int =
        if (type == MeteorBonusType.WEAK_SPOT) {
            if (legendary) Cfg.LEGENDARY_WEAK_SPOT_DAMAGE else Cfg.WEAK_SPOT_DAMAGE
        } else {
            0
        }

    val hasWeakSpots: Boolean get() = weakSpotDamage > 0

    /** 콤보 단계별 피해 배율(%). COMBO 가 아니면 콤보를 세지 않는다. */
    val tracksCombo: Boolean = type == MeteorBonusType.COMBO
    val comboStage1Percent: Int = if (tracksCombo) Cfg.COMBO_STAGE_1_PERCENT else PERCENT
    val comboStage2Percent: Int =
        if (tracksCombo) {
            if (legendary) Cfg.LEGENDARY_COMBO_STAGE_2_PERCENT else Cfg.COMBO_STAGE_2_PERCENT
        } else {
            PERCENT
        }

    /** 마무리 구간의 탭 피해 배율(%). FINISHER 가 아니면 100. */
    val finisherPercent: Int =
        if (type == MeteorBonusType.FINISHER) {
            if (legendary) Cfg.LEGENDARY_FINISHER_DAMAGE_PERCENT else Cfg.FINISHER_DAMAGE_PERCENT
        } else {
            PERCENT
        }

    /** 탭 피해 배율(%). BITE 가 아니면 100. */
    val damagePercent: Int =
        if (type == MeteorBonusType.BITE) {
            if (legendary) Cfg.LEGENDARY_BITE_DAMAGE_PERCENT else Cfg.BITE_DAMAGE_PERCENT
        } else {
            PERCENT
        }

    /** TIME 으로 늘어난 시간(ms). */
    val extraTimeMillis: Long =
        if (type == MeteorBonusType.TIME) {
            if (legendary) Cfg.LEGENDARY_TIME_EXTRA_MILLIS else Cfg.TIME_EXTRA_MILLIS
        } else {
            0L
        }

    /** REWARD 성공 골드 추가(%). */
    val rewardBonusPercent: Int =
        if (type == MeteorBonusType.REWARD) {
            if (legendary) Cfg.LEGENDARY_REWARD_GOLD_BONUS_PERCENT else Cfg.REWARD_GOLD_BONUS_PERCENT
        } else {
            0
        }

    /** HELPER 자동 탭 간격(ms). 없으면 null. 20회/초 제한과 별개다. */
    val helperIntervalMillis: Long? =
        if (type == MeteorBonusType.HELPER) {
            if (legendary) Cfg.LEGENDARY_HELPER_TAP_INTERVAL_MILLIS else Cfg.HELPER_TAP_INTERVAL_MILLIS
        } else {
            null
        }

    /** 이 판의 제한 시간 = 기본 15초 + TIME. */
    val timeLimitMillis: Long = GameConfig.Meteor.TIME_LIMIT_MILLIS + extraTimeMillis

    private var taps = 0

    /** 지금까지 쌓은 "피해 × 퍼센트". 100 이 모일 때마다 피해 1. */
    private var scaledDamage = 0L
    private var appliedDamage = 0L

    /** 콤보: 이어 누른 탭 수와 마지막 사람 탭의 플레이 시각. */
    private var combo = 0
    private var lastHumanTapMillis: Long? = null

    /** 이미 눌러서 없앤 약점 번호. */
    private val usedWeakSpots = mutableSetOf<Int>()

    /** 지금까지 센 탭 수(사람 탭 + 자동 탭). */
    val tapCount: Int get() = taps

    /**
     * 탭 1번의 피해. 부를 때마다 탭 1번으로 센다.
     * @param playedMillis 누른 순간의 플레이 시간(ms, 쉬는 시간 제외).
     * @param remainingDurability 누르기 전 남은 단단함(FINISHER).
     * @param durability 운석의 처음 단단함(FINISHER).
     * @param point 누른 곳(운석 칸 비율). null 이면 위치를 모른다(약점에 맞지 않음).
     * @param auto 공룡이 대신 두드린 자동 탭(HELPER). 약점·콤보와 상관없다.
     */
    fun damageForTap(
        playedMillis: Long = 0L,
        remainingDurability: Int = GameConfig.Meteor.DURABILITY,
        durability: Int = GameConfig.Meteor.DURABILITY,
        point: MeteorPoint? = null,
        auto: Boolean = false,
    ): MeteorTapDamage {
        taps++
        var comboStageUp = false
        if (tracksCombo && !auto) {
            val last = lastHumanTapMillis
            combo = if (last != null && playedMillis - last < Cfg.COMBO_WINDOW_MILLIS) combo + 1 else 1
            lastHumanTapMillis = playedMillis
            comboStageUp = combo == Cfg.COMBO_STAGE_1_TAPS || combo == Cfg.COMBO_STAGE_2_TAPS
        }
        if (!auto && point != null) {
            val spot = weakSpotAt(playedMillis)
            if (spot != null && spot.contains(point)) {
                usedWeakSpots += spot.index
                return MeteorTapDamage(weakSpotDamage, weakSpotHit = true, comboStageUp = comboStageUp)
            }
        }
        val percent = when {
            isFinisherActive(remainingDurability, durability) -> finisherPercent
            tracksCombo && combo >= Cfg.COMBO_STAGE_2_TAPS -> comboStage2Percent
            tracksCombo && combo >= Cfg.COMBO_STAGE_1_TAPS -> comboStage1Percent
            else -> damagePercent
        }
        scaledDamage += GameConfig.Meteor.DAMAGE_PER_TAP.toLong() * percent
        val total = scaledDamage / PERCENT
        val damage = (total - appliedDamage).toInt()
        appliedDamage = total
        return MeteorTapDamage(damage, comboStageUp = comboStageUp)
    }

    /** [playedMillis] 에 보이는(아직 누르지 않은) 약점. WEAK_SPOT 이 아니면 늘 null. */
    fun weakSpotAt(playedMillis: Long): MeteorWeakSpot? {
        if (!hasWeakSpots || playedMillis < 0) return null
        val index = (playedMillis / Cfg.WEAK_SPOT_INTERVAL_MILLIS).toInt()
        if (index in usedWeakSpots) return null
        val spot = weakSpot(index)
        return spot.takeIf { playedMillis < it.endMillis }
    }

    /** [playedMillis] 의 콤보 수. 마지막 탭에서 0.4초 넘게 지났거나 COMBO 가 아니면 0. */
    fun comboAt(playedMillis: Long): Int {
        val last = lastHumanTapMillis ?: return 0
        return if (playedMillis - last < Cfg.COMBO_WINDOW_MILLIS) combo else 0
    }

    /** 남은 단단함이 30% 이하인 마무리 구간인지(FINISHER 만). 정수로 비교해 경계(120 → 36)를 정확히 맞춘다. */
    fun isFinisherActive(remainingDurability: Int, durability: Int): Boolean =
        type == MeteorBonusType.FINISHER &&
            remainingDurability.toLong() * PERCENT <= Cfg.FINISHER_THRESHOLD_PERCENT.toLong() * durability

    /** 성공 보상 골드: 기본 골드 × (100 + REWARD%) / 100. */
    fun successGold(baseGold: Long): Long = baseGold * (PERCENT + rewardBonusPercent) / PERCENT

    /** [index] 번째 약점. 위치는 (시드, 번호)로 정해져 다시 물어도 같다. 운석 가운데 둘레 원 안에 고르게 뿌린다. */
    private fun weakSpot(index: Int): MeteorWeakSpot {
        val random = Random(weakSpotSeed * SEED_MIX + index)
        val angle = random.nextDouble() * 2 * PI
        val distance = Cfg.WEAK_SPOT_MAX_CENTER_DISTANCE * sqrt(random.nextDouble())
        val start = index * Cfg.WEAK_SPOT_INTERVAL_MILLIS
        return MeteorWeakSpot(
            index = index,
            center = MeteorPoint(
                x = (CENTER + distance * cos(angle)).toFloat(),
                y = (CENTER + distance * sin(angle)).toFloat(),
            ),
            radius = Cfg.WEAK_SPOT_RADIUS,
            startMillis = start,
            endMillis = start + Cfg.WEAK_SPOT_STAY_MILLIS,
        )
    }

    private fun MeteorWeakSpot.contains(p: MeteorPoint): Boolean {
        val dx = p.x - center.x
        val dy = p.y - center.y
        val hit = radius * Cfg.WEAK_SPOT_HIT_SLOP_PERCENT / PERCENT
        return dx * dx + dy * dy <= hit * hit
    }

    private companion object {
        const val PERCENT = 100
        const val CENTER = 0.5
        const val SEED_MIX = 31L
    }
}
