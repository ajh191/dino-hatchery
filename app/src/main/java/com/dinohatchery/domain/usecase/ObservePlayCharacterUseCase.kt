package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.model.DinosaurSpecies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * 미니게임 플레이 캐릭터 (FN-GAME-003, 3.1 로비·3.2 러너가 함께 쓴다).
 * 결정: 캐릭터 선택(Step 8) 전까지는 기본 캐릭터(벨로키랍토르) 고정. 선택 기능이 생기면 이 UseCase 만
 * "저장된 선택 → 보유·탐험 중 확인" 으로 바꾸면 되도록 Flow 로 둔다.
 */
class ObservePlayCharacterUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
) {
    operator fun invoke(): Flow<DinosaurSpecies?> = flow {
        emit(catalogRepository.get(GameConfig.Character.DEFAULT_SPECIES_ID))
    }
}
