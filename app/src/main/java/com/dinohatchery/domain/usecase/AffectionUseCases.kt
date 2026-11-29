package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.core.time.GameDay
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.affection.AffectionCalculator
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.AffectionChange
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.domain.model.SnackReaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

/**
 * 명세 16절: 트랜잭션 안에서 호감도를 더하고, 단계가 오르면 다이아를 바로 준다.
 * 결정(D-292): 단계 보상 기록(rewardedLevel)과 다이아 지급이 같은 트랜잭션에 있다 → 지급이 실패하면 기록도 되돌아가고,
 * 기록이 남았으면 다이아도 들어가 있다(중복 지급·누락 없음). 반드시 [TransactionRunner] 블록 안에서 부른다.
 */
class AffectionGranter @Inject constructor(
    private val affectionRepository: AffectionRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val walletRepository: WalletRepository,
) {
    /** 보유한 공룡인지(미획득 공룡은 호감도가 없다). */
    suspend fun isOwned(speciesId: String): Boolean =
        ownedDinosaurRepository.getAll().any { it.speciesId == speciesId && it.count > 0 }

    /** 지금 호감도. 기록이 없는 보유 공룡은 하트 1. */
    suspend fun current(speciesId: String): Affection = affectionRepository.get(speciesId) ?: Affection.initial(speciesId)

    suspend fun gain(current: Affection, points: Int): AffectionChange {
        val change = AffectionCalculator.add(current, points)
        if (change.after != current) affectionRepository.save(change.after)
        if (change.diamonds > 0) walletRepository.earn(CurrencyAmount(Currency.DIAMOND, change.diamonds))
        return change
    }
}

/** 쓰다듬기 결과. */
sealed interface PetResult {
    /** 쓰다듬었다. 하트 5 면 [AffectionChange.gained] = 0 이고 오늘 횟수도 쓰지 않는다. [usedToday] = 오늘 쓴 횟수. */
    data class Petted(val change: AffectionChange, val usedToday: Int) : PetResult

    /** 오늘 3번을 다 썼다 → "내일 또 쓰다듬어 줘요!" */
    data object LimitReached : PetResult

    data object NotOwned : PetResult
}

/**
 * 16-2 쓰다듬기: 호감도 +1, 모든 공룡을 합쳐 하루 3번(기기 로컬 자정 초기화). 한 트랜잭션에서 횟수 + 호감도 + 단계 보상.
 * 결정(D-289): 하트 5 공룡은 쓰다듬어도 오늘 횟수를 쓰지 않는다(점수가 더 오르지 않으니 다른 친구에게 쓸 수 있게).
 * 쓰다듬는 연출과 소리는 그대로 나온다.
 */
class PetDinosaurUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val affectionRepository: AffectionRepository,
    private val granter: AffectionGranter,
    private val gameEventBus: GameEventBus,
    private val clock: Clock,
) {
    suspend operator fun invoke(speciesId: String): PetResult {
        val dateKey = GameDay.todayKey(clock)
        val result = transactionRunner {
            if (!granter.isOwned(speciesId)) return@transactionRunner PetResult.NotOwned
            val current = granter.current(speciesId)
            val used = affectionRepository.getPetCount(dateKey)
            if (current.isMaxed) return@transactionRunner PetResult.Petted(AffectionCalculator.add(current, 0), used)
            if (!AffectionCalculator.canPet(used)) return@transactionRunner PetResult.LimitReached
            affectionRepository.setPetCount(dateKey, used + 1)
            PetResult.Petted(granter.gain(current, GameConfig.Affection.PET_POINTS), used + 1)
        }
        if (result is PetResult.Petted) gameEventBus.send(GameEvent.AffectionGained(AffectionSource.PET, listOf(result.change)))
        return result
    }
}

/** 오늘 쓰다듬은 횟수(모든 공룡 합쳐서). 자정이 지나면 0 으로 바뀐다. */
class ObservePetCountUseCase @Inject constructor(
    private val affectionRepository: AffectionRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<Int> =
        GameDay.observeToday(clock).flatMapLatest { affectionRepository.petCount(GameDay.keyOf(it)) }
}

