package com.dinohatchery.data.asset

import android.content.Context
import com.dinohatchery.core.coroutine.IoDispatcher
import com.dinohatchery.domain.model.DinosaurSpecies
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * app/src/main/assets/dinosaurs.json 을 읽는다. 파싱·검증은 [DinosaurCatalogParser] 가 맡는다.
 * 캐시는 AssetDinosaurCatalogRepository 가 들고 있으니 여기서는 매번 읽는다.
 */
class DinosaurCatalogLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun load(): List<DinosaurSpecies> = withContext(ioDispatcher) {
        val text = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        DinosaurCatalogParser.parse(text)
    }

    companion object {
        const val ASSET_FILE_NAME = "dinosaurs.json"
    }
}
