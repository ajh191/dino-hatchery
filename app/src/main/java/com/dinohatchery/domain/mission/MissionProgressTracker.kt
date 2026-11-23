package com.dinohatchery.domain.mission

import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.MissionType

/**
 * [FN-ECON-002] 게임 이벤트 → 미션 진행 (순수 Kotlin).
 *
 * - 진행은 목표에서 멈춘다(넘치지 않음). 이미 받은 미션은 바꾸지 않는다.
 * - 결정(D-234): 러닝 거리·코인은 오늘 여러 판을 모두 더한다(한 판에 300m 를 못 가도 여러 번 하면 된다 — 아이 배려).
 *   거리는 실제로 달린 거리다(거리 보상 배율 없음).
 */
object MissionProgressTracker {

    /** [event] 하나가 [type] 미션에 더하는 양. 상관없는 이벤트면 0. */
    fun increment(type: MissionType, event: GameEvent): Int = when (type) {
        MissionType.HATCH_EGG -> if (event is GameEvent.EggHatched) 1 else 0
        MissionType.TAP_EGG -> (event as? GameEvent.EggTapped)?.count ?: 0
        MissionType.RUN_DISTANCE -> (event as? GameEvent.RunFinished)?.distanceMeters ?: 0
        MissionType.RUN_COINS -> (event as? GameEvent.RunFinished)?.coins ?: 0
        MissionType.METEOR_SUCCESS -> if (event is GameEvent.MeteorFinished && event.success) 1 else 0
        MissionType.QUIZ_CORRECT -> if (event is GameEvent.QuizAnswered && event.correct) 1 else 0
        MissionType.EXPEDITION -> if (event is GameEvent.ExpeditionStarted) 1 else 0
        MissionType.DEX_DETAIL -> if (event is GameEvent.DexDetailViewed) 1 else 0
        MissionType.ABILITY_USE -> if (event is GameEvent.AbilityUsed) 1 else 0
    }.coerceAtLeast(0)

    /** 미션 진행에 쓰이는 이벤트인지. 소리·연출용 순간 이벤트(탭마다 오는 것 등)는 DB 를 건드리지 않고 건너뛴다. */
    fun counts(event: GameEvent): Boolean = MissionType.entries.any { increment(it, event) > 0 }

    /** [event] 를 반영해 진행이 바뀐 미션만 돌려준다. */
    fun apply(missions: List<DailyMission>, event: GameEvent): List<DailyMission> = missions.mapNotNull { mission ->
        if (mission.claimed || mission.isComplete) return@mapNotNull null
        val add = increment(mission.type, event)
        if (add == 0) return@mapNotNull null
        val progress = (mission.progress.toLong() + add).coerceAtMost(mission.target.toLong()).toInt()
        mission.copy(progress = progress)
    }

    /** 바뀐 미션 중 이번에 막 다 한 것(완료 소리·빨간 점용). */
    fun newlyCompleted(before: List<DailyMission>, updated: List<DailyMission>): List<DailyMission> =
        updated.filter { u -> u.isComplete && before.firstOrNull { it.slot == u.slot }?.isComplete == false }
}
