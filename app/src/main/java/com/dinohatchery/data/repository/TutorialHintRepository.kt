package com.dinohatchery.data.repository

import com.dinohatchery.data.local.datastore.SettingsDataStore
import com.dinohatchery.domain.model.TutorialHint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 아이가 이미 해낸 손가락 안내 (D-322). DataStore 에 저장한다. */
interface TutorialHintRepository {
    val done: Flow<Set<TutorialHint>>

    suspend fun markDone(hint: TutorialHint)
}

class DataStoreTutorialHintRepository @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
) : TutorialHintRepository {
    override val done: Flow<Set<TutorialHint>> = settingsDataStore.doneTutorialHints.map { keys ->
        TutorialHint.entries.filterTo(mutableSetOf()) { it.storageKey in keys }
    }

    override suspend fun markDone(hint: TutorialHint) = settingsDataStore.markTutorialHintDone(hint.storageKey)
}
