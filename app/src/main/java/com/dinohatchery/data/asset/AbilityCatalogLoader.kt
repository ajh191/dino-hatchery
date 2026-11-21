package com.dinohatchery.data.asset

import android.content.Context
import com.dinohatchery.core.coroutine.IoDispatcher
import com.dinohatchery.domain.ability.DinoAbilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * app/src/main/assets/abilities.json 을 읽는다 (명세 12-6). 파싱·검증은 [AbilityCatalogParser] 가 맡는다.
 * 캐시는 AssetAbilityCatalogRepository 가 들고 있으니 여기서는 매번 읽는다.
 */
class AbilityCatalogLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun load(): Map<String, DinoAbilities> = withContext(ioDispatcher) {
        val text = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        AbilityCatalogParser.parse(text)
    }

    companion object {
        const val ASSET_FILE_NAME = "abilities.json"
    }
}
