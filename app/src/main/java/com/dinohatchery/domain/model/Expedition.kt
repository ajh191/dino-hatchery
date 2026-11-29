package com.dinohatchery.domain.model

/** 탐험대 파견 기록 (명세 6절 ExpeditionEntity 의 도메인 모델). */
data class Expedition(
    val expeditionId: Long,
    val destinationId: String,
    /** 파견한 공룡의 종 id 목록 (1~3마리). */
    val dinoIds: List<String>,
    val startAt: Long,
    val durationHours: Int,
    val claimed: Boolean,
)

/**
 * 출발 전에 보여 주는 "받을 선물" (FN-SHOP-003). 확률 보상은 확률과 함께 보여 준다(명세 9절 확률 공개 원칙).
 * @param gold 파견 공룡 수 보너스(+20%/마리)를 더한 골드.
 */
data class ExpeditionRewardPreview(
    val gold: Reward.Gold,
    val guaranteed: List<Reward>,
    val chances: List<ChanceReward>,
)

/** 탐험 준비 화면의 공룡 한 마리(보유 공룡만, 도감 순). */
data class ExpeditionDinoChoice(
    val species: DinosaurSpecies,
    val ownedCount: Int,
    /** 다른 탐험에 가 있다(보상을 받기 전까지). */
    val isAway: Boolean,
)

/** 탐험 화면이 구독하는 판: 탐험지별 진행 중인 탐험 + 보낼 수 있는 공룡. */
data class ExpeditionBoard(
    /** GameConfig 의 탐험지 순서. 값이 null 이면 그 탐험지는 비어 있다. */
    val parties: List<Pair<String, Expedition?>>,
    val dinos: List<ExpeditionDinoChoice>,
)

/** 탐험을 보낼 수 없는 이유. 화면이 막아 두지만, UseCase 가 저장 직전에 다시 확인한다. */
enum class ExpeditionStartError {
    /** GameConfig 에 없는 탐험지. */
    UNKNOWN_DESTINATION,

    /** GameConfig 에 없는 시간(1/4/8시간이 아님). */
    INVALID_DURATION,

    /** 1~3마리가 아니거나 같은 공룡을 두 번 골랐다. */
    INVALID_DINO_COUNT,

    /** 그 탐험지에 이미 탐험대가 가 있다. */
    DESTINATION_BUSY,

    /** 보유하지 않았거나 다른 탐험에 가 있는 공룡이 있다. */
    DINO_UNAVAILABLE,

    /** 보내고 나면 집에 남는 공룡이 없다(D-151). */
    NO_DINO_LEFT_HOME,
}

sealed interface StartExpeditionResult {
    data class Started(val expedition: Expedition) : StartExpeditionResult
    data class Rejected(val error: ExpeditionStartError) : StartExpeditionResult
}

sealed interface ClaimExpeditionResult {
    /** 받았다. [rewards] 는 이미 지갑·알 목록에 들어가 있고, 공룡들은 집에 돌아왔다. */
    data class Claimed(val expedition: Expedition, val rewards: List<Reward>) : ClaimExpeditionResult

    /** 아직 탐험 중이다(기기 시간 기준). */
    data class NotFinished(val remainingMillis: Long) : ClaimExpeditionResult

    data object AlreadyClaimed : ClaimExpeditionResult
    data object NotFound : ClaimExpeditionResult
}

/** 탐험 그만두기 결과 (D-301). */
sealed interface CancelExpeditionResult {
    /** 그만뒀다: 공룡들이 집에 돌아왔고 보상·호감도는 없다. */
    data class Cancelled(val expedition: Expedition) : CancelExpeditionResult

    /** 그 사이 탐험이 끝났다 → 그만두지 않는다(선물을 받을 수 있다). */
    data object AlreadyFinished : CancelExpeditionResult

    /** 없거나 이미 보상을 받았다. */
    data object NotFound : CancelExpeditionResult
}
