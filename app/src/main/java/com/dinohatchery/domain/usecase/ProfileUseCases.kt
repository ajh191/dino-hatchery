package com.dinohatchery.domain.usecase

import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.ProfileRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.ProfileRules
import com.dinohatchery.domain.model.Dex
import com.dinohatchery.domain.model.ProfileRoster
import com.dinohatchery.domain.model.SelectProfileResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * 프로필 공룡과 고르기 목록 구독 (FN-SYS-006). 상단 바와 프로필 팝업이 함께 쓴다.
 * 저장된 프로필·보유 공룡·호감도 중 하나라도 바뀌면 다시 계산한다 → 부화하면 바로 고를 수 있고, 고르면 상단 바가 바로 바뀐다.
 */
class ObserveProfileUseCase @Inject constructor(
    private val observeDex: ObserveDexUseCase,
    private val profileRepository: ProfileRepository,
    private val affectionRepository: AffectionRepository,
) {
    operator fun invoke(): Flow<ProfileRoster> = combine(
        observeDex(),
        profileRepository.profileSpeciesId,
        affectionRepository.affections,
        ProfileRules::roster,
    ).distinctUntilChanged()
}

/**
 * 프로필 공룡 고르기 (FN-SYS-006: 프로필 팝업, 부화 결과의 [프로필로 쓰기]).
 * 화면이 보낸 id 를 믿지 않고 트랜잭션 안에서 보유 여부를 다시 확인한다 → 미획득 공룡은 저장되지 않는다.
 */
class SelectProfileUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(speciesId: String): SelectProfileResult {
        val catalog = catalogRepository.getAll()
        return transactionRunner {
            val dex = Dex.of(catalog, ownedDinosaurRepository.getAll())
            if (ProfileRules.canSelect(dex, speciesId)) {
                profileRepository.save(speciesId)
                SelectProfileResult.SELECTED
            } else {
                SelectProfileResult.NOT_OWNED
            }
        }
    }
}
