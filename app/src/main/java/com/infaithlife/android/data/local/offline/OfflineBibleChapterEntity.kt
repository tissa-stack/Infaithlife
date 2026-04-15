package com.infaithlife.android.data.local.offline

import androidx.room.Entity
import androidx.room.Index
import com.infaithlife.android.data.models.BibleVerseLine

@Entity(
    tableName = "offline_bible_chapter",
    primaryKeys = ["ownerKey", "versionCode", "bookNumber", "chapterNumber"],
    indices = [Index("ownerKey", "versionCode", "bookNumber")],
)
data class OfflineBibleChapterEntity(
    val ownerKey: String,
    val versionCode: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val chapterId: String,
    val bookName: String,
    val verseCount: Int,
    val versesJson: List<BibleVerseLine>,
)
