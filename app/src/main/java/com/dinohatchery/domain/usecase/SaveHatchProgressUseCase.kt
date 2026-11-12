package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.model.IncubatorProgress
import javax.inject.Inject

/**
 * 메모리에서 센 탭 진행을 DB 에 반영한다 (FN-SYS-001: 300ms 디바운스 + ON_STOP).
 *
 * 결정: 남은 탭은 줄어들기만 한다. 저장하려는 값이 DB 값보다 크면(늦게 도착한 오래된 저장 등) 무시한다.
 * 부화대 알이 바뀌었으면(부화 완료 후 늦은 저장 등) 역시 무시한다.
 * 자동 망치가 켜져 있으면 두 값의 정산 시각을 맞춘 뒤 비교한다([AutoHammerEngine.merge]).
 *
 * @return 실제로 저장했으면 true.
 */
class SaveHatchProgressUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val incubatorRepository: IncubatorRepository,
) {
    /** 남은 탭만 저장한다(정산 시각·자동 망치는 DB 값 그대로). */
    suspend operator fun invoke(eggId: Long, remainingTaps: Int): Boolean = save(eggId) { db ->
        db.copy(progress = db.progress.copy(remainingTaps = remainingTaps.coerceIn(0, db.progress.totalTaps)))
    }

    /** 화면 메모리의 진행(사용자 탭 + 화면에서 정산한 자동 망치 탭)을 저장한다. */
    suspend operator fun invoke(eggId: Long, progress: IncubatorProgress): Boolean = save(eggId) { progress }

    private suspend fun save(
        eggId: Long,
        memoryOf: (db: IncubatorProgress) -> IncubatorProgress,
    ): Boolean = transactionRunner {
        val incubator = incubatorRepository.get()
        val db = incubator?.takeIf { it.eggId == eggId }?.progressSnapshot()
        val memory = db?.let(memoryOf)
        if (incubator == null || db == null || memory == null || memory.progress.totalTaps != db.progress.totalTaps) {
            return@transactionRunner false
        }
        val merged = AutoHammerEngine.merge(db, memory)
        if (merged == db) {
            false
        } else {
            incubatorRepository.save(incubator.withProgress(merged))
            true
        }
    }
}
