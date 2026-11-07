package com.dinohatchery.domain.model

/** 도감 컬렉션 보상의 달성 조건 (FN-DOCK-004). */
sealed interface CollectionCondition {
    /** 해당 시대 공룡을 전부 모으기. */
    data class AllOfPeriod(val period: Period) : CollectionCondition

    /** 해당 식성 공룡을 [count]종 모으기. */
    data class CountOfDiet(val diet: Diet, val count: Int) : CollectionCondition

    /** 한국에서 발견된 공룡(isKorean) 전부 모으기. */
    data object AllKorean : CollectionCondition

    /** 해당 등급 공룡을 전부 모으기. */
    data class AllOfGrade(val grade: EggGrade) : CollectionCondition
}

/** 컬렉션 보상 정의. [id] 는 DB(CollectionRewardEntity.rewardId)와 문자열 리소스 키로 쓴다. */
data class CollectionRewardDef(
    val id: String,
    val condition: CollectionCondition,
    val reward: Reward,
)
