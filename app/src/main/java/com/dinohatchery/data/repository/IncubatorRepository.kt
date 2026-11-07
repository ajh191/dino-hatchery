package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.Incubator
import kotlinx.coroutines.flow.Flow

/**
 * 부화대 저장소. 결정: 탭 차감·자동 망치·부화 판정 규칙은 UseCase 가 계산하고,
 * 저장소는 계산된 상태 전체를 저장([save])만 한다(탭마다 쓰지 않고 디바운스 후 저장, FN-SYS-001).
 */
interface IncubatorRepository {
    /** 초기 데이터 시드 전에는 아무것도 내보내지 않는다. */
    val incubator: Flow<Incubator>

    suspend fun get(): Incubator?

    suspend fun save(incubator: Incubator)
}
