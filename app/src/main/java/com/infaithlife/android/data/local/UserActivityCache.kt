package com.infaithlife.android.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.infaithlife.android.domain.model.UserActivityStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists last-known user activity stats for Profile so the UI can show them immediately
 * and only highlight updates when the server returns different values.
 *
 * Stored in the main session [DataStore]; cleared with [clear] on guest mode and when the store is wiped on logout.
 */
@Singleton
class UserActivityCache @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    /** `null` until the first successful write after login. */
    val snapshot: Flow<UserActivityStats?> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs.toStatsOrNull() }
        .distinctUntilChanged()

    suspend fun read(): UserActivityStats? =
        dataStore.data.first().toStatsOrNull()

    suspend fun write(stats: UserActivityStats) {
        dataStore.edit { p ->
            p[KEY_PRESENT] = true
            p[KEY_DAYS] = stats.daysActive
            p[KEY_VERSES] = stats.totalVersesRead
        }
    }

    suspend fun clear() {
        dataStore.edit { p ->
            p.remove(KEY_PRESENT)
            p.remove(KEY_DAYS)
            p.remove(KEY_VERSES)
        }
    }

    private fun Preferences.toStatsOrNull(): UserActivityStats? {
        if (this[KEY_PRESENT] != true) return null
        return UserActivityStats(
            daysActive = this[KEY_DAYS] ?: 0,
            totalVersesRead = this[KEY_VERSES] ?: 0,
        )
    }

    private companion object {
        val KEY_PRESENT = booleanPreferencesKey("activity_cache_present")
        val KEY_DAYS = intPreferencesKey("activity_cache_days_active")
        val KEY_VERSES = intPreferencesKey("activity_cache_verses_read")
    }
}
