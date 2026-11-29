package com.dinohatchery.domain.affection

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.AffectionChange
import com.dinohatchery.domain.model.AffectionLevelUp
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.domain.model.SnackReaction

/**
 * 명세 16절 호감도 계산 (순수 Kotlin, Android 의존성 없음 → 단위 테스트).
 * 점수 더하기 · 단계 계산 · 단계 상승 보상 · 간식-식성 판정 · 하루 쓰다듬기 남은 횟수 · 상식 공개 단계.
 *
 * 결정(D-289):
 * - 호감도는 절대 줄지 않는다: 더하는 점수는 0 이상만 받고, 단계는 저장된 단계보다 내려가지 않는다.
 * - 점수는 하트 5 기준(70점)에서 멈춘다 → 하트 5 이후 점수 고정.
 * - 단계 보상은 [Affection.rewardedLevel] 다음 단계부터만 준다 → 같은 단계 보상을 두 번 주지 않는다
 *   (기록 복원·병합으로 점수와 단계가 어긋나도 마찬가지).
 */
object AffectionCalculator {

    private val Cfg = GameConfig.Affection

    /** 누적 점수 → 하트 단계(1~5). */
    fun levelFor(points: Int): Int =
        Cfg.LEVEL_POINTS.indexOfLast { points >= it }.coerceAtLeast(0) + Cfg.START_LEVEL

    /** [level] 이 되는 데 필요한 누적 점수. */
    fun pointsFor(level: Int): Int = Cfg.LEVEL_POINTS[(level - Cfg.START_LEVEL).coerceIn(0, Cfg.LEVEL_POINTS.lastIndex)]

    /** 다음 하트까지 막대(0~1). 하트 5 면 1. */
    fun progressToNext(affection: Affection): Float {
        if (affection.isMaxed) return 1f
        val from = pointsFor(affection.level)
        val to = pointsFor(affection.level + 1)
        return ((affection.points - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    }

    /** 다음 하트까지 남은 점수. 하트 5 면 null. */
    fun pointsToNext(affection: Affection): Int? =
        if (affection.isMaxed) null else (pointsFor(affection.level + 1) - affection.points).coerceAtLeast(0)

    /**
     * [current] 에 [points] 를 더한다. 단계가 오르면 그 단계들의 보상을 낮은 단계부터 돌려준다.
     * @throws IllegalArgumentException [points] 가 음수일 때(호감도는 줄지 않는다).
     */
    fun add(current: Affection, points: Int): AffectionChange {
        require(points >= 0) { "호감도는 줄지 않아요: $points" }
        val base = current.points.coerceAtLeast(0)
        // 이미 70점 이상이면(깨진 기록) 그대로 둔다 → 점수가 내려가지 않는다.
        val newPoints = if (base >= Cfg.MAX_POINTS) base else (base + points).coerceAtMost(Cfg.MAX_POINTS)
        val newLevel = maxOf(current.level, levelFor(newPoints)).coerceAtMost(Cfg.MAX_LEVEL)
        val levelUps = ((current.rewardedLevel + 1)..newLevel).map(::levelUpReward)
        val after = current.copy(
            points = newPoints,
            level = newLevel,
            rewardedLevel = maxOf(current.rewardedLevel, newLevel),
        )
        return AffectionChange(
            before = current,
            after = after,
            gained = newPoints - base,
            levelUps = levelUps,
        )
    }

    /** 하트 [level] 이 될 때 주는 보상(다이아 + 열리는 상식). */
    fun levelUpReward(level: Int): AffectionLevelUp = AffectionLevelUp(
        level = level,
        diamonds = Cfg.DIAMONDS_PER_LEVEL,
        unlockedFactIndex = Cfg.FACT_UNLOCK_LEVELS.indexOf(level).takeIf { it >= 0 },
    )

    /** 하트 [level] 에서 열려 있는 상식 수(상식이 [factCount] 개일 때). 상식 1 은 늘 열려 있다. */
    fun unlockedFactCount(level: Int, factCount: Int): Int =
        Cfg.FACT_UNLOCK_LEVELS.count { it <= level }.coerceAtMost(factCount)

    /** [factIndex] 번째 상식이 열리는 하트 단계. 정해 둔 단계보다 상식이 많으면 하트 5. */
    fun factUnlockLevel(factIndex: Int): Int = Cfg.FACT_UNLOCK_LEVELS.getOrElse(factIndex) { Cfg.MAX_LEVEL }

    /** 식성마다 가장 좋아하는 간식. 결정: 테리지노사우루스(초식 추정) = 초식, 스피노사우루스(주로 물고기) = 육식(dinosaurs.json 의 diet). */
    fun favoriteSnack(diet: Diet): Snack = when (diet) {
        Diet.HERBIVORE -> Snack.LEAF
        Diet.CARNIVORE -> Snack.MEAT
        Diet.OMNIVORE -> Snack.FRUIT
    }

    /** 간식-식성 판정. 맞으면 +3, 잡식은 열매 +3 · 나뭇잎·고기 +2, 안 맞으면 먹지 않고 좋아하는 간식을 알려 준다. */
    fun snackReaction(diet: Diet, snack: Snack): SnackReaction {
        val favorite = favoriteSnack(diet)
        return when {
            snack == favorite -> SnackReaction.Eats(Cfg.SNACK_FAVORITE_POINTS)
            diet == Diet.OMNIVORE -> SnackReaction.Eats(Cfg.SNACK_OMNIVORE_OTHER_POINTS)
            else -> SnackReaction.Refuses(favorite)
        }
    }

    /** 이 간식을 먹는 식성들(상점의 "좋아하는 공룡" 표시용). 잡식은 모든 간식을 먹는다. */
    fun dietsThatEat(snack: Snack): List<Diet> = Diet.entries.filter { snackReaction(it, snack) is SnackReaction.Eats }

    /** 오늘 남은 쓰다듬기 횟수(모든 공룡 합쳐서). */
    fun petsRemaining(usedToday: Int): Int = (Cfg.PETS_PER_DAY - usedToday).coerceAtLeast(0)

    fun canPet(usedToday: Int): Boolean = petsRemaining(usedToday) > 0
}
