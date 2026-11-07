package com.dinohatchery.domain.model

/** 보유 공룡 (명세 6절 OwnedDinosaurEntity 의 도메인 모델). 같은 종은 [count] 로 묶는다. */
data class OwnedDinosaur(
    val speciesId: String,
    val count: Int,
    val firstObtainedAt: Long,
)

/** 공룡을 한 마리 추가한 결과. [isNew] 면 도감 신규 등록, 아니면 중복(환급 대상). */
data class AddDinosaurResult(
    val speciesId: String,
    val isNew: Boolean,
    val count: Int,
)
