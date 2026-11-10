package com.dinohatchery.domain.model

/**
 * 한 등급의 알에서 나올 수 있는 공룡과 확률 (명세 9절 확률 공개, FN-SHOP-001).
 * 부화(FN-MAIN-003)는 [species] 중 하나를 균등 랜덤으로 고르므로 한 마리당 확률은 모두 1 / [speciesCount] 다.
 * 상점에 보여 주는 목록과 실제 부화가 같은 풀을 쓰도록 둘 다 HatchingEngine.speciesPool 로 만든다.
 */
data class HatchOdds(
    val grade: EggGrade,
    val species: List<DinosaurSpecies>,
) {
    val speciesCount: Int get() = species.size

    /** 한 마리가 나올 확률(%). 풀이 비어 있으면 0. */
    val chancePercentEach: Double get() = if (species.isEmpty()) 0.0 else FULL_PERCENT / species.size

    private companion object {
        const val FULL_PERCENT = 100.0
    }
}
