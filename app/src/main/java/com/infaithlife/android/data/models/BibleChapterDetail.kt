package com.infaithlife.android.data.models

/** Full chapter payload including all verses (from get-chapter API). */
data class BibleChapterDetail(
    val id: String,
    val chapterNumber: Int,
    val verseCount: Int,
    val bookName: String,
    val bookNumber: Int,
    val versionCode: String,
    val verses: List<BibleVerseLine>,
)
