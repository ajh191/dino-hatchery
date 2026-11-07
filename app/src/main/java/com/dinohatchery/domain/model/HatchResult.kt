package com.dinohatchery.domain.model

/** 부화 시도 결과 (FN-MAIN-003). */
sealed interface HatchResult {
    /**
     * 부화 성공.
     * @param isNew 처음 얻은 종이면 true → 도감 신규 등록, [NEW!] 표시.
     * @param ownedCount 부화 후 이 종의 보유 수.
     * @param refund 중복일 때 지급한 환급 보상. 신규면 null.
     * @param eggColorVariant 깨진 알의 색 변형(부화 연출에서 같은 알을 그리기 위해).
     */
    data class Hatched(
        val species: DinosaurSpecies,
        val isNew: Boolean,
        val ownedCount: Int,
        val refund: Reward?,
        val eggColorVariant: Int,
    ) : HatchResult

    /** 아직 남은 탭이 있다. */
    data object NotReady : HatchResult

    /** 부화대에 그 알이 없다(이미 부화했거나 다른 알로 바뀜). */
    data object NoEgg : HatchResult
}

/** 보유 알을 부화대에 올린 결과 (1.2.1). */
enum class PlaceEggResult {
    PLACED,

    /** 부화대에 진행 중인 알이 있다. 진행 중인 알은 내릴 수 없다. */
    INCUBATOR_BUSY,

    EGG_NOT_FOUND,
}
