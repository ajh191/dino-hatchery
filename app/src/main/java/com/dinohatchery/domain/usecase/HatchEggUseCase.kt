package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.HatchingEngine
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Incubator
import javax.inject.Inject
import kotlin.random.Random

/**
 * 부화 완료 처리 (FN-MAIN-003). 한 트랜잭션에서:
 * 공룡 결정(같은 등급 풀에서 균등 랜덤) → 도감 등록(신규) 또는 보유 수 +1 과 환급(중복) → 알 삭제 → 부화대 비우기.
 *
 * - 공룡 결정 시점은 이 함수가 불린 "부화 완료 순간" 이다. 미리 정해 두지 않는다.
 * - DB 의 남은 탭이 0 이어야 부화한다. 화면은 메모리 진행을 먼저 저장한 뒤 부른다.
 * - [eggId] 로 어떤 알을 부화시키는지 확인하므로, 두 번 불려도 두 번째는 [HatchResult.NoEgg] 다.
 * - 부화하면 미션 이벤트(EggHatched)를 보낸다(FN-ECON-002).
 * - 처음 만난 공룡은 호감도 하트 1 로 시작한다(16-1). 중복 부화는 호감도에 영향이 없다.
 */
class HatchEggUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val incubatorRepository: IncubatorRepository,
    private val eggRepository: EggRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val affectionRepository: AffectionRepository,
    private val catalogRepository: DinosaurCatalogRepository,
    private val grantReward: GrantRewardUseCase,
    private val clock: Clock,
    private val random: Random,
    private val gameEventBus: GameEventBus,
) {
    suspend operator fun invoke(eggId: Long): HatchResult {
        // 결정: 에셋 파일 읽기(IO)가 DB 트랜잭션을 붙잡지 않도록 카탈로그는 트랜잭션 밖에서 먼저 읽는다(캐시됨).
        val catalog = catalogRepository.getAll()
        val result = transactionRunner { hatchInTransaction(eggId, catalog) }
        if (result is HatchResult.Hatched) gameEventBus.send(GameEvent.EggHatched)
        return result
    }

    private suspend fun hatchInTransaction(eggId: Long, catalog: List<DinosaurSpecies>): HatchResult {
        val incubator = incubatorRepository.get()
        val grade = incubator?.grade
        if (incubator == null || incubator.eggId != eggId || grade == null) return HatchResult.NoEgg
        if (incubator.remainingTaps > 0) return HatchResult.NotReady

        val pool = HatchingEngine.speciesPool(catalog, grade)
        check(pool.isNotEmpty()) { "$grade 등급 공룡이 카탈로그에 없어요" }
        val species = pool[random.nextInt(pool.size)]

        val now = clock.nowMillis()
        val colorVariant = eggRepository.get(eggId)?.colorVariant ?: 0
        val added = ownedDinosaurRepository.addOne(species.id, now)
        val refund = if (added.isNew) {
            affectionRepository.ensureStarted(species.id)
            null
        } else {
            GameConfig.DuplicateRefund.forGrade(grade).also { grantReward(it, EggSource.REWARD) }
        }

        eggRepository.remove(eggId)
        incubatorRepository.save(Incubator.empty(now))

        return HatchResult.Hatched(
            species = species,
            isNew = added.isNew,
            ownedCount = added.count,
            refund = refund,
            eggColorVariant = colorVariant,
        )
    }
}
