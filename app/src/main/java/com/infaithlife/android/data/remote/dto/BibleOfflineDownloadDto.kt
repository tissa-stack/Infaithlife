package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Response from `GET /api/v1/bible/versions/{code}/download`. */
data class BibleOfflineDownloadDto(
    @SerializedName("version_code") val versionCode: String,
    @SerializedName("version_name") val versionName: String,
    @SerializedName("language_code") val languageCode: String,
    @SerializedName("books") val books: List<BibleOfflineDownloadBookDto> = emptyList(),
)

data class BibleOfflineDownloadBookDto(
    @SerializedName("book_number") val bookNumber: Int,
    @SerializedName("name") val name: String,
    @SerializedName("abbreviation") val abbreviation: String? = null,
    @SerializedName("testament") val testament: String? = null,
    @SerializedName("chapters") val chapters: List<BibleOfflineDownloadChapterDto> = emptyList(),
)

data class BibleOfflineDownloadChapterDto(
    @SerializedName("chapter_number") val chapterNumber: Int,
    @SerializedName("verses") val verses: List<BibleOfflineDownloadVerseDto> = emptyList(),
)

data class BibleOfflineDownloadVerseDto(
    @SerializedName("id") val id: String,
    @SerializedName("verse_number") val verseNumber: Int,
    @SerializedName("text") val text: String,
)
