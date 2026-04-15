package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.infaithlife.android.data.models.Bible

@Entity(tableName = "bible_versions")
data class BibleVersionEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val languageCode: String,
    val sortOrder: Int,
    val cachedAt: Long,
) {
    fun toDomain() = Bible(
        id = id,
        shortName = code,
        fullName = name,
        languageCode = languageCode,
        sortOrder = sortOrder,
    )
}