/** 간식 주기 결과. */
sealed interface FeedSnackResult {
    /** 먹었다 → 간식 1개를 쓰고 호감도가 올랐다. */
    data class Ate(val snack: Snack, val change: AffectionChange) : FeedSnackResult

    /** 식성에 맞지 않아 먹지 않았다. 간식·호감도 그대로. [favorite] = 좋아하는 간식. */
    data class Refused(val snack: Snack, val favorite: Snack) : FeedSnackResult

    /** 그 간식이 없다 → [상점에서 사기]. */
    data object NoSnack : FeedSnackResult

    /** 이미 하트 5 → 간식을 쓰지 않는다. */
    data object AlreadyMaxed : FeedSnackResult

    data object NotOwned : FeedSnackResult
}

/**
 * 16-2 간식 주기: 식성에 맞으면 +3(잡식은 열매 +3, 나뭇잎·고기 +2), 안 맞으면 먹지 않는다(간식 그대로).
 * 한 트랜잭션에서 간식 1개 쓰기 + 호감도 + 단계 보상. 간식은 횟수 제한이 없다.
 * 결정(D-289): 하트 5 공룡에게는 간식을 쓰지 않는다(점수가 더 오르지 않아 골드만 버리게 된다).
 */
class FeedSnackUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val catalogRepository: DinosaurCatalogRepository,
    private val itemRepository: ItemRepository,
    private val granter: AffectionGranter,
    private val gameEventBus: GameEventBus,
) {
    suspend operator fun invoke(speciesId: String, snack: Snack): FeedSnackResult {
        // 카탈로그(앱 내장 파일)는 트랜잭션 밖에서 읽는다(캐시됨, HatchEggUseCase 와 같은 이유).
        val species = catalogRepository.getAll().firstOrNull { it.id == speciesId } ?: return FeedSnackResult.NotOwned
        val result = transactionRunner {
            if (!granter.isOwned(speciesId)) return@transactionRunner FeedSnackResult.NotOwned
            val current = granter.current(speciesId)
            if (current.isMaxed) return@transactionRunner FeedSnackResult.AlreadyMaxed
            when (val reaction = AffectionCalculator.snackReaction(species.diet, snack)) {
                is SnackReaction.Refuses -> FeedSnackResult.Refused(snack, reaction.favorite)
                is SnackReaction.Eats -> {
                    if (!itemRepository.consume(snack.item, GameConfig.Affection.SNACKS_PER_FEED)) {
                        return@transactionRunner FeedSnackResult.NoSnack
                    }
                    FeedSnackResult.Ate(snack, granter.gain(current, reaction.points))
                }
            }
        }
        when (result) {
            is FeedSnackResult.Ate -> gameEventBus.send(GameEvent.AffectionGained(AffectionSource.SNACK, listOf(result.change)))
            is FeedSnackResult.Refused -> gameEventBus.send(GameEvent.SnackRefused(speciesId, snack))
            else -> Unit
        }
        return result
    }
}

/**
 * 16-2 함께 놀기: 러닝·운석을 그 공룡으로 끝내거나 탐험에서 돌아오면 호감도가 오른다(AffectionTracker 가 부른다).
 * 보유하지 않은 공룡(디버그 메뉴로 고른 공룡 등)은 건너뛴다. 같은 공룡이 두 번 들어와도 한 번만 더한다.
 * @return 반영한 변화. 비어 있지 않으면 [GameEvent.AffectionGained] 를 보낸다.
 */
class GrantPlayAffectionUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val granter: AffectionGranter,
    private val gameEventBus: GameEventBus,
) {
    suspend operator fun invoke(speciesIds: List<String>, points: Int, source: AffectionSource): List<AffectionChange> {
        val changes = transactionRunner {
            speciesIds.distinct()
                .filter { granter.isOwned(it) }
                .map { granter.gain(granter.current(it), points) }
        }
        if (changes.isNotEmpty()) gameEventBus.send(GameEvent.AffectionGained(source, changes))
        return changes
    }
}
