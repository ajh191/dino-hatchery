package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.RunnerRewardCalculator
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.RunnerRunResult
import com.dinohatchery.domain.model.RunnerSettlement
import javax.inject.Inject
import kotlin.math.max

/**
 * 공룡 러닝 정산 (FN-GAME-001, 3.4). 한 트랜잭션에서 골드·부화 망치 지급 + 최고 기록 저장.
 * 하나라도 실패하면 모두 되돌린다 → 골드만 들어가고 기록은 안 남는 일이 없다.
 * 한 판에 한 번만 부르는 것은 화면(ViewModel)이 지킨다.
 */
class SettleRunnerGameUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val grantReward: GrantRewardUseCase,
    private val miniGameRecordRepository: MiniGameRecordRepository,
) {
    suspend operator fun invoke(run: RunnerRunResult): RunnerSettlement {
        val reward = RunnerRewardCalculator.calculate(run)
        return transactionRunner {
            val previousBest = miniGameRecordRepository.getBestScore(MiniGameType.RUNNER)
            reward.rewards.forEach { grantReward(it, EggSource.MINIGAME) }
            val isNewBest = miniGameRecordRepository.submit(MiniGameType.RUNNER, run.score)
            RunnerSettlement(
                run = run,
                reward = reward,
                bestScore = max(previousBest, run.score),
                isNewBest = isNewBest,
            )
        }
    }
}
