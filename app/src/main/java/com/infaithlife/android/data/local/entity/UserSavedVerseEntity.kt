package com.infaithlife.android.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "user_saved_verse",
    primaryKeys = ["ownerKey", "id"],
)
data class UserSavedVerseEntity(
    val ownerKey: String,
    /** Row id from `GET /bible/verses/saved`. */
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
