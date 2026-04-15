package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import com.infaithlife.android.data.models.BibleChapter

@Entity(
    tableName = "bible_chapters",
    primaryKeys = ["id", "versionCode"],
    indices = [Index("bookNumber", "versionCode")],
)
data class BibleChapterEntity(
    val id: String,
    val versionCode: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val verseCount: Int,
    val audioUrl: String?,
    val audioStatus: String?,
    val cachedAt: Long,
) {
    fun toDomain() = BibleChapter(
        id = id,
        chapterNumber = chapterNumber,
        verseCount = verseCount,
        audioUrl = audioUrl,
        audioStatus = audioStatus,
    )
}
