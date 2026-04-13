package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleChapterDto(
    val id: String,
    @SerializedName("chapter_number") val chapterNumber: Int,
    @SerializedName("verse_count") val verseCount: Int,
    @SerializedName("audio_url") val audioUrl: String? = null,
    @SerializedName("audio_status") val audioStatus: String? = null,
)
