package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.TransactionRunner
import javax.inject.Inject

/**
 * 메모리에서 센 탭 진행을 DB 에 반영한다 (FN-SYS-001: 300ms 디바운스 + ON_STOP).
 *
 * 결정: 남은 탭은 줄어들기만 한다. 저장하려는 값이 DB 값보다 크면(늦게 도착한 오래된 저장 등) 무시한다.
 * 부화대 알이 바뀌었으면(부화 완료 후 늦은 저장 등) 역시 무시한다.
 *
 * @return 실제로 저장했으면 true.
 */
class SaveHatchProgressUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val incubatorRepository: IncubatorRepository,
) {
    suspend operator fun invoke(eggId: Long, remainingTaps: Int): Boolean = transactionRunner {
        val incubator = incubatorRepository.get()
        val target = remainingTaps.coerceAtLeast(0)
        if (incubator == null || incubator.eggId != eggId || target >= incubator.remainingTaps) {
            false
        } else {
            incubatorRepository.save(incubator.copy(remainingTaps = target))
            true
        }
    }
}
