package com.dinohatchery.domain.model

/** 보유한 알 한 개 (명세 6절 EggEntity 의 도메인 모델). */
data class Egg(
    val eggId: Long,
    val grade: EggGrade,
    /** 같은 등급 안에서의 색/무늬 변형 번호. 0 = 기본. */
    val colorVariant: Int,
    val source: EggSource,
    val acquiredAt: Long,
)
