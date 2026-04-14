package com.infaithlife.android.data.models

data class BibleCollection(
    val id: String,
    val name: String,
    val description: String,
    val verseCount: Int,
    val createdAt: String,
    val updatedAt: String,
    val verses: List<SavedVerse> = emptyList(),
)
