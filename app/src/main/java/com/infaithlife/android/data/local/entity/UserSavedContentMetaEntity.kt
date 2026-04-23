package com.infaithlife.android.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "user_saved_content_meta",
    primaryKeys = ["ownerKey"],
)
data class UserSavedContentMetaEntity(
    val ownerKey: String,
    /** `meta.total` from saved-verses API (may exceed loaded rows if sync fails mid-way). */
    val savedVersesServerTotal: Int,
    val lastSyncedAtEpochMs: Long,
)
