package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import com.infaithlife.android.data.models.BibleBook

@Entity(
    tableName = "bible_books",
    primaryKeys = ["id", "versionCode"],
    indices = [Index("versionCode"), Index("versionCode", "bookNumber")],
)
data class BibleBookEntity(
    val id: String,
    val versionCode: String,
    val bookNumber: Int,
    val name: String,
    val abbreviation: String,
    val isOldTestament: Boolean,
    val chapterCount: Int,
    val cachedAt: Long,
) {
    fun toDomain() = BibleBook(
        id = id,
        code = abbreviation,
        name = name,
        sortOrder = bookNumber,
        chapterCount = chapterCount,
        isOldTestament = isOldTestament,
    )
}
