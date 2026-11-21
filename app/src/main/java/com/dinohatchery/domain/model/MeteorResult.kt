package com.dinohatchery.domain.model

import com.dinohatchery.core.config.GameConfig

/**
 * 운석 부수기 한 판의 기록 (FN-GAME-002).
 *
 * @param broken 제한 시간 안에 단단함(내구도)을 0 으로 만들었는지.
 * @param durability 처음 단단함.
 * @param remainingDurability 끝났을 때 남은 단단함. 부쉈으면 0.
 * @param playedMillis 실제로 흐른 플레이 시간(쉬는 시간 제외). 부쉈으면 부순 순간, 아니면 제한 시간.
 * @param timeLimitMillis 이 판의 제한 시간(공룡 보너스 TIME 이면 더 길다, 명세 12-4).
 * @param rewardBonusPercent 성공 보상 골드 추가(%) (공룡 보너스 REWARD). 실패 보상에는 쓰지 않는다.
 */
data class MeteorRunResult(
    val broken: Boolean,
    val durability: Int,
    val remainingDurability: Int,
    val playedMillis: Long,
    val timeLimitMillis: Long = GameConfig.Meteor.TIME_LIMIT_MILLIS,
    val rewardBonusPercent: Int = 0,
) {
    init {
        require(durability > 0) { "단단함은 1 이상이어야 해요: $durability" }
        require(remainingDurability in 0..durability) { "남은 단단함은 0~$durability 사이여야 해요: $remainingDurability" }
        require(!broken || remainingDurability == 0) { "부쉈으면 남은 단단함이 0 이어야 해요" }
    }

    /** 두드려서 줄인 단단함. */
    val damage: Int get() = durability - remainingDurability

    /** 부수는 데 걸린 시간(ms). 못 부쉈으면 null. 최고 기록(작을수록 좋음)으로 저장한다. */
    val clearMillis: Long? get() = if (broken) playedMillis.coerceAtLeast(MIN_CLEAR_MILLIS) else null

    private companion object {
        /** 기록 0 = "기록 없음" 이라 부쉈으면 적어도 1ms 로 저장한다. */
        const val MIN_CLEAR_MILLIS = 1L
    }
}

/**
 * 한 판의 보상: 성공이면 [base] = 골드 200 + 30% 확률 [bonus] = 부화 망치 1개, 실패면 골드 30 (FN-GAME-002).
 * @param bonus 확률 보너스. 받지 못했으면 null.
 */
data class MeteorReward(
    val base: Reward,
    val bonus: Reward?,
) {
    /** 실제로 지급할 보상. */
    val rewards: List<Reward> get() = listOfNotNull(base, bonus)
}

/**
 * 정산 결과: 지급한 보상 + 최고 기록.
 * @param bestClearMillis 지금까지 가장 빨리 부순 시간(ms). 한 번도 못 부쉈으면 null.
 * @param isNewBest 이번 판이 최고 기록을 새로 세웠다.
 */
data class MeteorSettlement(
    val run: MeteorRunResult,
    val reward: MeteorReward,
    val bestClearMillis: Long?,
    val isNewBest: Boolean,
)
