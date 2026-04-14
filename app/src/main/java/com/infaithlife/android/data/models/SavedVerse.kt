package com.infaithlife.android.data.models

data class SavedVerse(
    val id: String,
    val verseId: String,
    val note: String,
    val createdAt: String,
    val verseNumber: Int,
    val text: String,
    val bookName: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val verseReference: String,
    val versionCode: String,
    val versionName: String,
    val languageCode: String,
    val languageName: String,
)

data class SavedVersesPage(
    val page: Int,
    val perPage: Int,
    val total: Int,
    val totalPages: Int,
    val items: List<SavedVerse>,
)
