package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig.Ability.Runner as Cfg
import com.dinohatchery.domain.logic.runner.ObstacleKind

/*
 * 명세 12절: 공룡별 미니게임 특수 능력 (순수 Kotlin). 공룡별 배정은 assets/abilities.json 의 데이터이고,
 * 코드는 공룡 이름이 아니라 능력 종류(enum) + 수치로만 동작한다.
 */

/** 패시브 = 항상 자동 적용, 액티브 = 능력 버튼으로 쓰고 쿨타임이 있다. */
enum class AbilityActivation { PASSIVE, ACTIVE }

/** 12-3 러닝 능력 종류. 기본 수치는 GameConfig.Ability.Runner. */
enum class RunnerAbilityType(val activation: AbilityActivation) {
    // 패시브
    COIN_BONUS(AbilityActivation.PASSIVE),
    HIGH_JUMP(AbilityActivation.PASSIVE),
    DOUBLE_JUMP(AbilityActivation.PASSIVE),
    GLIDE(AbilityActivation.PASSIVE),
    SMALL_BODY(AbilityActivation.PASSIVE),
    START_SHIELD(AbilityActivation.PASSIVE),
    REVIVE(AbilityActivation.PASSIVE),
    REACH(AbilityActivation.PASSIVE),
    IGNORE_OBSTACLE(AbilityActivation.PASSIVE),
    STOMP(AbilityActivation.PASSIVE),
    SAND_SHIELD(AbilityActivation.PASSIVE),
    SLIDE_COIN(AbilityActivation.PASSIVE),
    DISTANCE_BONUS(AbilityActivation.PASSIVE),
    BONUS_ITEM(AbilityActivation.PASSIVE),
    WARNING(AbilityActivation.PASSIVE),

    // 액티브
    SMASH_FRONT(AbilityActivation.ACTIVE),
    CHARGE(AbilityActivation.ACTIVE),
    MAGNET(AbilityActivation.ACTIVE),
    SLOW_TIME(AbilityActivation.ACTIVE),
    DIG(AbilityActivation.ACTIVE),
    CLEAR_SCREEN(AbilityActivation.ACTIVE),
    TIMED_SHIELD(AbilityActivation.ACTIVE),
    ;

    val isActive: Boolean get() = activation == AbilityActivation.ACTIVE

    /** 한 번 켜면 일정 시간 이어지는 액티브(돌진·자석·느리게·땅굴·보호막). 나머지 액티브는 누르는 순간 끝난다. */
    val hasDuration: Boolean get() = this in DURATION_TYPES

    private companion object {
        val DURATION_TYPES = setOf(CHARGE, MAGNET, SLOW_TIME, DIG, TIMED_SHIELD)
    }
}

/** 12-4 운석 부수기 보너스 종류. 기본 수치는 GameConfig.Ability.Meteor. */
enum class MeteorBonusType { WEAK_SPOT, COMBO, FINISHER, BITE, TIME, REWARD, HELPER }

/** BONUS_ITEM 으로 나오는 특별 아이템: 나뭇잎 = 보호막 1개, 알 = 골드 +20. */
enum class BonusItemKind { LEAF, EGG }

/** CLEAR_SCREEN 이 날려 보내는 장애물: 전부 / 땅 장애물만(운석·나무). */
enum class ClearTarget { ALL, GROUND }

/**
 * 능력 수치. json 에 없는 값(null)은 GameConfig 기본값을 쓴다(아래 [RunnerAbility] 의 계산 속성).
 * 결정(D-221): 종류마다 쓰는 칸만 채운다 — 예) IGNORE_OBSTACLE 은 obstacle, BONUS_ITEM 은 item 이 꼭 있어야 한다.
 */
data class RunnerAbilityParams(
    val percent: Int? = null,
    val count: Int? = null,
    val multiplier: Double? = null,
    val durationSeconds: Double? = null,
    val cooldownSeconds: Double? = null,
    val speedPercent: Int? = null,
    val coinMultiplier: Double? = null,
    val obstacle: ObstacleKind? = null,
    val item: BonusItemKind? = null,
    val target: ClearTarget? = null,
)

