package com.dinohatchery.domain.model

/**
 * 도감 칩 필터 (FN-DOCK-003, 2.1.2). 칸마다 null = "전체"(기본값).
 *
 * - 시대·식성·등급 조건은 AND 로 묶는다(고른 조건을 모두 만족하는 공룡만).
 * - 결정: 한 칸에서는 하나만 고른다(전체 / 하나). 아이가 "트라이아스기이면서 쥐라기" 같은 조합을 헷갈리지 않게.
 * - 결정: 식성은 [DinosaurSpecies.diet] 만 본다(D-024: "초식(추정)" 의 괄호 설명은 필터에 쓰지 않는다).
 * - 결정: 아직 못 만난 공룡도 조건에 맞으면 실루엣 그대로 보여 준다 → "백악기 공룡 17마리 중 몇 마리를 모았나" 를
 *   볼 수 있다(컬렉션 보상 FN-DOCK-004 의 목표와 같다). 이름은 여전히 "???" 다.
 */
data class DexFilter(
    val period: Period? = null,
    val diet: Diet? = null,
    val grade: EggGrade? = null,
) {
    /** 아무 조건도 고르지 않았다(전체). */
    val isAll: Boolean get() = period == null && diet == null && grade == null

    fun matches(species: DinosaurSpecies): Boolean =
        (period == null || species.period == period) &&
            (diet == null || species.diet == diet) &&
            (grade == null || species.grade == grade)

    /**
     * 시대 칩을 눌렀다. null = [전체] 칩.
     * 결정: 이미 고른 칩을 다시 누르면 그 칸은 [전체] 로 돌아간다(아이가 [전체] 칩을 못 찾아도 되돌릴 수 있다).
     */
    fun togglePeriod(value: Period?): DexFilter = copy(period = toggled(period, value))

    fun toggleDiet(value: Diet?): DexFilter = copy(diet = toggled(diet, value))

    fun toggleGrade(value: EggGrade?): DexFilter = copy(grade = toggled(grade, value))

    private fun <T> toggled(current: T?, pressed: T?): T? = if (pressed == current) null else pressed
}

/** 필터에 맞는 칸만, 도감 번호 순 그대로. */
fun Dex.filtered(filter: DexFilter): List<DexEntry> =
    if (filter.isAll) entries else entries.filter { filter.matches(it.species) }

/** 칸 목록의 수집 현황(필터 결과의 "N마리 중 M마리"). */
fun List<DexEntry>.progress(): CollectionProgress =
    CollectionProgress(discovered = count { it.isDiscovered }, total = size)
