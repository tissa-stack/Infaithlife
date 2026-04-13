package com.infaithlife.android.data.models

data class BibleChapter(
    val id: String,
    val chapterNumber: Int,
    val verseCount: Int,
    val audioUrl: String?,
    val audioStatus: String?,
)
