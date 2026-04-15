package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.infaithlife.android.data.models.BibleLanguage

@Entity(tableName = "bible_languages")
data class BibleLanguageEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val nativeName: String,
    val hasAudio: Boolean,
    val cachedAt: Long,
) {
    fun toDomain() = BibleLanguage(
        id = id,
        code = code,
        displayName = name.trim().ifEmpty { nativeName.trim() }.ifEmpty { code },
        nativeName = nativeName,
        hasAudio = hasAudio,
    )
}
