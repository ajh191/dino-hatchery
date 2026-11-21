package com.dinohatchery.feature.minigame.character

import com.dinohatchery.core.designsystem.ability.AbilitySummaryUi
import com.dinohatchery.core.designsystem.ability.toSummaryUi
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.model.CharacterChoice
import com.dinohatchery.domain.model.CharacterRoster
import com.dinohatchery.domain.model.EggGrade

/** 캐릭터 선택 화면(3.2.1)의 카드 한 장. 보유 공룡만 나온다. */
data class CharacterCardUi(
    val speciesId: String,
    val name: String,
    /** 고를 때 들려줄 울음소리(roar_{id}). 파일이 없으면 조용하다. */
    val soundRes: String,
    val grade: EggGrade,
    val isSelected: Boolean,
    /** 탐험 중이라 고를 수 없다(회색 + "탐험 중"). */
    val isOnExpedition: Boolean,
    /** 카드 아래에 보여 줄 미니게임 능력(명세 12-2). 능력 정보가 없으면 null. */
    val ability: AbilitySummaryUi? = null,
)

/** 3.2.1 캐릭터 선택 화면 상태. */
data class CharacterSelectUiState(
    val isLoading: Boolean = true,
    val cards: List<CharacterCardUi> = emptyList(),
)

/** 화면 → ViewModel. */
sealed interface CharacterSelectUiEvent {
    data class CardClicked(val speciesId: String) : CharacterSelectUiEvent
}

fun CharacterRoster.toUiState(abilities: Map<String, DinoAbilities> = emptyMap()): CharacterSelectUiState =
    CharacterSelectUiState(
        isLoading = false,
        cards = choices.map { it.toCardUi(abilities[it.species.id]) },
    )

fun CharacterChoice.toCardUi(abilities: DinoAbilities? = null): CharacterCardUi = CharacterCardUi(
    speciesId = species.id,
    name = species.nameKo,
    soundRes = species.soundRes,
    grade = species.grade,
    isSelected = isSelected,
    isOnExpedition = isOnExpedition,
    ability = abilities?.toSummaryUi(),
)
