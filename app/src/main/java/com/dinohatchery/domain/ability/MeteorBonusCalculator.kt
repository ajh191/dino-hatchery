package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.config.GameConfig.Ability.Meteor as Cfg

/**
 * 운석 부수기 보너스 (명세 12-4·12-6). 순수 Kotlin.
 *
 * 한 판 = 계산기 하나(탭 수·BITE 소수점을 기억한다). 운석 게임은 이 계산기에게만 묻는다:
 * - [damageForTap]: 탭 1번 피해(BITE 배율 + POWER 추가 피해)
 * - [timeLimitMillis]: 제한 시간(TIME)
 * - [helperIntervalMillis]: 자동으로 두드려 주는 간격(HELPER). 없으면 null
 * - [successGold]: 성공 보상 골드(REWARD). 실패 보상은 보너스와 상관없이 그대로(MeteorRewardCalculator)
 *
 * - BITE: 소수점은 누적했다가 정수가 될 때 적용 → 1.5배는 1, 2, 1, 2, … (평균 1.5).
 *   결정(D-227): 소수 오차가 없게 "피해 × 퍼센트" 정수로 쌓는다.
 * - POWER: 탭 수를 세어 [Cfg.POWER_EVERY_TAPS] 번째마다 추가 피해. HELPER 의 자동 탭도 탭으로 센다(같은 계산기를 거친다).
 * - 전설 강화 수치는 [MeteorBonus.legendary] 로 고른다. 공룡 이름으로 갈리지 않는다.
 *
 * @param bonus 플레이 공룡의 보너스. null 이면 보너스 없음(능력 정보를 못 읽었을 때).
 */
class MeteorBonusCalculator(val bonus: MeteorBonus? = null) {

    private val type: MeteorBonusType? = bonus?.type
    private val legendary: Boolean = bonus?.legendary == true

    /** POWER 추가 피해. 다른 보너스면 0. */
    val powerExtraDamage: Int =
        if (type == MeteorBonusType.POWER) {
            if (legendary) Cfg.LEGENDARY_POWER_EXTRA_DAMAGE else Cfg.POWER_EXTRA_DAMAGE
        } else {
            0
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

    /** HELPER 자동 탭 간격(ms). 없으면 null. 10회/초 제한과 별개다. */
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

    /** 지금까지 센 탭 수(사람 탭 + 자동 탭). */
    val tapCount: Int get() = taps

    /** 탭 1번의 피해. 부를 때마다 탭 1번으로 센다. */
    fun damageForTap(): Int {
        taps++
        scaledDamage += GameConfig.Meteor.DAMAGE_PER_TAP.toLong() * damagePercent
        val total = scaledDamage / PERCENT
        val base = (total - appliedDamage).toInt()
        appliedDamage = total
        val extra = if (powerExtraDamage > 0 && taps % Cfg.POWER_EVERY_TAPS == 0) powerExtraDamage else 0
        return base + extra
    }

    /** 성공 보상 골드: 기본 골드 × (100 + REWARD%) / 100. */
    fun successGold(baseGold: Long): Long = baseGold * (PERCENT + rewardBonusPercent) / PERCENT

    private companion object {
        const val PERCENT = 100
    }
}
