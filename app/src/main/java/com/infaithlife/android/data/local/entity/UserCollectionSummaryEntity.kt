package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import com.infaithlife.android.data.models.SavedVerse

@Entity(
    tableName = "user_collection_summary",
    primaryKeys = ["ownerKey", "collectionId"],
)
data class UserCollectionSummaryEntity(
    val ownerKey: String,
    val collectionId: String,
    val name: String,
    val verseCount: Int,
    /** Preserves API list order within a sync. */
    val listOrdinal: Int,
    val previewVerseText: String? = null,
    val previewVerseReference: String? = null,
    /** Verses from last successful `GET /collections/{id}` (or bulk sync). */
    val cachedVerses: List<SavedVerse> = emptyList(),
)
