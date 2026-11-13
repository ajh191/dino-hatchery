package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.PlayCharacterRepository
import com.dinohatchery.domain.model.SelectCharacterResult
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * 플레이 캐릭터 고르기 (FN-GAME-003). 화면이 보낸 id 를 믿지 않고 지금 보유·탐험 상태로 다시 확인한 뒤 저장한다
 * → 보유하지 않았거나 탐험 중인 공룡은 화면이 오래된 목록을 보고 있었더라도 고를 수 없다.
 */
class SelectPlayCharacterUseCase @Inject constructor(
    private val observeRoster: ObserveCharacterRosterUseCase,
    private val playCharacterRepository: PlayCharacterRepository,
) {
    suspend operator fun invoke(speciesId: String): SelectCharacterResult {
        val choice = observeRoster().first().choices.firstOrNull { it.species.id == speciesId }
            ?: return SelectCharacterResult.NOT_OWNED
        if (!choice.isSelectable) return SelectCharacterResult.ON_EXPEDITION
        playCharacterRepository.select(speciesId)
        return SelectCharacterResult.SELECTED
    }
}
