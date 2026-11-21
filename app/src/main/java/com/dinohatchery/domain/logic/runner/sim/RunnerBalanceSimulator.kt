package com.dinohatchery.domain.logic.runner.sim

import com.dinohatchery.core.config.GameConfig.Ability.Simulation as Sim
import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.config.GameConfig.Runner.Speed
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.ability.RunnerAbilityEngine
import com.dinohatchery.domain.logic.RunnerRewardCalculator
import com.dinohatchery.domain.logic.runner.ObstacleKind
import com.dinohatchery.domain.logic.runner.ObstacleState
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.domain.logic.runner.RunnerEngine
import com.dinohatchery.domain.model.RunnerRunResult
import java.util.Locale
import kotlin.random.Random

/** 한 공룡의 시뮬레이션 결과(판 평균). */
data class SpeciesBalance(
    val speciesId: String,
    val runs: Int,
    val avgDistance: Double,
    val avgCoins: Double,
    val avgGold: Double,
)

/** 30종 결과 + 가장 높은/낮은 평균 골드 비율. */
data class BalanceReport(val species: List<SpeciesBalance>) {
    val maxGold: SpeciesBalance get() = species.maxBy { it.avgGold }
    val minGold: SpeciesBalance get() = species.minBy { it.avgGold }

    /** 가장 높은 평균 골드 ÷ 가장 낮은 평균 골드. */
    val goldRatio: Double get() = maxGold.avgGold / minGold.avgGold

    val isBalanced: Boolean get() = goldRatio <= Sim.MAX_GOLD_RATIO

    /** 마크다운 표(골드 높은 순). 디버그 메뉴·테스트 리포트가 같이 쓴다. */
    fun table(names: Map<String, String> = emptyMap()): String = buildString {
        appendLine("| 순위 | 공룡 | 평균 거리(m) | 평균 코인 | 평균 골드 |")
        appendLine("|---:|---|---:|---:|---:|")
        species.sortedByDescending { it.avgGold }.forEachIndexed { i, s ->
            appendLine(
                "| ${i + 1} | ${names[s.speciesId] ?: s.speciesId} | ${fmt(s.avgDistance)} | ${fmt(s.avgCoins)} | ${fmt(s.avgGold)} |",
            )
        }
        appendLine()
        append("최고 ÷ 최저 = ${String.format(Locale.ROOT, "%.2f", goldRatio)} (목표 ≤ ${Sim.MAX_GOLD_RATIO})")
    }

    private fun fmt(v: Double) = String.format(Locale.ROOT, "%.1f", v)
}

/**
 * 밸런스 점검용 러닝 시뮬레이터 (명세 12 밸런스, 결정 D-230). 순수 Kotlin.
 *
 * 공룡마다 [Sim.RUNS_PER_SPECIES] 판을 자동으로 달린다. 판 i 는 모든 공룡이 같은 시드를 써서
 * 장애물 순서·코인 배치·"놓치는 순간" 이 같다 → 차이는 공룡 모양(히트박스)과 능력에서만 난다.
 * 골드 = 실제 정산 규칙(RunnerRewardCalculator: 거리 골드 × 거리 배율 + 코인 골드 + 알 골드, 부화 망치 제외).
 *
 * @param characterOf 공룡 id → 도트 모양(히트박스). 도메인이 그림을 모르게 바깥에서 넘긴다.
 */
