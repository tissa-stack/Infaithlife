package com.infaithlife.android.data.offline

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Stable per-account key for offline Bible rows. Survives logout: session DataStore is cleared,
 * but Room + [offlineIdentityDataStore] keep data so the same account sees downloads again after sign-in.
 *
 * - OAuth: `oauth:<JWT sub>`
 * - Guest: `guest:<UUID>` persisted in [offlineIdentityDataStore] (not cleared by [SessionRepository.clearAll]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class OfflineDownloadOwnerResolver @Inject constructor(
    private val sessionDataStore: DataStore<Preferences>,
    @Named("offline_identity") private val offlineIdentityDataStore: DataStore<Preferences>,
) {

    fun observeOwnerKey(): Flow<String?> =
        sessionDataStore.data
            .catch { emit(emptyPreferences()) }
            .mapLatest { prefs -> resolveOwnerKey(prefs) }

    suspend fun currentOwnerKey(): String? {
        val prefs = sessionDataStore.data.first()
        return resolveOwnerKey(prefs)
    }

    private suspend fun resolveOwnerKey(prefs: Preferences): String? {
        val access = prefs[KEY_SESSION_ACCESS].orEmpty().trim()
        if (access.isEmpty()) return null
        val isGuest = prefs[KEY_SESSION_GUEST] == true
        return if (isGuest) {
            "guest:${ensureGuestLocalId()}"
        } else {
            val sub = decodeJwtSub(access)?.trim().orEmpty()
            if (sub.isEmpty()) null else "oauth:$sub"
        }
    }

    private suspend fun ensureGuestLocalId(): String {
        val existing = offlineIdentityDataStore.data.first()[KEY_GUEST_LOCAL_ID]?.trim().orEmpty()
        if (existing.isNotEmpty()) return existing
        val newId = UUID.randomUUID().toString()
        offlineIdentityDataStore.edit { it[KEY_GUEST_LOCAL_ID] = newId }
        return newId
    }

    private fun decodeJwtSub(jwt: String): String? = runCatching {
        val parts = jwt.split('.')
        if (parts.size < 2) return@runCatching null
        val payload = parts[1]
        val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
        val jsonBytes = android.util.Base64.decode(padded, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
        val json = jsonBytes.toString(Charsets.UTF_8)
        val sub = JSONObject(json).optString("sub", "")
        sub.takeIf { it.isNotBlank() }
    }.getOrNull()

    private companion object {
        val KEY_SESSION_ACCESS = stringPreferencesKey("access_token")
        val KEY_SESSION_GUEST = booleanPreferencesKey("is_guest")
        val KEY_GUEST_LOCAL_ID = stringPreferencesKey("guest_offline_local_id")
    }
}
