package com.dinohatchery.domain.model

/**
 * 지급 가능한 보상 한 단위. 중복 환급·컬렉션·광고·탐험·미니게임 보상 정의에 공통 사용.
 * 결정: 보상 종류를 sealed interface 로 통일해 지급 UseCase 가 한 곳에서 처리하도록 한다.
 */
sealed interface Reward {
    data class Gold(val amount: Long) : Reward
    data class Diamond(val amount: Long) : Reward
    data class Egg(val grade: EggGrade, val count: Int = 1) : Reward
    data class Item(val type: ItemType, val count: Int = 1) : Reward
}

/**
 * 확률형 보상. 결정: 확률은 부동소수 오차를 피하려고 정수 퍼센트(0~100)로 표현한다.
 */
data class ChanceReward(val chancePercent: Int, val reward: Reward) {
    init {
        require(chancePercent in 0..100) { "확률은 0~100 사이여야 해요: $chancePercent" }
    }
}
