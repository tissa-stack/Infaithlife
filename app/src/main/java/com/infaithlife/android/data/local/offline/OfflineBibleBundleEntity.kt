package com.infaithlife.android.data.local.offline

import androidx.room.Entity

@Entity(
    tableName = "offline_bible_bundle",
    primaryKeys = ["ownerKey", "versionCode"],
)
data class OfflineBibleBundleEntity(
    /** See [com.infaithlife.android.data.offline.OfflineDownloadOwnerResolver]. */
    val ownerKey: String,
    val versionCode: String,
    /** Original catalog row id so UI can match [com.infaithlife.android.data.models.Bible.id]. */
    val catalogBibleId: String,
    val versionName: String,
    val languageCode: String,
    val sortOrder: Int,
    val installedAt: Long,
    /** True once all chapter audio files have been saved locally (text is always complete after import). */
    val audioComplete: Boolean,
)
