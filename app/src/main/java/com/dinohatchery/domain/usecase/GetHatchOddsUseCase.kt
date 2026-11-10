package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.logic.HatchingEngine
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchOdds
import javax.inject.Inject

/**
 * 등급별로 나올 수 있는 공룡과 확률 (명세 9절 확률 공개). 등급 순서(일반 → 희귀 → 전설)대로 돌려준다.
 * [HatchEggUseCase] 와 같은 [HatchingEngine.speciesPool] 을 써서 보여 주는 확률과 실제 부화가 어긋나지 않는다.
 */
class GetHatchOddsUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
) {
    suspend operator fun invoke(): List<HatchOdds> {
        val catalog = catalogRepository.getAll()
        return EggGrade.entries.map { grade -> HatchOdds(grade, HatchingEngine.speciesPool(catalog, grade)) }
    }
}
