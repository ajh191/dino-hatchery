package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.ExpeditionRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.PlayCharacterRepository
import com.dinohatchery.domain.logic.PlayCharacterRules
import com.dinohatchery.domain.model.CharacterRoster
import com.dinohatchery.domain.model.DinosaurSpecies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 캐릭터 선택 목록 구독 (FN-GAME-003, 3.2.1). 고른 공룡(DataStore)·보유 공룡·탐험(Room) 중 하나라도 바뀌면 다시 계산한다
 * → 부화로 새 공룡이 생기거나 탐험을 떠나면 목록과 로비 캐릭터가 바로 바뀐다.
 * 카탈로그는 바뀌지 않는 데이터라 처음 한 번만 읽는다.
 */
class ObserveCharacterRosterUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val expeditionRepository: ExpeditionRepository,
    private val playCharacterRepository: PlayCharacterRepository,
) {
    operator fun invoke(): Flow<CharacterRoster> = flow {
        val catalog = catalogRepository.getAll()
        emitAll(
            combine(
                playCharacterRepository.selectedSpeciesId,
                ownedDinosaurRepository.ownedDinosaurs,
                expeditionRepository.activeExpeditions,
            ) { selected, owned, expeditions ->
                PlayCharacterRules.roster(catalog, owned, expeditions, selected)
            },
        )
    }.distinctUntilChanged()
}

/**
 * 미니게임 플레이 캐릭터 (FN-GAME-003, 3.1 로비·3.2 러너가 함께 쓴다).
 * 고른 공룡 → (탐험 중이거나 없으면) 기본 캐릭터 벨로키랍토르 → 다른 보유 공룡 순으로 정한다([PlayCharacterRules.resolve]).
 */
class ObservePlayCharacterUseCase @Inject constructor(
    private val observeRoster: ObserveCharacterRosterUseCase,
) {
    operator fun invoke(): Flow<DinosaurSpecies?> = observeRoster().map { it.current }.distinctUntilChanged()
}
