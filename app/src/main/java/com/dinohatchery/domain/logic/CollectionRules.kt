package com.dinohatchery.domain.logic

import com.dinohatchery.domain.model.CollectionCondition
import com.dinohatchery.domain.model.CollectionRewardDef
import com.dinohatchery.domain.model.CollectionStatus
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.OwnedDinosaur

/**
 * 도감 컬렉션 보상 진행도 계산 (FN-DOCK-004). 상태가 없는 순수 계산이다.
 *
 * 결정(D-154):
 * - "모은 공룡" = 보유 수 1 이상이고 카탈로그에 있는 종(도감 수집률 D-066 과 같다). 같은 종을 여러 마리 가져도 1종이다.
 * - 식성은 `diet` 만 본다(D-024: "초식(추정)" 테리지노사우루스는 초식, "육식(주로 물고기)" 스피노사우루스는 육식).
 * - "N마리 모으기" 의 진행도는 N 에서 멈춘다(6종을 모아도 5 / 5).
 */
object CollectionRules {

    /** 조건 하나의 (모은 수, 목표 수). */
    fun progress(
        condition: CollectionCondition,
        catalog: List<DinosaurSpecies>,
        ownedIds: Set<String>,
    ): Pair<Int, Int> = when (condition) {
        is CollectionCondition.AllOfPeriod -> allOf(catalog.filter { it.period == condition.period }, ownedIds)
        is CollectionCondition.AllOfGrade -> allOf(catalog.filter { it.grade == condition.grade }, ownedIds)
        CollectionCondition.AllKorean -> allOf(catalog.filter { it.isKorean }, ownedIds)
        is CollectionCondition.CountOfDiet -> {
            val owned = catalog.count { it.diet == condition.diet && it.id in ownedIds }
            owned.coerceAtMost(condition.count) to condition.count
        }
    }

    /** 정의 순서(GameConfig.Collections.ALL) 그대로 각 보상의 상태를 만든다. */
    fun statuses(
        defs: List<CollectionRewardDef>,
        catalog: List<DinosaurSpecies>,
        owned: List<OwnedDinosaur>,
        claimedIds: Set<String>,
    ): List<CollectionStatus> {
        val ownedIds = ownedSpeciesIds(catalog, owned)
        return defs.map { def ->
            val (current, target) = progress(def.condition, catalog, ownedIds)
            CollectionStatus(def = def, current = current, target = target, claimed = def.id in claimedIds)
        }
    }

    /** 보유 수 1 이상이고 카탈로그에 있는 종 id. */
    fun ownedSpeciesIds(catalog: List<DinosaurSpecies>, owned: List<OwnedDinosaur>): Set<String> {
        val catalogIds = catalog.mapTo(HashSet()) { it.id }
        return owned.asSequence().filter { it.count > 0 && it.speciesId in catalogIds }.map { it.speciesId }.toSet()
    }

    private fun allOf(matching: List<DinosaurSpecies>, ownedIds: Set<String>): Pair<Int, Int> =
        matching.count { it.id in ownedIds } to matching.size
}
