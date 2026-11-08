package com.dinohatchery.domain.model

/**
 * 도감 한 칸 (FN-DOCK-001). [number] 는 1부터 시작하는 도감 번호(dinosaurs.json 순서).
 * [ownedCount] 가 0 이면 아직 부화시키지 못한 공룡이다.
 */
data class DexEntry(
    val number: Int,
    val species: DinosaurSpecies,
    val ownedCount: Int,
) {
    val isDiscovered: Boolean get() = ownedCount > 0
}

/**
 * 수집 현황 "12 / 30마리 (40%)" (2.1.1).
 * 결정: 퍼센트는 버림한다(29/30 = 96%) → 100% 는 전부 모았을 때만 보인다.
 */
data class CollectionProgress(
    val discovered: Int,
    val total: Int,
) {
    val percent: Int get() = if (total <= 0) 0 else discovered * PERCENT / total

    private companion object {
        const val PERCENT = 100
    }
}

/** 도감 전체: 카탈로그 순서의 칸 목록 + 수집 현황. */
data class Dex(val entries: List<DexEntry>) {

    val progress: CollectionProgress =
        CollectionProgress(discovered = entries.count { it.isDiscovered }, total = entries.size)

    fun entry(speciesId: String): DexEntry? = entries.firstOrNull { it.species.id == speciesId }

    companion object {
        /**
         * 카탈로그(정적) + 보유 공룡(DB)으로 도감을 만든다.
         * 결정: 카탈로그에 없는 보유 기록(예: 나중에 빠진 종)은 도감·수집률에 넣지 않는다.
         */
        fun of(catalog: List<DinosaurSpecies>, owned: List<OwnedDinosaur>): Dex {
            val countById = owned.associate { it.speciesId to it.count }
            return Dex(
                catalog.mapIndexed { index, species ->
                    DexEntry(
                        number = index + 1,
                        species = species,
                        ownedCount = (countById[species.id] ?: 0).coerceAtLeast(0),
                    )
                },
            )
        }
    }
}
