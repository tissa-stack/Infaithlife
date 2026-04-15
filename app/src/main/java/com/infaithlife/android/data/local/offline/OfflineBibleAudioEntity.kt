package com.infaithlife.android.data.local.offline

import androidx.room.Entity
import androidx.room.Index
import com.infaithlife.android.data.models.BibleVerseTiming

@Entity(
    tableName = "offline_bible_audio",
    primaryKeys = ["ownerKey", "versionCode", "bookNumber", "chapterNumber"],
    indices = [Index("ownerKey", "versionCode")],
)
data class OfflineBibleAudioEntity(
    val ownerKey: String,
    val versionCode: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val chapterId: String,
    val bookName: String,
    /** Absolute path on device; played via `file://` URI. */
    val localFilePath: String,
    val audioStatus: String,
    val audioDurationMs: Long,
    val verseTimingsJson: List<BibleVerseTiming>,
)
