package com.infaithlife.android.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VerseCollectionsLocalStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    val collectionIds: Flow<List<String>> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            prefs[KEY_IDS]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                .orEmpty()
        }

    suspend fun rememberCollectionId(id: String) {
        val trimmed = id.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { p ->
            val cur = p[KEY_IDS]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            cur.add(trimmed)
            p[KEY_IDS] = cur.joinToString(",")
        }
    }

    /**
     * Replaces the stored id set (e.g. after fetching the full list from the API).
     * Empty [ids] clears the key.
     */
    suspend fun replaceCollectionIds(ids: Collection<String>) {
        dataStore.edit { p ->
            val distinct = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (distinct.isEmpty()) {
                p.remove(KEY_IDS)
            } else {
                p[KEY_IDS] = distinct.joinToString(",")
            }
        }
    }

    suspend fun removeCollectionId(id: String) {
        val trimmed = id.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { p ->
            val cur = p[KEY_IDS]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            cur.remove(trimmed)
            if (cur.isEmpty()) {
                p.remove(KEY_IDS)
            } else {
                p[KEY_IDS] = cur.joinToString(",")
            }
        }
    }

    private companion object {
        val KEY_IDS = stringPreferencesKey("verse_collection_ids")
    }
}
