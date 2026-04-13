package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleChapterDetailDto(
    val id: String,
    @SerializedName("chapter_number") val chapterNumber: Int,
    @SerializedName("verse_count") val verseCount: Int,
    @SerializedName("book_name") val bookName: String,
    @SerializedName("book_number") val bookNumber: Int,
    @SerializedName("version_code") val versionCode: String,
    val verses: List<BibleVerseDto>? = null,
)

data class BibleVerseDto(
    val id: String,
    @SerializedName("verse_number") val verseNumber: Int,
    val text: String,
    @SerializedName("audio_url") val audioUrl: String? = null,
    @SerializedName("audio_status") val audioStatus: String? = null,
)
