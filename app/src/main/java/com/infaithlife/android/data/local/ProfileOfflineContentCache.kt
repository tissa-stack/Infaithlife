package com.infaithlife.android.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.infaithlife.android.data.offline.OfflineDownloadOwnerResolver
import com.infaithlife.android.data.remote.dto.UserProfileResponseDto
import com.infaithlife.android.domain.model.UserActivityStats
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.profile.SavedVerseListEntry
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class ProfileOfflineContentCache @Inject constructor(
    @Named("offline_identity") private val dataStore: DataStore<Preferences>,
    private val gson: Gson,
    private val ownerResolver: OfflineDownloadOwnerResolver,
) {
    private val collectionDetailsType = object : TypeToken<CollectionDetailsEnvelope>() {}.type

    private suspend fun currentOwner(): String? = ownerResolver.currentOwnerKey()

    suspend fun readSavedVerses(): Pair<List<SavedVerseListEntry>, Int>? {
        val owner = currentOwner() ?: return null
        val raw = dataStore.data.first()[KEY_SAVED_VERSES].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val parsed = gson.fromJson(raw, SavedVersesEnvelope::class.java)
            if (parsed.owner != owner) return null
            parsed.verses to parsed.totalCount
        }.getOrNull()
    }

    suspend fun writeSavedVerses(verses: List<SavedVerseListEntry>, totalCount: Int) {
        val owner = currentOwner() ?: return
        val json = gson.toJson(SavedVersesEnvelope(owner, verses, totalCount))
        dataStore.edit { it[KEY_SAVED_VERSES] = json }
    }

    suspend fun readCollections(): List<BibleCollectionItem>? {
        val owner = currentOwner() ?: return null
        val raw = dataStore.data.first()[KEY_COLLECTIONS].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val parsed = gson.fromJson(raw, CollectionsEnvelope::class.java)
            if (parsed.owner != owner) return null
            parsed.rows
        }.getOrNull()
    }

    suspend fun writeCollections(rows: List<BibleCollectionItem>) {
        val owner = currentOwner() ?: return
        val json = gson.toJson(CollectionsEnvelope(owner, rows))
        dataStore.edit { it[KEY_COLLECTIONS] = json }
    }

    suspend fun readEditProfile(): Pair<UserProfileResponseDto, Boolean>? {
        val owner = currentOwner() ?: return null
        val raw = dataStore.data.first()[KEY_EDIT_PROFILE].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val parsed = gson.fromJson(raw, EditProfileEnvelope::class.java)
            if (parsed.owner != owner) return null
            parsed.profile to parsed.isVerified
        }.getOrNull()
    }

    suspend fun writeEditProfile(profile: UserProfileResponseDto, isVerified: Boolean) {
        val owner = currentOwner() ?: return
        val json = gson.toJson(EditProfileEnvelope(owner, profile, isVerified))
        dataStore.edit { it[KEY_EDIT_PROFILE] = json }
    }

    suspend fun readActivityStats(): UserActivityStats? {
        val owner = currentOwner() ?: return null
        val raw = dataStore.data.first()[KEY_ACTIVITY_STATS].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val parsed = gson.fromJson(raw, ActivityStatsEnvelope::class.java)
            if (parsed.owner != owner) return null
            UserActivityStats(
                daysActive = parsed.daysActive,
                totalVersesRead = parsed.totalVersesRead,
            )
        }.getOrNull()
    }

    suspend fun writeActivityStats(stats: UserActivityStats) {
        val owner = currentOwner() ?: return
        val json = gson.toJson(
            ActivityStatsEnvelope(
                owner = owner,
                daysActive = stats.daysActive,
                totalVersesRead = stats.totalVersesRead,
            ),
        )
        dataStore.edit { it[KEY_ACTIVITY_STATS] = json }
    }

    suspend fun readCollectionVerses(collectionId: String): List<SavedVerseListEntry>? {
        val owner = currentOwner() ?: return null
        val id = collectionId.trim()
        if (id.isEmpty()) return null
        val raw = dataStore.data.first()[KEY_COLLECTION_DETAILS].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val parsed = gson.fromJson(raw, collectionDetailsType) as CollectionDetailsEnvelope
            if (parsed.owner != owner) return null
            parsed.details[id]
        }.getOrNull()
    }

    suspend fun writeCollectionVerses(collectionId: String, verses: List<SavedVerseListEntry>) {
        val owner = currentOwner() ?: return
        val id = collectionId.trim()
        if (id.isEmpty()) return
        dataStore.edit { prefs ->
            val raw = prefs[KEY_COLLECTION_DETAILS].orEmpty()
            val existing = runCatching {
                gson.fromJson(raw, collectionDetailsType) as CollectionDetailsEnvelope
            }.getOrNull()
            val baseDetails =
                if (existing != null && existing.owner == owner) {
                    existing.details.toMutableMap()
                } else {
                    mutableMapOf()
                }
            baseDetails[id] = verses
            prefs[KEY_COLLECTION_DETAILS] = gson.toJson(
                CollectionDetailsEnvelope(owner, baseDetails),
            )
        }
    }

    suspend fun removeCollectionFromCache(collectionId: String) {
        val owner = currentOwner() ?: return
        val id = collectionId.trim()
        if (id.isEmpty()) return
        dataStore.edit { prefs ->
            val raw = prefs[KEY_COLLECTION_DETAILS].orEmpty()
            val existing = runCatching {
                gson.fromJson(raw, collectionDetailsType) as CollectionDetailsEnvelope
            }.getOrNull() ?: return@edit
            if (existing.owner != owner) return@edit
            val next = existing.details.toMutableMap()
            next.remove(id)
            if (next.isEmpty()) {
                prefs.remove(KEY_COLLECTION_DETAILS)
            } else {
                prefs[KEY_COLLECTION_DETAILS] = gson.toJson(
                    CollectionDetailsEnvelope(owner, next),
                )
            }
        }
    }

    private data class SavedVersesEnvelope(
        val owner: String,
        val verses: List<SavedVerseListEntry>,
        val totalCount: Int,
    )

    private data class CollectionsEnvelope(
        val owner: String,
        val rows: List<BibleCollectionItem>,
    )

    private data class EditProfileEnvelope(
        val owner: String,
        val profile: UserProfileResponseDto,
        val isVerified: Boolean,
    )

    private data class ActivityStatsEnvelope(
        val owner: String,
        val daysActive: Int,
        val totalVersesRead: Int,
    )

    private data class CollectionDetailsEnvelope(
        val owner: String,
        /** collectionId → verses */
        val details: Map<String, List<SavedVerseListEntry>>,
    )

    private companion object {
        val KEY_SAVED_VERSES = stringPreferencesKey("profile_offline_saved_verses_v1")
        val KEY_COLLECTIONS = stringPreferencesKey("profile_offline_collections_v1")
        val KEY_EDIT_PROFILE = stringPreferencesKey("profile_offline_edit_profile_v1")
        val KEY_ACTIVITY_STATS = stringPreferencesKey("profile_offline_activity_stats_v1")
        val KEY_COLLECTION_DETAILS = stringPreferencesKey("profile_offline_collection_details_v1")
    }
}
