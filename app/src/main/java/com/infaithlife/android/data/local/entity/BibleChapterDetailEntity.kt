package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleVerseLine

@Entity(
    tableName = "bible_chapter_details",
    primaryKeys = ["versionCode", "bookNumber", "chapterNumber"],
)
data class BibleChapterDetailEntity(
    val versionCode: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val id: String,
    val verseCount: Int,
    val bookName: String,
    /** Gson-serialised `List<BibleVerseLine>` — handled by [com.infaithlife.android.data.local.Converters]. */
    val versesJson: List<BibleVerseLine>,
    val cachedAt: Long,
) {
    fun toDomain() = BibleChapterDetail(
        id = id,
        chapterNumber = chapterNumber,
        verseCount = verseCount,
        bookName = bookName,
        bookNumber = bookNumber,
        versionCode = versionCode,
        verses = versesJson,
    )
}
