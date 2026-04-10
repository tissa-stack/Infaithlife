package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DailyVerseDto(
    val id: String?,
    val title: String?,
    @SerializedName("verse_reference") val verseReference: String?,
    @SerializedName("verse_text") val verseText: String?,
    val explanation: String?,
    @SerializedName("version_name") val versionName: String?,
    @SerializedName("language_code") val languageCode: String?,
    @SerializedName("scheduled_date") val scheduledDate: String?,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("audio_url") val audioUrl: String?,
    @SerializedName("audio_status") val audioStatus: String?,
    val category: String?,
    val tags: List<String>?,
)
