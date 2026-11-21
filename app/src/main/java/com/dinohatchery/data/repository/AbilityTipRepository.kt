package com.dinohatchery.data.repository

import com.dinohatchery.data.local.datastore.SettingsDataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** 능력 안내 말풍선을 본 기록 (명세 12-2: 공룡별로 처음 플레이할 때 한 번만). DataStore 에 저장한다. */
interface AbilityTipRepository {
    /** 안내를 이미 본 공룡 id. */
    val seenSpeciesIds: Flow<Set<String>>

    suspend fun markSeen(speciesId: String)
}

class DataStoreAbilityTipRepository @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
) : AbilityTipRepository {
    override val seenSpeciesIds: Flow<Set<String>> = settingsDataStore.seenAbilityTips

    override suspend fun markSeen(speciesId: String) = settingsDataStore.markAbilityTipSeen(speciesId)
}
