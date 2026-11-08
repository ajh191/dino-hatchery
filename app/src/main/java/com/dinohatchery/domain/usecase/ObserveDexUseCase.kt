package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.domain.model.Dex
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 도감 구독 (FN-DOCK-001·002). 보유 공룡(Room Flow)이 바뀔 때마다 새 [Dex] 를 내보낸다
 * → 부화로 공룡이 등록되는 순간 도감 목록·수집률·상세 화면이 함께 바뀐다.
 * 카탈로그는 바뀌지 않는 데이터라 처음 한 번만 읽는다(저장소에서 캐시됨).
 */
class ObserveDexUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
) {
    operator fun invoke(): Flow<Dex> = flow {
        val catalog = catalogRepository.getAll()
        emitAll(ownedDinosaurRepository.ownedDinosaurs.map { owned -> Dex.of(catalog, owned) })
    }.distinctUntilChanged()
}
