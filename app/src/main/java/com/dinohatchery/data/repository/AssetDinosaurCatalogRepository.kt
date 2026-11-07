package com.dinohatchery.data.repository

import com.dinohatchery.data.asset.DinosaurCatalogLoader
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** 처음 조회할 때 한 번만 json 을 읽고 메모리에 들고 있는다. */
@Singleton
class AssetDinosaurCatalogRepository @Inject constructor(
    private val loader: DinosaurCatalogLoader,
) : DinosaurCatalogRepository {

    private val mutex = Mutex()

    @Volatile
    private var cache: List<DinosaurSpecies>? = null

    override suspend fun getAll(): List<DinosaurSpecies> =
        cache ?: mutex.withLock { cache ?: loader.load().also { cache = it } }

    override suspend fun get(id: String): DinosaurSpecies? = getAll().firstOrNull { it.id == id }

    override suspend fun getByGrade(grade: EggGrade): List<DinosaurSpecies> = getAll().filter { it.grade == grade }
}
