package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleSearchResponseDto(
    val success: Boolean? = null,
    val data: List<BibleSearchHitDto>? = null,
    val message: String? = null,
    val meta: BibleSearchMetaDto? = null,
)

data class BibleSearchHitDto(
    @SerializedName("verse_id") val verseId: String,
    @SerializedName("book_name") val bookName: String,
    @SerializedName("book_number") val bookNumber: Int,
    @SerializedName("chapter_number") val chapterNumber: Int,
    @SerializedName("verse_number") val verseNumber: Int,
    val text: String,
    @SerializedName("version_code") val versionCode: String,
)

data class BibleSearchMetaDto(
    val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 1,
)