/** 러닝 능력 하나 = 종류 + 수치. */
data class RunnerAbility(
    val type: RunnerAbilityType,
    val params: RunnerAbilityParams = RunnerAbilityParams(),
) {
    /** COIN_BONUS·HIGH_JUMP·SMALL_BODY 의 퍼센트. */
    val percent: Int
        get() = params.percent ?: when (type) {
            RunnerAbilityType.COIN_BONUS -> Cfg.COIN_BONUS_PERCENT
            RunnerAbilityType.HIGH_JUMP -> Cfg.HIGH_JUMP_PERCENT
            RunnerAbilityType.SMALL_BODY -> Cfg.SMALL_BODY_PERCENT
            else -> 0
        }

    /** START_SHIELD·REVIVE·DOUBLE_JUMP 의 개수. */
    val count: Int
        get() = params.count ?: when (type) {
            RunnerAbilityType.START_SHIELD -> Cfg.START_SHIELD_COUNT
            RunnerAbilityType.REVIVE -> Cfg.REVIVE_COUNT
            RunnerAbilityType.DOUBLE_JUMP -> Cfg.DOUBLE_JUMP_AIR_JUMPS
            else -> 0
        }

    /** REACH·DISTANCE_BONUS 의 배율, SLIDE_COIN 은 슬라이딩 중 코인 줍는 범위 배율. */
    val multiplier: Double
        get() = params.multiplier ?: when (type) {
            RunnerAbilityType.REACH -> Cfg.REACH_MULTIPLIER
            RunnerAbilityType.DISTANCE_BONUS -> Cfg.DISTANCE_BONUS_MULTIPLIER
            RunnerAbilityType.SLIDE_COIN -> Cfg.SLIDE_COIN_PICKUP_MULTIPLIER
            else -> 1.0
        }

    /** 지속시간(초). GLIDE 는 한 번 뛸 때 활공할 수 있는 최대 시간. 순간 능력은 0. */
    val durationSeconds: Double
        get() = params.durationSeconds ?: when (type) {
            RunnerAbilityType.GLIDE -> Cfg.GLIDE_MAX_SECONDS
            RunnerAbilityType.CHARGE -> Cfg.CHARGE_DURATION_SECONDS
            RunnerAbilityType.MAGNET -> Cfg.MAGNET_DURATION_SECONDS
            RunnerAbilityType.SLOW_TIME -> Cfg.SLOW_TIME_DURATION_SECONDS
            RunnerAbilityType.DIG -> Cfg.DIG_DURATION_SECONDS
            RunnerAbilityType.TIMED_SHIELD -> Cfg.TIMED_SHIELD_DURATION_SECONDS
            else -> 0.0
        }

    /** 액티브 쿨타임(초). 패시브는 0. */
    val cooldownSeconds: Double
        get() = params.cooldownSeconds ?: when (type) {
            RunnerAbilityType.SMASH_FRONT -> Cfg.SMASH_FRONT_COOLDOWN_SECONDS
            RunnerAbilityType.CHARGE -> Cfg.CHARGE_COOLDOWN_SECONDS
            RunnerAbilityType.MAGNET -> Cfg.MAGNET_COOLDOWN_SECONDS
            RunnerAbilityType.SLOW_TIME -> Cfg.SLOW_TIME_COOLDOWN_SECONDS
            RunnerAbilityType.DIG -> Cfg.DIG_COOLDOWN_SECONDS
            RunnerAbilityType.CLEAR_SCREEN -> Cfg.CLEAR_SCREEN_COOLDOWN_SECONDS
            RunnerAbilityType.TIMED_SHIELD -> Cfg.TIMED_SHIELD_COOLDOWN_SECONDS
            else -> 0.0
        }

    /** SLOW_TIME: 늦춘 게임 속도(%). */
    val speedPercent: Int get() = params.speedPercent ?: Cfg.SLOW_TIME_SPEED_PERCENT

    /** CHARGE: 돌진 중 코인 배율. SLIDE_COIN: 슬라이딩 중 코인 배율. */
    val coinMultiplier: Double
        get() = params.coinMultiplier ?: when (type) {
            RunnerAbilityType.SLIDE_COIN -> Cfg.SLIDE_COIN_COIN_MULTIPLIER
            else -> Cfg.CHARGE_COIN_MULTIPLIER
        }

    /** CLEAR_SCREEN: 날려 보낼 장애물. */
    val target: ClearTarget get() = params.target ?: ClearTarget.ALL
}

/** 12-4 운석 부수기 보너스. [legendary] 면 강화 수치(전설 5종). */
data class MeteorBonus(val type: MeteorBonusType, val legendary: Boolean = false)

/**
 * 공룡 한 마리의 능력 묶음 (12-5 표 한 줄).
 * @param name 능력 이름(예: "뿔 들이받기"). 전설은 액티브 + 패시브를 한 이름으로 부른다.
 * @param description 아이가 읽는 한 줄 설명(예: "뿔로 운석을 부숴요!").
 * @param trait "왜 이런 능력일까?" — 표의 '특징' 칸.
 * @param runnerAbilities 러닝 능력. 보통 1개, 전설은 액티브 1 + 패시브 1.
 */
data class DinoAbilities(
    val speciesId: String,
    val name: String,
    val description: String,
    val trait: String,
    val runnerAbilities: List<RunnerAbility>,
    val meteorBonus: MeteorBonus,
) {
    /** 능력 버튼으로 쓰는 액티브 능력. 패시브만 있으면 null. */
    val activeAbility: RunnerAbility? get() = runnerAbilities.firstOrNull { it.type.isActive }

    val passiveAbilities: List<RunnerAbility> get() = runnerAbilities.filterNot { it.type.isActive }
}
