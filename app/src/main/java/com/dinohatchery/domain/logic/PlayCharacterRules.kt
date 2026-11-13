package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.CharacterChoice
import com.dinohatchery.domain.model.CharacterRoster
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.OwnedDinosaur

/**
 * 미니게임 플레이 캐릭터 규칙 (FN-GAME-003). 상태가 없는 순수 계산이다.
 *
 * - 고를 수 있는 공룡 = 보유 공룡(보유 수 1 이상, 카탈로그에 있는 종) 중 탐험 중이 아닌 공룡.
 * - 결정: 탐험 중 판정은 종 단위다(탐험 기록이 종 id 로 저장된다). 보상을 받기 전까지는 탐험 중으로 본다
 *   (시간이 다 됐어도 [보상 받기] 를 눌러야 돌아온다).
 * - 결정: 고른 공룡이 나중에 탐험을 떠나면 그동안만 다른 공룡으로 대신하고, 돌아오면 다시 고른 공룡이 된다
 *   (고른 값은 지우지 않는다).
 */
object PlayCharacterRules {

    /** 탐험 중인 공룡 종 id. */
    fun awayIds(expeditions: List<Expedition>): Set<String> =
        expeditions.asSequence().filterNot { it.claimed }.flatMap { it.dinoIds.asSequence() }.toSet()

    /**
     * 지금 플레이 캐릭터를 정한다.
     * 1) 고른 공룡이 보유 중이고 탐험 중이 아니면 그 공룡
     * 2) 아니면 기본 캐릭터(벨로키랍토르)가 보유 중이고 탐험 중이 아니면 기본 캐릭터
     * 3) 아니면 탐험 중이 아닌 첫 보유 공룡(도감 번호 순)
     * 4) 모두 탐험 중이면(또는 보유 공룡이 없으면) 기본 캐릭터 그림으로 논다.
     *    결정: 게임은 막지 않는다. 탐험(FN-SHOP-003)이 한 마리는 남기게 하면 이 경우는 생기지 않는다.
     */
    fun resolve(
        catalog: List<DinosaurSpecies>,
        owned: List<OwnedDinosaur>,
        awayIds: Set<String>,
        selectedId: String?,
        defaultId: String = GameConfig.Character.DEFAULT_SPECIES_ID,
    ): DinosaurSpecies? {
        val available = ownedSpecies(catalog, owned).filterNot { it.id in awayIds }
        return available.firstOrNull { it.id == selectedId }
            ?: available.firstOrNull { it.id == defaultId }
            ?: available.firstOrNull()
            ?: catalog.firstOrNull { it.id == defaultId }
    }

    /** 캐릭터 선택 화면 목록(보유 공룡만, 도감 번호 순) + 지금 캐릭터. */
    fun roster(
        catalog: List<DinosaurSpecies>,
        owned: List<OwnedDinosaur>,
        expeditions: List<Expedition>,
        selectedId: String?,
        defaultId: String = GameConfig.Character.DEFAULT_SPECIES_ID,
    ): CharacterRoster {
        val away = awayIds(expeditions)
        val current = resolve(catalog, owned, away, selectedId, defaultId)
        val countById = ownedCounts(owned)
        val choices = ownedSpecies(catalog, owned).map { species ->
            CharacterChoice(
                species = species,
                ownedCount = countById.getValue(species.id),
                isSelected = species.id == current?.id,
                isOnExpedition = species.id in away,
            )
        }
        return CharacterRoster(choices = choices, current = current)
    }

    /** 보유 공룡을 도감 번호(카탈로그) 순으로. 보유 수 0 이하·카탈로그에 없는 기록은 뺀다(도감 D-066 과 같다). */
    private fun ownedSpecies(catalog: List<DinosaurSpecies>, owned: List<OwnedDinosaur>): List<DinosaurSpecies> {
        val countById = ownedCounts(owned)
        return catalog.filter { it.id in countById }
    }

    private fun ownedCounts(owned: List<OwnedDinosaur>): Map<String, Int> =
        owned.filter { it.count > 0 }.associate { it.speciesId to it.count }
}
