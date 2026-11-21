package com.dinohatchery.domain.logic.runner

import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.config.GameConfig.Runner.Spawn
import kotlin.random.Random

/** 장애물과 함께 놓을 코인 모양. */
sealed interface CoinPattern {
    data object None : CoinPattern

    /** 장애물 뒤 땅 위에 한 줄. 다음 장애물이 오기 전에 끝나도록 엔진이 개수를 줄일 수 있다. */
    data class Row(val count: Int) : CoinPattern

    /** 쓰러진 나무 위 아치. 점프하면 먹는다. */
    data object Arc : CoinPattern
}

/**
 * 다음 장애물 계획: [kind] 가 [arrivalSeconds] 초에 공룡 앞에 닿는다.
 * 결정: 간격을 "거리" 가 아니라 "닿는 시각" 으로 정한다. 운석·익룡은 땅보다 빨리 다가오므로
 * 거리로 정하면 앞 장애물과의 시간 간격이 줄어든다 → 시각으로 정해야 아이가 준비할 시간이 보장된다.
 */
data class SpawnPlan(
    val kind: ObstacleKind,
    val arrivalSeconds: Double,
    val coins: CoinPattern,
)

/**
 * 장애물 순서를 정한다 (FN-GAME-001).
 * - 첫 장애물은 [Spawn.FIRST_OBSTACLE_SECONDS] 에 닿는다.
 * - 앞 장애물이 초반([Runner.EASY_PHASE_MILLIS]) 안에 닿으면 넉넉한 간격, 그 뒤는 보통 간격.
 * - 종류는 비중대로, 코인 모양은 확률대로 고른다.
 */
class RunnerSpawner(private val random: Random) {

    fun first(): SpawnPlan = plan(arrivalSeconds = Spawn.FIRST_OBSTACLE_SECONDS)

    fun next(previous: SpawnPlan): SpawnPlan {
        val range = gapRange(previous.arrivalSeconds)
        val gap = random.nextDouble(range.start, range.endInclusive)
        return plan(arrivalSeconds = previous.arrivalSeconds + gap)
    }

    private fun plan(arrivalSeconds: Double): SpawnPlan {
        val kind = pickKind()
        return SpawnPlan(kind = kind, arrivalSeconds = arrivalSeconds, coins = pickCoins(kind, isEasy(arrivalSeconds)))
    }

    private fun pickKind(): ObstacleKind {
        var roll = random.nextInt(TOTAL_WEIGHT)
        for (kind in ObstacleKind.entries) {
            if (roll < kind.weight) return kind
            roll -= kind.weight
        }
        return ObstacleKind.entries.last()
    }

    /** 초반에는 코인 줄이 늘, 더 길게 나온다(결정 D-231). 나무 위 아치는 초반·보통 모두 같은 확률. */
    private fun pickCoins(kind: ObstacleKind, easy: Boolean): CoinPattern {
        val rowChance = if (easy) Spawn.EASY_COIN_ROW_CHANCE_PERCENT else Spawn.COIN_ROW_CHANCE_PERCENT
        val rowMin = if (easy) Spawn.EASY_COIN_ROW_MIN else Spawn.COIN_ROW_MIN
        val rowMax = if (easy) Spawn.EASY_COIN_ROW_MAX else Spawn.COIN_ROW_MAX
        return when {
            kind == ObstacleKind.TREE && random.nextInt(PERCENT) < Spawn.COIN_ARC_CHANCE_PERCENT -> CoinPattern.Arc
            random.nextInt(PERCENT) < rowChance -> CoinPattern.Row(random.nextInt(rowMin, rowMax + 1))
            else -> CoinPattern.None
        }
    }

    companion object {
        private val TOTAL_WEIGHT = ObstacleKind.entries.sumOf { it.weight }
        private const val PERCENT = 100
        private const val MILLIS_PER_SECOND = 1_000.0

        /** 초반(넉넉한 간격·긴 코인 줄) 안에 닿는 장애물인지. */
        fun isEasy(arrivalSeconds: Double): Boolean = arrivalSeconds * MILLIS_PER_SECOND < Runner.EASY_PHASE_MILLIS

        /** 앞 장애물이 [previousArrivalSeconds] 에 닿을 때 다음 장애물까지의 간격 범위(초). */
        fun gapRange(previousArrivalSeconds: Double): ClosedFloatingPointRange<Double> =
            if (isEasy(previousArrivalSeconds)) {
                Spawn.EASY_GAP_MIN_SECONDS..Spawn.EASY_GAP_MAX_SECONDS
            } else {
                Spawn.NORMAL_GAP_MIN_SECONDS..Spawn.NORMAL_GAP_MAX_SECONDS
            }
    }
}
