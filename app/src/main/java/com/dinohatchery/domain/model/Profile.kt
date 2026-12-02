package com.dinohatchery.domain.model

import com.dinohatchery.core.config.GameConfig

/**
 * 프로필 화면의 공룡 한 칸 (FN-SYS-006).
 * @param isOwned 보유한 공룡만 고를 수 있다. 아니면 실루엣 + 자물쇠.
 * @param isCurrent 지금 프로필인 공룡(체크 표시).
 * @param isBestFriend 하트 5 공룡(작은 하트 표시, 16-3).
 */
data class ProfileChoice(
    val species: DinosaurSpecies,
    val isOwned: Boolean,
    val isCurrent: Boolean,
    val isBestFriend: Boolean,
)

/**
 * 프로필 공룡 고르기 목록(도감 번호 순, 30종 전부) + 지금 프로필 공룡 + "모은 공룡 12 / 30".
 * @param current 지금 프로필 공룡. 카탈로그 오류로 찾지 못하면 null.
 */
data class ProfileRoster(
    val current: DinosaurSpecies?,
    val choices: List<ProfileChoice>,
    val progress: CollectionProgress,
)

/**
 * 상단 바에 그릴 프로필 공룡. 그림에 필요한 것만 담는다.
 * 카탈로그를 읽지 못해도 프로필 버튼(계정 관리 입구)이 사라지지 않게 기본값을 둔다.
 */
data class ProfileDino(val speciesId: String, val grade: EggGrade) {
    companion object {
        /** 벨로키랍토르(일반). */
        val DEFAULT = ProfileDino(GameConfig.Profile.DEFAULT_SPECIES_ID, EggGrade.COMMON)
    }
}

fun DinosaurSpecies.toProfileDino(): ProfileDino = ProfileDino(speciesId = id, grade = grade)

/** 프로필 공룡을 고른 결과. */
enum class SelectProfileResult {
    SELECTED,

    /** 보유하지 않았거나 도감에 없는 공룡. 아무것도 바꾸지 않는다. */
    NOT_OWNED,
}
