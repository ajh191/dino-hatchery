package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.ProfileChoice
import com.dinohatchery.domain.model.ProfileRoster

/** 프로필 공룡 규칙 (FN-SYS-006). 상태가 없는 순수 계산이다. */
object ProfileRules {

    /**
     * 저장된 공룡을 지금 보유하고 있으면 그 공룡, 아니면(고른 적 없음·기록 병합이나 복원으로 없어짐) 기본값.
     *
     * 결정(D-310): 보여 줄 때뿐 아니라 클라우드 사본을 만들고 받아들일 때도 이 규칙을 거친다 → 저장된 값 자체가 기본값으로 돌아가서,
     * 나중에 그 공룡을 부화시켰을 때 프로필이 저절로 바뀌지 않는다.
     */
    fun resolve(
        savedId: String?,
        ownedIds: Set<String>,
        defaultId: String = GameConfig.Profile.DEFAULT_SPECIES_ID,
    ): String = savedId?.takeIf { it in ownedIds } ?: defaultId

    /** 고를 수 있는 공룡 = 보유했고 도감에 있는 공룡. */
    fun canSelect(dex: Dex, speciesId: String): Boolean = dex.entry(speciesId)?.isDiscovered == true

    fun roster(dex: Dex, savedId: String?, affections: Map<String, Affection>): ProfileRoster {
        val ownedIds = dex.entries.filter { it.isDiscovered }.map { it.species.id }.toSet()
        val currentId = resolve(savedId, ownedIds)
        return ProfileRoster(
            current = dex.entry(currentId)?.species,
            choices = dex.entries.map { entry ->
                ProfileChoice(
                    species = entry.species,
                    isOwned = entry.isDiscovered,
                    isCurrent = entry.isDiscovered && entry.species.id == currentId,
                    isBestFriend = entry.isDiscovered && affections[entry.species.id]?.isMaxed == true,
                )
            },
            progress = dex.progress,
        )
    }
}
