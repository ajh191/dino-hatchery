package com.dinohatchery.data.repository

import com.dinohatchery.data.asset.AbilityCatalogLoader
import com.dinohatchery.domain.ability.DinoAbilities
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** 공룡별 미니게임 능력 정적 데이터(assets/abilities.json, 명세 12절). 바뀌지 않는 데이터라 suspend 조회. */
interface AbilityCatalogRepository {
    /** speciesId → 능력. json 순서(도감 번호 순) 그대로. */
    suspend fun getAll(): Map<String, DinoAbilities>

    /** 그 공룡의 능력. 모르는 id 면 null. */
    suspend fun get(speciesId: String): DinoAbilities?
}

/** 처음 조회할 때 한 번만 json 을 읽고 메모리에 들고 있는다(AssetDinosaurCatalogRepository 와 같은 방식). */
@Singleton
class AssetAbilityCatalogRepository @Inject constructor(
    private val loader: AbilityCatalogLoader,
) : AbilityCatalogRepository {

    private val mutex = Mutex()

    @Volatile
    private var cache: Map<String, DinoAbilities>? = null

    override suspend fun getAll(): Map<String, DinoAbilities> =
        cache ?: mutex.withLock { cache ?: loader.load().also { cache = it } }

    override suspend fun get(speciesId: String): DinoAbilities? = getAll()[speciesId]
}
