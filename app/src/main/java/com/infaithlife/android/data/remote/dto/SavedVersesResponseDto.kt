package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SavedVersesResponseDto(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("data") val data: List<SavedVerseItemDto>? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("meta") val meta: SavedVersesMetaDto? = null,
)

data class SavedVersesMetaDto(
    @SerializedName("page") val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 1,
)

data class SavedVerseItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("verse_id") val verseId: String,
    @SerializedName("note") val note: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("verse") val verse: SavedVerseDetailDto,
)

data class SavedVerseDetailDto(
    @SerializedName("id") val id: String,
    @SerializedName("verse_number") val verseNumber: Int,
    @SerializedName("text") val text: String,
    @SerializedName("audio_url") val audioUrl: String? = null,
    @SerializedName("audio_status") val audioStatus: String? = null,
    @SerializedName("book_name") val bookName: String,
    @SerializedName("book_number") val bookNumber: Int,
    @SerializedName("chapter_number") val chapterNumber: Int,
    @SerializedName("verse_reference") val verseReference: String,
    @SerializedName("version_code") val versionCode: String? = null,
    @SerializedName("version_name") val versionName: String? = null,
    @SerializedName("language_code") val languageCode: String? = null,
    @SerializedName("language_name") val languageName: String? = null,
)
