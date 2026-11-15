package com.dinohatchery.data.repository

import com.dinohatchery.data.local.datastore.SettingsDataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DataStorePlayCharacterRepository @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
) : PlayCharacterRepository {
    override val selectedSpeciesId: Flow<String?> = settingsDataStore.playCharacterId

    override suspend fun select(speciesId: String) = settingsDataStore.setPlayCharacterId(speciesId)

    override suspend fun clear() = settingsDataStore.clearPlayCharacterId()
}
