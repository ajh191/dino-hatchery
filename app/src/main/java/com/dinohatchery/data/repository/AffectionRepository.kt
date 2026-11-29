package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.AffectionDao
import com.dinohatchery.data.local.db.entity.AffectionEntity
import com.dinohatchery.data.local.db.entity.DailyPetEntity
import com.dinohatchery.domain.model.Affection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 명세 16절 호감도 저장소. 공룡 id → 호감도 + 날짜별 쓰다듬기 횟수.
 * 행이 없는 보유 공룡은 하트 1 로 본다([Affection.initial]) — 그 판단은 UseCase·화면이 보유 여부와 함께 한다.
 */
interface AffectionRepository {
    /** 기록이 있는 공룡만 키로 가진다. */
    val affections: Flow<Map<String, Affection>>

    suspend fun get(speciesId: String): Affection?

    suspend fun save(affection: Affection)

    /** 처음 부화한 공룡: 하트 1 로 시작한다. 이미 기록이 있으면 그대로 둔다. */
    suspend fun ensureStarted(speciesId: String)

    /** 그날 쓰다듬은 횟수(기록이 없으면 0). */
    fun petCount(dateKey: String): Flow<Int>

    suspend fun getPetCount(dateKey: String): Int

    /** 그날 횟수를 [count] 로 저장하고 지난 날 기록은 지운다. 트랜잭션 안에서 [getPetCount] 와 함께 부른다. */
    suspend fun setPetCount(dateKey: String, count: Int)
}

class RoomAffectionRepository @Inject constructor(
    private val dao: AffectionDao,
) : AffectionRepository {

    override val affections: Flow<Map<String, Affection>> =
        dao.observeAll().map { rows -> rows.associate { it.speciesId to it.toDomain() } }

    override suspend fun get(speciesId: String): Affection? = dao.get(speciesId)?.toDomain()

    override suspend fun save(affection: Affection) = dao.upsert(affection.toEntity())

    override suspend fun ensureStarted(speciesId: String) {
        dao.insertIgnore(Affection.initial(speciesId).toEntity())
    }

    override fun petCount(dateKey: String): Flow<Int> = dao.observePetCount(dateKey).map { it ?: 0 }

    override suspend fun getPetCount(dateKey: String): Int = dao.getPetCount(dateKey) ?: 0

    override suspend fun setPetCount(dateKey: String, count: Int) {
        dao.upsertPet(DailyPetEntity(dateKey = dateKey, count = count))
        dao.deletePetsOtherDays(dateKey)
    }

    private fun AffectionEntity.toDomain() = Affection(speciesId, points, level, rewardedLevel)

    private fun Affection.toEntity() = AffectionEntity(speciesId, points, level, rewardedLevel)
}
