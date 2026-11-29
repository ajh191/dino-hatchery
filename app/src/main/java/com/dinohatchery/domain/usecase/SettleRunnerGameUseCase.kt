package com.dinohatchery.domain.usecase

import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.MilestoneRepository
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.RunMilestoneRules
import com.dinohatchery.domain.logic.RunnerRewardCalculator
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunMilestone
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.model.RunnerSettlement
import javax.inject.Inject
import kotlin.math.max

/**
 * 공룡 러닝 정산 (FN-GAME-001, 3.4). 한 트랜잭션에서 골드·부화 망치 지급 + 최고 기록 저장 + 기록 달성 보상(FN-ECON-003).
 * 하나라도 실패하면 모두 되돌린다 → 골드만 들어가고 기록은 안 남는 일이 없다.
 * 한 판에 한 번만 부르는 것은 화면(ViewModel)이 지킨다.
 *
 * 기록 달성: 실제로 달린 거리(보상 배율 없음)로 판정하고, 한 번에 넘은 단계를 모두 준다.
 * 결정(D-236): 판정 거리 = max(이번 판, 지금까지 최고 기록). 최고 기록도 한 번의 러닝에서 실제로 달린 거리라 명세와 같고,
 * 기록 달성 보상이 생기기 전에 이미 500m 를 넘었던 아이는 다음 판(거리와 상관없이)에서 받는다.
 * 단계마다 저장 행이 하나뿐이라(MilestoneRepository.achieve) 같은 단계는 다시 받지 않는다.
 * 정산이 끝나면 미션 이벤트(RunFinished)를 보낸다. [speciesId] 를 함께 실어 보내면 그 공룡의 호감도가 오른다(16절, AffectionTracker).
 */
class SettleRunnerGameUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val grantReward: GrantRewardUseCase,
    private val miniGameRecordRepository: MiniGameRecordRepository,
    private val milestoneRepository: MilestoneRepository,
    private val gameEventBus: GameEventBus,
    private val clock: Clock,
) {
    suspend operator fun invoke(run: RunnerRunResult, speciesId: String? = null): RunnerSettlement {
        val reward = RunnerRewardCalculator.calculate(run)
        val settlement = transactionRunner {
            val previousBest = miniGameRecordRepository.getBestScore(MiniGameType.RUNNER)
            reward.rewards.forEach { grantReward(it, EggSource.MINIGAME) }
            val isNewBest = miniGameRecordRepository.submit(MiniGameType.RUNNER, run.score)
            RunnerSettlement(
                run = run,
                reward = reward,
                bestScore = max(previousBest, run.score),
                isNewBest = isNewBest,
                milestones = grantMilestones(max(previousBest, run.score)),
            )
        }
        gameEventBus.send(GameEvent.RunFinished(distanceMeters = run.distanceMeters, coins = run.coins, speciesId = speciesId))
        return settlement
    }

    private suspend fun grantMilestones(bestMeters: Long): List<RunMilestone> {
        val now = clock.nowMillis()
        val meters = bestMeters.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return RunMilestoneRules.newlyReached(meters, milestoneRepository.getAchievedIds())
            .filter { milestoneRepository.achieve(it.id, now) }
            .onEach { grantReward(it.reward, EggSource.REWARD) }
    }
}
