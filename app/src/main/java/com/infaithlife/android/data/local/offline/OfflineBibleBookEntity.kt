package com.infaithlife.android.data.local.offline

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "offline_bible_book",
    primaryKeys = ["ownerKey", "versionCode", "bookNumber"],
    indices = [Index("ownerKey", "versionCode")],
)
data class OfflineBibleBookEntity(
    val ownerKey: String,
    val versionCode: String,
    val bookNumber: Int,
    /** Stable id for domain mapping. */
    val bookId: String,
    val name: String,
    val abbreviation: String,
    val isOldTestament: Boolean,
    val chapterCount: Int,
)