class RunnerBalanceSimulator(
    private val characterOf: (String) -> RunnerCharacter,
    private val runs: Int = Sim.RUNS_PER_SPECIES,
    private val seed: Int = Sim.SEED,
    private val maxSeconds: Double = Sim.MAX_SECONDS,
) {

    fun simulateAll(abilities: Map<String, DinoAbilities>): BalanceReport =
        BalanceReport(abilities.map { (id, a) -> simulate(id, a) })

    fun simulate(speciesId: String, abilities: DinoAbilities?): SpeciesBalance {
        var distance = 0.0
        var coins = 0.0
        var gold = 0.0
        repeat(runs) { i ->
            val runSeed = seed + i * SEED_STRIDE
            val engine = RunnerEngine(
                Random(runSeed),
                character = characterOf(speciesId),
                abilityEngine = RunnerAbilityEngine.forAbilities(abilities, Random(runSeed + ABILITY_SEED_OFFSET)),
            )
            val player = AutoPlayer(Random(runSeed + PLAYER_SEED_OFFSET))
            val steps = (maxSeconds / Physics.STEP_SECONDS).toInt()
            for (s in 0 until steps) {
                if (engine.isOver) break
                player.control(engine)
                engine.step(Physics.STEP_SECONDS)
            }
            val run = RunnerRunResult(
                distanceMeters = engine.distanceMeters,
                coins = engine.coinsCollected,
                distanceRewardScale = engine.distanceRewardScale,
                bonusGold = engine.bonusGold,
            )
            distance += run.distanceMeters
            coins += run.coins
            gold += RunnerRewardCalculator.calculate(run).totalGold
        }
        return SpeciesBalance(speciesId, runs, distance / runs, coins / runs, gold / runs)
    }

    /**
     * 아이처럼 노는 자동 플레이어: 장애물이 다가오면 점프(운석·나무)하거나 슬라이딩(익룡)을 꾹 누른다.
     * 장애물마다 한 번 "늦을까?" 를 뽑아, 늦으면 실제 시간으로 정해진 만큼 늦게 누른다(→ 많이 늦으면 부딪힌다).
     * 늦게 뛰었는데 그 장애물이 아직 앞에 있으면 한 번 더 누른다(2단 점프 공룡만 실제로 다시 뛴다).
     * 점프는 톡 누르고 바로 뗀다(활공은 아이가 일부러 해야 하는 기술이라 쓰지 않는다). 액티브는 준비되면 바로 쓴다.
     */
    private class AutoPlayer(private val random: Random) {
        /** 장애물 id → 늦는 시간(실제 초, 0 = 제때). */
        private val delays = HashMap<Long, Double>()
        private val panicked = HashSet<Long>()

        fun control(engine: RunnerEngine) {
            if (engine.abilities.isReady) engine.activateAbility()
            val player = engine.player
            val front = player.box.right
            val next = engine.obstacles
                .filter { it.state == ObstacleState.ACTIVE && it.x + it.kind.width > player.box.left }
                .minByOrNull { it.x }
            if (next == null) {
                engine.releaseSlide()
                return
            }
            val timeToReach = (next.x - front) / (engine.speed + next.kind.ownSpeed)
            val window = if (next.kind == ObstacleKind.PTEROSAUR) SLIDE_REACT_SECONDS else JUMP_REACT_SECONDS
            // 늦음(+) / 이름(-). 익룡은 일찍 숙여도 괜찮아서 늦는 것만.
            val delay = delays.getOrPut(next.id) {
                when {
                    random.nextDouble() * PERCENT >= mistakePercent(engine.speed) -> 0.0
                    next.kind != ObstacleKind.PTEROSAUR && random.nextBoolean() ->
                        -random.nextDouble() * Sim.MISTAKE_EARLY_MAX_SECONDS
                    else -> Sim.MISTAKE_DELAY_MIN_SECONDS +
                        random.nextDouble() * (Sim.MISTAKE_DELAY_MAX_SECONDS - Sim.MISTAKE_DELAY_MIN_SECONDS)
                }
            }
            // 늦는 시간은 아이의 실제 시간이라 슬로 모션이면 게임 안에서는 그만큼 짧다.
            if (timeToReach > window - delay * engine.gameSpeedScale) {
                if (next.kind != ObstacleKind.PTEROSAUR) engine.releaseSlide()
                return
            }
            when (next.kind) {
                ObstacleKind.PTEROSAUR -> if (!player.isSliding) engine.pressSlide()
                ObstacleKind.TREE, ObstacleKind.METEOR -> {
                    engine.releaseSlide()
                    if (player.isOnGround) {
                        tapJump(engine)
                    } else if (delay != 0.0 && panicked.add(next.id)) {
                        tapJump(engine) // 어이쿠! 한 번 더(2단 점프 공룡만 다시 뛴다)
                    }
                }
            }
        }

        private fun tapJump(engine: RunnerEngine) {
            engine.jump()
            engine.releaseJump()
        }

        /** 시작 속도 → 최고 속도 사이를 직선으로: 4% → 40%. */
        private fun mistakePercent(speed: Double): Double {
            val t = ((speed - Speed.START) / (Speed.MAX - Speed.START)).coerceIn(0.0, 1.0)
            return Sim.MISTAKE_START_PERCENT + (Sim.MISTAKE_MAX_PERCENT - Sim.MISTAKE_START_PERCENT) * t
        }
    }

    private companion object {
        const val SEED_STRIDE = 7_919
        const val ABILITY_SEED_OFFSET = 31
        const val PLAYER_SEED_OFFSET = 1_000_003
        const val PERCENT = 100.0

        /** 자동 플레이어의 반응 시점(RunnerTestBot 과 같은 값): 장애물이 이 시간 안에 닿으면 점프/슬라이딩. */
        const val JUMP_REACT_SECONDS = 0.12
        const val SLIDE_REACT_SECONDS = 0.15
    }
}
