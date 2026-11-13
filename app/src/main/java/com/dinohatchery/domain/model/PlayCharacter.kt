package com.dinohatchery.domain.model

/**
 * 캐릭터 선택 화면(3.2.1)의 보유 공룡 한 마리 (FN-GAME-003).
 * @param isSelected 지금 플레이 캐릭터인지.
 * @param isOnExpedition 탐험 중이라 고를 수 없는지(회색 + "탐험 중").
 */
data class CharacterChoice(
    val species: DinosaurSpecies,
    val ownedCount: Int,
    val isSelected: Boolean,
    val isOnExpedition: Boolean,
) {
    val isSelectable: Boolean get() = !isOnExpedition
}

/**
 * 플레이 캐릭터 고르기 목록 + 지금 캐릭터.
 * @param choices 보유 공룡만, 도감 번호 순.
 * @param current 지금 플레이 캐릭터(로비 표시·러너 그림). 카탈로그 오류로 찾지 못하면 null.
 */
data class CharacterRoster(
    val choices: List<CharacterChoice>,
    val current: DinosaurSpecies?,
)

/** 캐릭터를 고른 결과. */
enum class SelectCharacterResult {
    SELECTED,

    /** 보유하지 않은 공룡(화면이 오래된 목록을 보고 있었다 등). 아무것도 바꾸지 않는다. */
    NOT_OWNED,

    /** 탐험 중인 공룡. 아무것도 바꾸지 않는다. */
    ON_EXPEDITION,
}
