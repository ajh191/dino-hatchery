package com.dinohatchery.domain.mission

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.DailyRandom
import com.dinohatchery.core.time.GameDay
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.MissionType
import java.time.LocalDate

/**
 * [FN-ECON-002] 그날의 미션 3개 고르기 (순수 Kotlin). 날짜 시드로 미션 풀에서 서로 다른 종류를 고른다.
 *
 * 결정(D-234): 지금은 할 수 없는 미션은 고르지 않는다 → [available] 로 받는다
 * (예: 액티브 능력 공룡이 없으면 "능력 2번 사용하기", 탐험 보낼 친구가 모자라면 "탐험대 보내기" 를 빼고 고른다).
 * 고른 미션은 그날 처음 볼 때 DailyMissionEntity 에 저장되므로, 그 뒤에 공룡이 늘어도 그날 미션은 바뀌지 않는다.
 */
object DailyMissionPicker {

    fun pick(date: LocalDate, available: Set<MissionType> = MissionType.entries.toSet()): List<DailyMission> {
        val rnd = DailyRandom(date, SEED_SALT)
        // 풀이 모자라면(테스트·데이터 오류) 전체 풀에서 채운다 → 늘 3개.
        val pool = MissionType.entries.filter { it in available }
        val picked = rnd.shuffled(pool).take(GameConfig.Mission.MISSIONS_PER_DAY).toMutableList()
        if (picked.size < GameConfig.Mission.MISSIONS_PER_DAY) {
            picked += rnd.shuffled(MissionType.entries - picked.toSet()).take(GameConfig.Mission.MISSIONS_PER_DAY - picked.size)
        }
        val key = GameDay.keyOf(date)
        return picked.mapIndexed { slot, type ->
            DailyMission(
                dateKey = key,
                slot = slot,
                type = type,
                target = GameConfig.Mission.target(type),
                progress = 0,
                claimed = false,
            )
        }
    }

    /**
     * 지금 할 수 있는 미션 종류.
     * - 액티브 능력 2번 사용하기: 액티브 능력이 있는 공룡을 가지고 있어야 한다.
     * - 탐험대 1번 보내기: 보낼 친구 + 집에 남을 친구만큼 공룡이 있어야 한다(GameConfig.Expedition).
     */
    fun availableTypes(ownedIds: Set<String>, abilities: Map<String, DinoAbilities>): Set<MissionType> =
        MissionType.entries.filterTo(mutableSetOf()) { type ->
            when (type) {
                MissionType.ABILITY_USE -> ownedIds.any { abilities[it]?.activeAbility != null }
                MissionType.EXPEDITION ->
                    ownedIds.size >= GameConfig.Expedition.MIN_DINOS + GameConfig.Expedition.MIN_DINOS_AT_HOME
                else -> true
            }
        }

    /** 미션용 날짜 시드 소금(퀴즈와 다른 수열). 밸런스 수치가 아니다. */
    private const val SEED_SALT = 13_002L
}
