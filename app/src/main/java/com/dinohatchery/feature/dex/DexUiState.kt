package com.dinohatchery.feature.dex

import com.dinohatchery.core.designsystem.ability.AbilitySummaryUi
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.DexEntry
import com.dinohatchery.domain.model.DexFilter
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.filtered
import com.dinohatchery.domain.model.progress

/** 2.1.3 도감 그리드의 카드 한 장. */
sealed interface DexCardUi {
    /** 공룡 id = 도트 그림 id. 미획득이면 같은 그림을 검은 실루엣으로 그린다 (FN-DOCK-001). */
    val speciesId: String
    val number: Int

    /** 부화시킨 공룡: 숨 쉬는 도트 그림 + 이름 + 등급 테두리 (+ 우리나라 공룡 리본). */
    data class Discovered(
        override val speciesId: String,
        override val number: Int,
        val name: String,
        val grade: EggGrade,
        val isKorean: Boolean = false,
    ) : DexCardUi

    /**
     * 아직 못 만난 공룡: 실루엣 + "???". 결정: 이름·등급은 아예 들고 있지 않는다 → 화면에 새어 나갈 수 없다.
     * 결정(D-214): 우리나라 공룡 리본도 미획득 카드에는 붙이지 않는다(미획득 힌트는 시대뿐, 명세 2.2 ※).
     */
    data class Locked(
        override val speciesId: String,
        override val number: Int,
    ) : DexCardUi
}

/**
 * 2.1 도감 메인 화면 상태.
 * @param progress 도감 전체 수집 현황(필터와 상관없이 상단에 늘 같은 값, 2.1.1).
 * @param filter 고른 칩 (FN-DOCK-003). 기본값 = 전체.
 * @param cards 필터에 맞는 카드만, 도감 번호 순.
 * @param filteredProgress 필터에 맞는 공룡 중 모은 수("4마리 중에 2마리").
 * @param claimableRewardCount 지금 받을 수 있는 도감 보상 수(FN-DOCK-004). 0 보다 크면 [도감 보상] 버튼에 숫자 뱃지.
 * @param quizRemainingCount 오늘의 퀴즈 남은 문제 수(FN-ECON-001). null 이면 아직 불러오는 중(뱃지 없음).
 */
data class DexUiState(
    val isLoading: Boolean = true,
    val progress: CollectionProgress = CollectionProgress(discovered = 0, total = 0),
    val filter: DexFilter = DexFilter(),
    val cards: List<DexCardUi> = emptyList(),
    val filteredProgress: CollectionProgress = CollectionProgress(discovered = 0, total = 0),
    val claimableRewardCount: Int = 0,
    val quizRemainingCount: Int? = null,
) {
    /** 불러왔는데 조건에 맞는 공룡이 하나도 없다 → 빈 결과 안내. */
    val isFilterResultEmpty: Boolean get() = !isLoading && cards.isEmpty()
}

fun Dex.toUiState(filter: DexFilter = DexFilter()): DexUiState {
    val matched = filtered(filter)
    return DexUiState(
        isLoading = false,
        progress = progress,
        filter = filter,
        cards = matched.map { it.toCardUi() },
        filteredProgress = matched.progress(),
    )
}

/** 도감 메인 → ViewModel. 칩의 null 값 = [전체] 칩. */
sealed interface DexUiEvent {
    data class PeriodChipClicked(val period: Period?) : DexUiEvent
    data class DietChipClicked(val diet: Diet?) : DexUiEvent
    data class GradeChipClicked(val grade: EggGrade?) : DexUiEvent

    /** 빈 결과 안내의 [모두 보기]: 모든 칸을 전체로. */
    data object ClearFilters : DexUiEvent
}

fun DexEntry.toCardUi(): DexCardUi = if (isDiscovered) {
    DexCardUi.Discovered(
        speciesId = species.id,
        number = number,
        name = species.nameKo,
        grade = species.grade,
        isKorean = species.isKorean,
    )
} else {
    DexCardUi.Locked(speciesId = species.id, number = number)
}

/** 2.2 공룡 상세 화면 상태. */
sealed interface DexDetailUiState {
    data object Loading : DexDetailUiState

    /** 도감에 없는 id (예: 나중에 빠진 종). */
    data object NotFound : DexDetailUiState

    /**
     * 부화시킨 공룡: 모든 생태 정보를 보여 준다 (FN-DOCK-002).
     * @param ability "미니게임 능력" 칸(명세 12-2). 능력 정보를 읽지 못했으면 null(칸을 그리지 않는다).
     */
    data class Discovered(
        val number: Int,
        val species: DinosaurSpecies,
        val ownedCount: Int,
        val ability: AbilitySummaryUi? = null,
    ) : DexDetailUiState

    /** 미획득 공룡: 실루엣 + 시대만 힌트로 공개 (2.2 ※). 다른 정보는 들고 있지 않는다. */
    data class Locked(
        val number: Int,
        val speciesId: String,
        val periodDetail: String,
    ) : DexDetailUiState
}

/** 결정: 미획득 공룡의 능력은 상태에 싣지도 않는다(화면은 "???" 만 그린다, 명세 12-2). */
fun DexEntry?.toDetailUiState(ability: AbilitySummaryUi? = null): DexDetailUiState = when {
    this == null -> DexDetailUiState.NotFound
    isDiscovered -> DexDetailUiState.Discovered(number = number, species = species, ownedCount = ownedCount, ability = ability)
    else -> DexDetailUiState.Locked(number = number, speciesId = species.id, periodDetail = species.periodDetail)
}

/** 상세 화면 → ViewModel. */
sealed interface DexDetailUiEvent {
    /** 공룡 그림을 눌렀다 → 울음소리 (바운스는 화면이 직접 그린다). */
    data object ImageTapped : DexDetailUiEvent
}
