package com.dinohatchery.feature.expedition

import com.dinohatchery.core.designsystem.component.AffectionGainUi
import com.dinohatchery.domain.logic.ExpeditionRules
import com.dinohatchery.domain.model.ExpeditionBoard
import com.dinohatchery.domain.model.Reward

/** 탐험대에 간 공룡 한 마리(카드에 작은 그림으로 보인다). */
data class PartyDinoUi(
    val speciesId: String,
    val name: String,
)

/** 4.2.1 탐험지 카드. 탐험지마다 쉬는 중 / 탐험 중(남은 시간) / 끝남([보상 받기]) 중 하나다. */
sealed interface DestinationCardUi {
    val destinationId: String

    /** 탐험대가 쉬고 있다 → [탐험 보내기]. */
    data class Idle(override val destinationId: String) : DestinationCardUi

    /** 탐험 중: 남은 시간 + 진행 막대. 1초마다 다시 계산된다. */
    data class InProgress(
        override val destinationId: String,
        val expeditionId: Long,
        val party: List<PartyDinoUi>,
        val durationHours: Int,
        val remainingMillis: Long,
        val progress: Float,
    ) : DestinationCardUi

    /** 기기 시간으로 끝났다 → [보상 받기]. */
    data class Finished(
        override val destinationId: String,
        val expeditionId: Long,
        val party: List<PartyDinoUi>,
        val durationHours: Int,
    ) : DestinationCardUi
}

/** 탐험 화면 팝업. */
sealed interface ExpeditionDialog {
    /** 탐험대가 돌아왔다 → 받은 선물. */
    data class Claimed(val destinationId: String, val rewards: List<Reward>) : ExpeditionDialog

    /** 저장에 실패했다(선물도 그대로). */
    data object Failed : ExpeditionDialog

    /** [탐험 그만두기] 확인: 그만두면 선물도 없고 친구들과 더 친해지지도 않는다(D-301). */
    data class ConfirmCancel(val destinationId: String, val expeditionId: Long) : ExpeditionDialog

    /** 그만뒀다 → 탐험대가 집에 돌아왔다. */
    data class Cancelled(val destinationId: String) : ExpeditionDialog

    /** 그만두기를 저장하지 못했다(탐험은 그대로). */
    data object CancelFailed : ExpeditionDialog
}

/**
 * 4.2 탐험하기 화면 상태 (상점 탭의 [탐험] 세그먼트).
 * @param claimingId 보상을 받는 중인 탐험. 이 동안 다른 [보상 받기] 입력은 무시한다(연타 방지).
 * @param affectionGains 16-2 방금 돌아온 탐험대 공룡의 호감도(받은 선물 팝업 아래 한 줄씩).
 */
data class ExpeditionUiState(
    val isLoading: Boolean = true,
    val cards: List<DestinationCardUi> = emptyList(),
    val dialog: ExpeditionDialog? = null,
    val claimingId: Long? = null,
    val affectionGains: List<AffectionGainUi> = emptyList(),
)

sealed interface ExpeditionUiEvent {
    data class ClaimClicked(val expeditionId: Long) : ExpeditionUiEvent
    data object DismissDialog : ExpeditionUiEvent

    /** 탐험 중 카드의 [탐험 그만두기] → 확인 팝업. */
    data class CancelClicked(val expeditionId: Long) : ExpeditionUiEvent

    /** 확인 팝업의 [그만둘래요]. */
    data object ConfirmCancel : ExpeditionUiEvent
}

/** 판 + 지금 시각 → 탐험지 카드. 순수 계산이라 시간을 바꿔 가며 단위 테스트한다. */
fun ExpeditionBoard.toCards(now: Long): List<DestinationCardUi> {
    val speciesById = dinos.associate { it.species.id to it.species }
    return parties.map { (destinationId, expedition) ->
        if (expedition == null) {
            DestinationCardUi.Idle(destinationId)
        } else {
            val party = expedition.dinoIds.mapNotNull { id ->
                speciesById[id]?.let { PartyDinoUi(speciesId = it.id, name = it.nameKo) }
            }
            if (ExpeditionRules.isFinished(expedition, now)) {
                DestinationCardUi.Finished(destinationId, expedition.expeditionId, party, expedition.durationHours)
            } else {
                DestinationCardUi.InProgress(
                    destinationId = destinationId,
                    expeditionId = expedition.expeditionId,
                    party = party,
                    durationHours = expedition.durationHours,
                    remainingMillis = ExpeditionRules.remainingMillis(expedition, now),
                    progress = ExpeditionRules.progressFraction(expedition, now),
                )
            }
        }
    }
}
