package com.dinohatchery.feature.dex

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.ability.AbilitySummaryUi
import com.dinohatchery.domain.affection.AffectionCalculator
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.DexEntry
import com.dinohatchery.domain.model.DexFilter
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.Snack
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
        /** 호감도 하트 단계(16-5 카드의 작은 하트). */
        val affectionLevel: Int = GameConfig.Affection.START_LEVEL,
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

/** @param affections 기록이 있는 공룡의 호감도. 기록이 없는 보유 공룡은 하트 1. */
fun Dex.toUiState(filter: DexFilter = DexFilter(), affections: Map<String, Affection> = emptyMap()): DexUiState {
    val matched = filtered(filter)
    return DexUiState(
        isLoading = false,
        progress = progress,
        filter = filter,
        cards = matched.map { it.toCardUi(affections[it.species.id]?.level) },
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

fun DexEntry.toCardUi(affectionLevel: Int? = null): DexCardUi = if (isDiscovered) {
    DexCardUi.Discovered(
        speciesId = species.id,
        number = number,
        name = species.nameKo,
        grade = species.grade,
        isKorean = species.isKorean,
        affectionLevel = affectionLevel ?: GameConfig.Affection.START_LEVEL,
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
     * @param affection 호감도 게이지(16-5).
     * @param facts 재미있는 이야기 3개. 하트 단계가 모자란 이야기는 자물쇠(내용을 들고 있지 않는다, 16-4).
     * @param petsUsedToday 오늘 쓰다듬은 횟수(모든 공룡 합쳐서).
     * @param snacks 간식 보유 수량. 불러오기 전에는 비어 있다.
     * @param dialog 간식 고르기·안내 팝업. [reaction] 은 공룡 그림의 짧은 반응 연출(쓰다듬기·먹기·고개 젓기).
     * @param isBusy 쓰다듬기·간식 주기를 저장하는 중(연타는 한 번만).
     */
    data class Discovered(
        val number: Int,
        val species: DinosaurSpecies,
        val ownedCount: Int,
        val ability: AbilitySummaryUi? = null,
        val affection: AffectionUi = AffectionUi.of(Affection.initial(species.id)),
        val facts: List<FactUi> = factsFor(species, affection.level),
        val petsUsedToday: Int = 0,
        val snacks: Map<Snack, Int> = emptyMap(),
        val dialog: DexDetailDialog? = null,
        val reaction: DinoReaction? = null,
        val isBusy: Boolean = false,
    ) : DexDetailUiState {
        val petsPerDay: Int get() = GameConfig.Affection.PETS_PER_DAY

        /** 오늘 쓰다듬기를 다 썼다(하트 5 친구는 횟수 없이 쓰다듬을 수 있다). */
        val petsDone: Boolean get() = !affection.isMaxed && !AffectionCalculator.canPet(petsUsedToday)
    }

    /** 미획득 공룡: 실루엣 + 시대만 힌트로 공개 (2.2 ※). 다른 정보는 들고 있지 않는다. */
    data class Locked(
        val number: Int,
        val speciesId: String,
        val periodDetail: String,
    ) : DexDetailUiState
}

/**
 * 결정: 미획득 공룡의 능력은 상태에 싣지도 않는다(화면은 "???" 만 그린다, 명세 12-2). 호감도도 보유 공룡에만 있다(16-1).
 * @param affection 기록이 없으면(보유 공룡) 하트 1.
 */
fun DexEntry?.toDetailUiState(
    ability: AbilitySummaryUi? = null,
    affection: Affection? = null,
    petsUsedToday: Int = 0,
    snacks: Map<Snack, Int> = emptyMap(),
): DexDetailUiState = when {
    this == null -> DexDetailUiState.NotFound
    isDiscovered -> {
        val shown = AffectionUi.of(affection ?: Affection.initial(species.id))
        DexDetailUiState.Discovered(
            number = number,
            species = species,
            ownedCount = ownedCount,
            ability = ability,
            affection = shown,
            facts = factsFor(species, shown.level),
            petsUsedToday = petsUsedToday,
            snacks = snacks,
        )
    }
    else -> DexDetailUiState.Locked(number = number, speciesId = species.id, periodDetail = species.periodDetail)
}

/** 상세 화면 → ViewModel. */
sealed interface DexDetailUiEvent {
    /** 공룡 그림을 눌렀다 → 울음소리 (바운스는 화면이 직접 그린다). */
    data object ImageTapped : DexDetailUiEvent

    /** [쓰다듬기] 를 눌렀거나 공룡을 손가락으로 문질렀다 (16-2). */
    data object PetClicked : DexDetailUiEvent

    /** [간식 주기] → 간식 고르기 팝업. */
    data object FeedClicked : DexDetailUiEvent

    /** 간식 고르기 팝업에서 [주기]. */
    data class SnackPicked(val snack: Snack) : DexDetailUiEvent

    /** 간식이 없을 때 [상점에서 사기] → 상점 간식 목록. */
    data object BuySnacksClicked : DexDetailUiEvent

    data object DismissDialog : DexDetailUiEvent
}

/** 상세 화면 → 다른 화면으로 이동. */
sealed interface DexDetailEffect {
    /** 상점의 간식 목록으로 (16-5 "0개인 간식은 [상점에서 사기]"). */
    data object NavigateToShopSnacks : DexDetailEffect
}

/** 호감도 게이지 한 칸(16-5): 하트 단계 + 다음 하트까지 막대. */
data class AffectionUi(
    val level: Int,
    val progress: Float,
    val pointsToNext: Int?,
) {
    val isMaxed: Boolean get() = level >= GameConfig.Affection.MAX_LEVEL

    companion object {
        fun of(affection: Affection): AffectionUi = AffectionUi(
            level = affection.level,
            progress = AffectionCalculator.progressToNext(affection),
            pointsToNext = AffectionCalculator.pointsToNext(affection),
        )
    }
}

/** 재미있는 이야기 한 줄(16-4). */
sealed interface FactUi {
    data class Open(val text: String) : FactUi

    /** 아직 안 열린 이야기: 자물쇠 + "하트 3개가 되면 알려 줄게요!". 결정: 문장은 들고 있지 않는다(화면에 새지 않게). */
    data class Locked(val unlockLevel: Int) : FactUi
}

/** 하트 [level] 에서 보이는 이야기: 상식 1 은 늘, 상식 2 는 하트 3, 상식 3 은 하트 5 에 열린다(16-4). */
fun factsFor(species: DinosaurSpecies, level: Int): List<FactUi> {
    val open = AffectionCalculator.unlockedFactCount(level, species.facts.size)
    return species.facts.mapIndexed { index, text ->
        if (index < open) FactUi.Open(text) else FactUi.Locked(AffectionCalculator.factUnlockLevel(index))
    }
}

/** 상세 화면 팝업. */
sealed interface DexDetailDialog {
    data object SnackPicker : DexDetailDialog

    /** 오늘 쓰다듬기를 다 썼다 → "내일 또 쓰다듬어 줘요!" (부드럽게). */
    data object PetLimit : DexDetailDialog

    /** 식성에 맞지 않아 먹지 않았다 → "나는 고기를 좋아해요!" 간식은 그대로. */
    data class SnackRefused(val snack: Snack, val favorite: Snack) : DexDetailDialog

    /** 그 간식이 없다 → [상점에서 사기]. */
    data class NoSnack(val snack: Snack) : DexDetailDialog

    /** 저장 실패(호감도·간식 그대로). */
    data object Failed : DexDetailDialog
}

/** 공룡 그림의 짧은 반응 연출. [id] 가 바뀔 때마다 한 번 재생한다. [gained] = 오른 점수(♥ +n). */
data class DinoReaction(val id: Long, val kind: DinoReactionKind, val gained: Int = 0)

enum class DinoReactionKind {
    /** 쓰다듬기: 좋아하는 자세 + 하트가 위로 떠오름. */
    PET,

    /** 간식을 먹음: 통통 뛰며 하트. */
    EAT,

    /** 간식을 안 먹음: 고개를 좌우로 젓기. */
    REFUSE,
}
