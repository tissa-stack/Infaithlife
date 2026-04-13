package com.infaithlife.android.data.models

/** Canonical book row for a Bible version (online or offline). */
data class BibleBook(
    val id: String,
    val code: String,
    val name: String,
    val sortOrder: Int,
    val chapterCount: Int,
    val isOldTestament: Boolean,
)
