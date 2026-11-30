package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.ProfileDao
import com.dinohatchery.data.local.db.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * 프로필 공룡 저장소 (FN-SYS-006). 저장된 값만 다룬다.
 * 보유 여부 확인과 기본값은 UseCase([com.dinohatchery.domain.logic.ProfileRules])가 맡는다.
 */
interface ProfileRepository {
    /** 저장된 공룡 id. 고른 적이 없으면 null. */
    val profileSpeciesId: Flow<String?>

    suspend fun save(speciesId: String)
}

class RoomProfileRepository @Inject constructor(
    private val dao: ProfileDao,
) : ProfileRepository {
    override val profileSpeciesId: Flow<String?> = dao.observeSpeciesId()

    override suspend fun save(speciesId: String) = dao.upsert(ProfileEntity(profileSpeciesId = speciesId))
}
