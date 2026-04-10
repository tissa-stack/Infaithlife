package com.infaithlife.android.domain.model

data class DailyVerse(
    val id: String,
    val title: String,
    val verseReference: String,
    val verseText: String,
    val explanation: String,
    val versionName: String,
    val languageCode: String,
    val imageUrl: String?,
    val audioUrl: String?,
    val audioStatus: String?,
)
