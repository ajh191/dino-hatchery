package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.meteor.MeteorRewardCalculator
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.MeteorSettlement
import com.dinohatchery.domain.model.MiniGameType
import javax.inject.Inject
import kotlin.random.Random

/**
 * 운석 부수기 정산 (FN-GAME-002, 3.4). 한 트랜잭션에서 골드·부화 망치 지급 + 최고 기록(가장 빨리 부순 시간) 저장.
 * 하나라도 실패하면 모두 되돌린다. 한 판에 한 번만 부르는 것은 화면(ViewModel)이 지킨다.
 *
 * 결정: 30% 보너스는 트랜잭션에 들어가기 전에 한 번만 뽑는다 → 지급 내용이 트랜잭션 안에서 바뀌지 않는다.
 * 결정: 못 부순 판은 기록을 남기지 않는다(기록 = 부순 시간).
 * 정산이 끝나면 미션 이벤트(MeteorFinished)를 보낸다(FN-ECON-002). [speciesId] = 함께 한 공룡(16절 호감도, AffectionTracker).
 */
class SettleMeteorGameUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val grantReward: GrantRewardUseCase,
    private val miniGameRecordRepository: MiniGameRecordRepository,
    private val random: Random,
    private val gameEventBus: GameEventBus,
) {
    suspend operator fun invoke(run: MeteorRunResult, speciesId: String? = null): MeteorSettlement {
        val reward = MeteorRewardCalculator.calculate(run, random)
        val settlement = transactionRunner {
            reward.rewards.forEach { grantReward(it, EggSource.MINIGAME) }
            val clearMillis = run.clearMillis
            val isNewBest = clearMillis != null && miniGameRecordRepository.submit(MiniGameType.METEOR, clearMillis)
            val best = miniGameRecordRepository.getBestScore(MiniGameType.METEOR)
            MeteorSettlement(
                run = run,
                reward = reward,
                bestClearMillis = best.takeIf { it > 0 },
                isNewBest = isNewBest,
            )
        }
        gameEventBus.send(GameEvent.MeteorFinished(success = run.broken, speciesId = speciesId))
        return settlement
    }
}
