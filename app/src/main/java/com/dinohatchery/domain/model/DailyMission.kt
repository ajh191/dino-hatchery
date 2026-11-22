package com.dinohatchery.domain.model

/**
 * [FN-ECON-002] 일일 미션 종류(명세의 미션 풀). 목표 수치는 GameConfig.Mission.target.
 * 결정(D-029 와 같은 규칙): DB·클라우드에 이름으로 저장하므로 상수 이름은 바꾸지 않는다.
 */
enum class MissionType {
    /** 알 1개 부화하기. */
    HATCH_EGG,

    /** 알 200번 두드리기(아이가 직접 두드린 것만, 자동 망치·물약은 세지 않음). */
    TAP_EGG,

    /** 공룡 러닝 300m 달리기(오늘 달린 거리를 모두 더한다). */
    RUN_DISTANCE,

    /** 러닝에서 코인 20개 모으기(오늘 모은 코인을 모두 더한다). */
    RUN_COINS,

    /** 운석 부수기 1번 성공. */
    METEOR_SUCCESS,

    /** 오늘의 퀴즈 1문제 맞히기. */
    QUIZ_CORRECT,

    /** 탐험대 1번 보내기. */
    EXPEDITION,

    /** 도감에서 공룡 상세 3번 보기. */
    DEX_DETAIL,

    /** 액티브 능력 2번 사용하기. */
    ABILITY_USE,
}

/**
 * 오늘의 미션 한 칸 (명세 6절 DailyMissionEntity).
 * @param dateKey 미션 날짜(GameDay.keyOf, 예: "2026-11-22").
 * @param slot 0..2 (화면 순서).
 */
data class DailyMission(
    val dateKey: String,
    val slot: Int,
    val type: MissionType,
    val target: Int,
    val progress: Int,
    val claimed: Boolean,
) {
    val isComplete: Boolean get() = progress >= target

    /** 다 했고 아직 받지 않았다 → [받기] 버튼이 켜진다. */
    val canClaim: Boolean get() = isComplete && !claimed
}

/**
 * 오늘의 미션 화면 한 벌: 미션 3개 + 모두 받으면 주는 보너스.
 * @param bonusClaimed 보너스를 받았는지(DailyBonusEntity).
 */
data class DailyMissionBoard(
    val dateKey: String,
    val missions: List<DailyMission>,
    val bonusClaimed: Boolean,
) {
    /** 미션을 모두 받았다 → 보너스를 받을 수 있다. */
    val allMissionsClaimed: Boolean get() = missions.isNotEmpty() && missions.all { it.claimed }

    val canClaimBonus: Boolean get() = allMissionsClaimed && !bonusClaimed

    /** 받을 보상이 있다 → 상단 바 미션 아이콘에 빨간 점. */
    val hasClaimable: Boolean get() = missions.any { it.canClaim } || canClaimBonus
}

/** 미션 [받기] 결과. */
sealed interface ClaimMissionResult {
    data class Claimed(val diamonds: Long) : ClaimMissionResult

    /** 아직 다 하지 못했다. */
    data object NotReady : ClaimMissionResult

    /** 이미 받았다(연타·두 화면). */
    data object AlreadyClaimed : ClaimMissionResult

    /** 그 사이 자정이 지나 다른 날의 미션이 됐다(못 한 미션은 조용히 사라진다). */
    data object DayChanged : ClaimMissionResult
}
