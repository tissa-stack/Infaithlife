package com.infaithlife.android.data.local.offline

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineBibleDao {

    @Query("SELECT * FROM offline_bible_bundle WHERE ownerKey = :ownerKey")
    fun observeBundles(ownerKey: String): Flow<List<OfflineBibleBundleEntity>>

    @Query("SELECT * FROM offline_bible_bundle WHERE ownerKey = :ownerKey ORDER BY sortOrder ASC, versionCode ASC")
    suspend fun getAllBundles(ownerKey: String): List<OfflineBibleBundleEntity>

    @Query("SELECT * FROM offline_bible_bundle WHERE ownerKey = :ownerKey AND versionCode = :code LIMIT 1")
    suspend fun getBundle(ownerKey: String, code: String): OfflineBibleBundleEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM offline_bible_bundle WHERE ownerKey = :ownerKey AND versionCode = :code)")
    suspend fun hasBundle(ownerKey: String, code: String): Boolean

    @Query("SELECT * FROM offline_bible_book WHERE ownerKey = :ownerKey AND versionCode = :code ORDER BY bookNumber ASC")
    suspend fun listBooks(ownerKey: String, code: String): List<OfflineBibleBookEntity>

    @Query(
        """
        SELECT * FROM offline_bible_chapter
        WHERE ownerKey = :ownerKey AND versionCode = :code AND bookNumber = :bookNumber AND chapterNumber = :chapterNumber
        LIMIT 1
        """,
    )
    suspend fun getChapter(ownerKey: String, code: String, bookNumber: Int, chapterNumber: Int): OfflineBibleChapterEntity?

    @Query(
        """
        SELECT chapterNumber, verseCount FROM offline_bible_chapter
        WHERE ownerKey = :ownerKey AND versionCode = :code AND bookNumber = :bookNumber
        ORDER BY chapterNumber ASC
        """,
    )
    suspend fun listChapterRows(ownerKey: String, code: String, bookNumber: Int): List<OfflineChapterRow>

    @Query(
        """
        SELECT bookNumber, chapterNumber FROM offline_bible_chapter
        WHERE ownerKey = :ownerKey AND versionCode = :code
        ORDER BY bookNumber ASC, chapterNumber ASC
        """,
    )
    suspend fun listAllChapterPairs(ownerKey: String, code: String): List<OfflineChapterPair>

    @Query(
        """
        SELECT * FROM offline_bible_audio
        WHERE ownerKey = :ownerKey AND versionCode = :code AND bookNumber = :bookNumber AND chapterNumber = :chapterNumber
        LIMIT 1
        """,
    )
    suspend fun getAudio(ownerKey: String, code: String, bookNumber: Int, chapterNumber: Int): OfflineBibleAudioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBundle(bundle: OfflineBibleBundleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<OfflineBibleBookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<OfflineBibleChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudio(row: OfflineBibleAudioEntity)

    @Query("DELETE FROM offline_bible_audio WHERE ownerKey = :ownerKey AND versionCode = :code")
    suspend fun deleteAudioForVersion(ownerKey: String, code: String)

    @Query("DELETE FROM offline_bible_chapter WHERE ownerKey = :ownerKey AND versionCode = :code")
    suspend fun deleteChaptersForVersion(ownerKey: String, code: String)

    @Query("DELETE FROM offline_bible_book WHERE ownerKey = :ownerKey AND versionCode = :code")
    suspend fun deleteBooksForVersion(ownerKey: String, code: String)

    @Query("DELETE FROM offline_bible_bundle WHERE ownerKey = :ownerKey AND versionCode = :code")
    suspend fun deleteBundleRow(ownerKey: String, code: String)

    @Transaction
    suspend fun replaceTextBundle(
        bundle: OfflineBibleBundleEntity,
        books: List<OfflineBibleBookEntity>,
        chapters: List<OfflineBibleChapterEntity>,
    ) {
        val owner = bundle.ownerKey
        val code = bundle.versionCode
        deleteAudioForVersion(owner, code)
        deleteChaptersForVersion(owner, code)
        deleteBooksForVersion(owner, code)
        deleteBundleRow(owner, code)
        insertBundle(bundle.copy(audioComplete = false))
        insertBooks(books)
        insertChapters(chapters)
    }

    @Query("UPDATE offline_bible_bundle SET audioComplete = :done WHERE ownerKey = :ownerKey AND versionCode = :code")
    suspend fun setAudioComplete(ownerKey: String, code: String, done: Boolean)
}

/** Minimal row for building chapter list without loading verse blobs. */
data class OfflineChapterRow(
    val chapterNumber: Int,
    val verseCount: Int,
)

data class OfflineChapterPair(
    val bookNumber: Int,
    val chapterNumber: Int,
)
