package com.infaithlife.android.data.models

data class BibleSearchHit(
    val verseId: String,
    val bookName: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val verseNumber: Int,
    val text: String,
    val versionCode: String,
)

data class BibleSearchPage(
    val items: List<BibleSearchHit>,
    val page: Int,
    val perPage: Int,
    val total: Int,
    val totalPages: Int,
)
