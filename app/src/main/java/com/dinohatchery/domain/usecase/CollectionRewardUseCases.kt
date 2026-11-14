package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.CollectionRewardRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.CollectionRules
import com.dinohatchery.domain.model.ClaimCollectionResult
import com.dinohatchery.domain.model.CollectionStatus
import com.dinohatchery.domain.model.EggSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * 도감 컬렉션 보상 목록 구독 (FN-DOCK-004, 2.3.1). 보유 공룡이 늘거나(부화) 보상을 받으면 바로 다시 계산한다.
 * 카탈로그는 바뀌지 않는 데이터라 처음 한 번만 읽는다.
 */
class ObserveCollectionRewardsUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val collectionRewardRepository: CollectionRewardRepository,
) {
    operator fun invoke(): Flow<List<CollectionStatus>> = flow {
        val catalog = catalogRepository.getAll()
        emitAll(
            combine(ownedDinosaurRepository.ownedDinosaurs, collectionRewardRepository.claimedRewardIds) { owned, claimed ->
                CollectionRules.statuses(GameConfig.Collections.ALL, catalog, owned, claimed)
            },
        )
    }.distinctUntilChanged()
}

/**
 * 컬렉션 보상 받기 (FN-DOCK-004). 한 트랜잭션에서 조건 다시 확인 → 수령 표시(조건부 UPDATE, D-030) → 보상 지급.
 *
 * - 화면이 보낸 "받을 수 있어요" 를 믿지 않고 지금 보유 공룡으로 다시 계산한다(D-154).
 * - 수령 표시는 "아직 안 받았을 때만" 바뀌는 한 문장이라 [보상 받기] 를 연타해도 한 번만 받는다.
 * - 지급이 실패하면 수령 표시도 함께 되돌린다 → 받지 못했는데 [수령 완료] 가 되는 일이 없다.
 * - 알 보상은 획득 경로 REWARD 로 기록한다.
 */
class ClaimCollectionRewardUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val collectionRewardRepository: CollectionRewardRepository,
    private val grantReward: GrantRewardUseCase,
    private val clock: Clock,
) {
    suspend operator fun invoke(rewardId: String): ClaimCollectionResult {
        val def = GameConfig.Collections.ALL.firstOrNull { it.id == rewardId } ?: return ClaimCollectionResult.NotFound
        val catalog = catalogRepository.getAll()
        return transactionRunner {
            val ownedIds = CollectionRules.ownedSpeciesIds(catalog, ownedDinosaurRepository.getAll())
            val (current, target) = CollectionRules.progress(def.condition, catalog, ownedIds)
            val status = CollectionStatus(def = def, current = current, target = target, claimed = false)
            when {
                !status.isComplete -> ClaimCollectionResult.NotReady
                !collectionRewardRepository.claim(rewardId, clock.nowMillis()) -> ClaimCollectionResult.AlreadyClaimed
                else -> {
                    grantReward(def.reward, EggSource.REWARD)
                    ClaimCollectionResult.Claimed(def.reward)
                }
            }
        }
    }
}
