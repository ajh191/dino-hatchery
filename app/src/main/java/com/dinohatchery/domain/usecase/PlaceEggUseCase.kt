package com.dinohatchery.domain.usecase

import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.HatchingEngine
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.PlaceEggResult
import javax.inject.Inject

/**
 * 보유 알을 부화대에 올린다 (1.2.1). 부화대가 비어 있을 때만 올릴 수 있고, 진행 중인 알은 내릴 수 없다.
 */
class PlaceEggUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val incubatorRepository: IncubatorRepository,
    private val eggRepository: EggRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(eggId: Long): PlaceEggResult = transactionRunner {
        val incubator = incubatorRepository.get()
        val egg = eggRepository.get(eggId)
        when {
            incubator != null && !incubator.isEmpty -> PlaceEggResult.INCUBATOR_BUSY
            egg == null -> PlaceEggResult.EGG_NOT_FOUND
            else -> {
                val progress = HatchingEngine.newProgress(egg.grade)
                incubatorRepository.save(
                    Incubator(
                        eggId = egg.eggId,
                        grade = egg.grade,
                        totalTaps = progress.totalTaps,
                        remainingTaps = progress.remainingTaps,
                        autoHammerStartAt = null,
                        autoHammerEndAt = null,
                        lastSettledAt = clock.nowMillis(),
                    ),
                )
                PlaceEggResult.PLACED
            }
        }
    }
}
