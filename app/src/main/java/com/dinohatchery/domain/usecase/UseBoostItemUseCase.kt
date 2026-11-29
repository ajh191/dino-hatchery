package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.logic.BoostItemRules
import com.dinohatchery.domain.logic.HatchingEngine
import com.dinohatchery.domain.model.IncubatorProgress
import com.dinohatchery.domain.model.ItemType
import javax.inject.Inject

/** 가속 아이템 사용 결과 (FN-MAIN-004). */
sealed interface UseItemResult {
    /** 아이템 1개를 쓰고 [progress] 가 됐다(DB 에 저장됨). */
    data class Used(val type: ItemType, val progress: IncubatorProgress) : UseItemResult

    /** 수량이 0 이라 쓰지 않았다 → 화면은 "상점에서 구매할까요?" 를 띄운다. */
    data object NotEnough : UseItemResult

    /** 자동 망치가 이미 작동 중이라 쓰지 않았다(아이템을 낭비하지 않게). */
    data object AutoHammerAlreadyActive : UseItemResult

    /** 다 깬 알이라 쓰지 않았다(곧 부화한다). */
    data object AlreadyComplete : UseItemResult

    /** 부화대가 비었거나 다른 알로 바뀌었다. */
    data object NoEgg : UseItemResult
}

/**
 * 부화대 알에 가속 아이템을 쓴다 (FN-MAIN-004). 한 트랜잭션에서:
 * 화면 메모리 진행과 DB 를 합침 → 자동 망치를 지금까지 정산 → 아이템 1개 조건부 차감 → 효과 적용 → 저장.
 *
 * - 자동 망치: 지금부터 60초 동안 켠다(시작·종료 시각 저장). 이미 작동 중이면 쓰지 않는다.
 * - 부화 물약: 남은 탭의 30%(최소 1)를 바로 깎는다.
 * - 부화 망치: 200탭을 바로 깎는다.
 *
 * 결정: 메모리 진행([memory])을 함께 받아 같은 트랜잭션에서 합친다 → 디바운스 저장 전의 사용자 탭을 잃지 않고,
 * 물약 30% 도 화면에 보이던 남은 탭 기준으로 계산된다. 아이템을 쓰지 않은 경우에도 합친 진행은 저장한다.
 *
 * @throws IllegalArgumentException 간식(16절)일 때. 간식은 부화 가속 아이템이 아니다(화면 버그).
 */
class UseBoostItemUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val incubatorRepository: IncubatorRepository,
    private val itemRepository: ItemRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        type: ItemType,
        eggId: Long,
        memory: IncubatorProgress? = null,
    ): UseItemResult {
        require(!type.isSnack) { "$type 은 부화 가속 아이템이 아니에요" }
        return useInTransaction(type, eggId, memory)
    }

    private suspend fun useInTransaction(
        type: ItemType,
        eggId: Long,
        memory: IncubatorProgress?,
    ): UseItemResult = transactionRunner {
        val incubator = incubatorRepository.get()
        val db = incubator?.takeIf { it.eggId == eggId }?.progressSnapshot()
        if (incubator == null || db == null) return@transactionRunner UseItemResult.NoEgg

        val now = clock.nowMillis()
        val merged = memory
            ?.takeIf { it.progress.totalTaps == db.progress.totalTaps }
            ?.let { AutoHammerEngine.merge(db, it) }
            ?: db
        val current = AutoHammerEngine.settle(merged, now)

        val result: UseItemResult
        val after: IncubatorProgress
        when {
            current.progress.isComplete -> {
                result = UseItemResult.AlreadyComplete
                after = current
            }
            type == ItemType.AUTO_HAMMER && current.autoHammer != null -> {
                result = UseItemResult.AutoHammerAlreadyActive
                after = current
            }
            !itemRepository.consume(type, GameConfig.Accelerator.ITEMS_PER_USE) -> {
                result = UseItemResult.NotEnough
                after = current
            }
            else -> {
                after = applyItem(type, current, now)
                result = UseItemResult.Used(type, after)
            }
        }
        if (after != db) incubatorRepository.save(incubator.withProgress(after))
        result
    }

    private fun applyItem(type: ItemType, current: IncubatorProgress, now: Long): IncubatorProgress {
        val instant = BoostItemRules.instantTaps(type, current.progress.remainingTaps)
        return if (instant == null) {
            // 자동 망치: 지금부터 정산한다(이전 자동 망치는 이미 끝났다).
            current.copy(autoHammer = AutoHammerEngine.windowStartingAt(now), settledAt = now)
        } else {
            current.copy(progress = HatchingEngine.applyTaps(current.progress, instant).after)
        }
    }
}
