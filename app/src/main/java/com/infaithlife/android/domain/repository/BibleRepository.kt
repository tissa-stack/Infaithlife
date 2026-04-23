package com.infaithlife.android.domain.repository

import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterAudio
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.BibleVerseAudio
import com.infaithlife.android.data.models.BibleCollection
import com.infaithlife.android.data.models.BibleSearchPage
import com.infaithlife.android.data.models.SavedVersesPage
import com.infaithlife.android.data.models.UserSavedContentSnapshot
import kotlinx.coroutines.flow.Flow

interface BibleRepository {

    suspend fun listVersions(): Result<List<Bible>>

    suspend fun listLanguages(): Result<List<BibleLanguage>>

    /** [versionCode] is the API `version` query param (e.g. `KJV`). */
    suspend fun listBooks(versionCode: String): Result<List<BibleBook>>

    /** [bookNumber] is the API `book_number` path (same as catalog `book_number`). */
    suspend fun listChapters(bookNumber: Int, versionCode: String): Result<List<BibleChapter>>

    suspend fun getChapter(
        bookNumber: Int,
        chapterNumber: Int,
        versionCode: String,
    ): Result<BibleChapterDetail>

    /** Full-text verse search; [q] must be 2–200 chars per API. */
    suspend fun searchVerses(
        q: String,
        versionCode: String,
        page: Int = 1,
        perPage: Int = 20,
    ): Result<BibleSearchPage>

    suspend fun getChapterAudio(
        bookNumber: Int,
        chapterNumber: Int,
        versionCode: String,
    ): Result<BibleChapterAudio>

    suspend fun saveVerse(
        verseId: String,
        note: String = "",
    ): Result<Unit>

    suspend fun listSavedVerses(
        page: Int = 1,
        perPage: Int = 20,
        search: String? = null,
        languageCode: String? = null,
        versionCode: String? = null,
        bookNumber: Int? = null,
        chapterNumber: Int? = null,
        sort: String = "newest",
    ): Result<SavedVersesPage>

    suspend fun unsaveVerse(verseId: String): Result<Unit>

    suspend fun getVerseAudio(verseId: String): Result<BibleVerseAudio>
    suspend fun createCollection(
        name: String,
        description: String = "",
    ): Result<BibleCollection>

    /** All verse collections for the current user (re-sync after login; local IDs alone are cleared on logout). */
    suspend fun listMyCollections(): Result<List<BibleCollection>>

    suspend fun getCollectionDetail(collectionId: String): Result<BibleCollection>

    /** In-memory/DB cache only — for instant UI before network (offline collection screen). */
    suspend fun peekCachedCollectionDetail(collectionId: String): BibleCollection?

    suspend fun addVerseToCollection(
        collectionId: String,
        verseId: String,
        note: String = "",
    ): Result<Unit>

    suspend fun removeVerseFromCollection(
        collectionId: String,
        verseId: String,
    ): Result<Unit>

    suspend fun deleteCollection(collectionId: String): Result<Unit>

    /**
     * Background prefetch for fresh installs:
     * fetches + caches bible versions and the books of the first (default) version
     * so the Bible screen has instant data on first open.
     * Safe to call concurrently; errors are swallowed silently.
     */
    suspend fun prefetchDefaultBible()

    /**
     * Pulls all saved verses (`per_page` 100, all pages) and collection summaries into Room for the
     * current session owner. Safe to call repeatedly; serialized with an internal lock.
     */
    suspend fun syncUserSavedBibleContentToLocal(): Result<Unit>

    fun observeUserSavedContentSnapshot(): Flow<UserSavedContentSnapshot>

    /** Collection list rows from Room (verses empty; [BibleCollection.verseCount] from list API). */
    fun observeUserCollectionSummariesForCache(): Flow<List<BibleCollection>>

    suspend fun getCachedCollectionIdsOrdered(): List<String>

    suspend fun removeCachedSavedVerse(verseId: String)
}

