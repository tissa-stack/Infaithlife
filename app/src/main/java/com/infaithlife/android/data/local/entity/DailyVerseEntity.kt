package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import com.infaithlife.android.domain.model.DailyVerse

/**
 * Cached daily verse keyed by `(scheduledDate, languageCode)`.
 * Freshness is determined by whether today's date matches [scheduledDate], not a time window.
 */
@Entity(
    tableName = "daily_verses",
    primaryKeys = ["scheduledDate", "languageCode"],
)
data class DailyVerseEntity(
    val scheduledDate: String,
    val languageCode: String,
    val id: String,
    val title: String,
    val verseReference: String,
    val verseText: String,
    val explanation: String,
    val versionName: String,
    val imageUrl: String?,
    val audioUrl: String?,
    val audioStatus: String?,
    val cachedAt: Long,
) {
    fun toDomain() = DailyVerse(
        id = id,
        title = title,
        verseReference = verseReference,
        verseText = verseText,
        explanation = explanation,
        versionName = versionName,
        languageCode = languageCode,
        imageUrl = imageUrl,
        audioUrl = audioUrl,
        audioStatus = audioStatus,
    )
}
