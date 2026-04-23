package com.infaithlife.android.data.local

import com.infaithlife.android.data.local.entity.UserCollectionSummaryEntity
import com.infaithlife.android.data.local.entity.UserSavedVerseEntity
import com.infaithlife.android.data.models.BibleCollection
import com.infaithlife.android.data.models.SavedVerse

internal fun SavedVerse.toEntity(ownerKey: String): UserSavedVerseEntity =
    UserSavedVerseEntity(
        ownerKey = ownerKey,
        id = id,
        verseId = verseId,
        note = note,
        createdAt = createdAt,
        verseNumber = verseNumber,
        text = text,
        bookName = bookName,
        bookNumber = bookNumber,
        chapterNumber = chapterNumber,
        verseReference = verseReference,
        versionCode = versionCode,
        versionName = versionName,
        languageCode = languageCode,
        languageName = languageName,
    )

internal fun UserSavedVerseEntity.toSavedVerse(): SavedVerse =
    SavedVerse(
        id = id,
        verseId = verseId,
        note = note,
        createdAt = createdAt,
        verseNumber = verseNumber,
        text = text,
        bookName = bookName,
        bookNumber = bookNumber,
        chapterNumber = chapterNumber,
        verseReference = verseReference,
        versionCode = versionCode,
        versionName = versionName,
        languageCode = languageCode,
        languageName = languageName,
    )

internal fun UserCollectionSummaryEntity.toBibleCollection(): BibleCollection =
    BibleCollection(
        id = collectionId,
        name = name,
        description = "",
        verseCount = verseCount,
        createdAt = "",
        updatedAt = "",
        verses = cachedVerses,
    )
