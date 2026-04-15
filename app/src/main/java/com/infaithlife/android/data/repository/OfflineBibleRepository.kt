package com.infaithlife.android.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi

import com.infaithlife.android.data.local.offline.OfflineBibleBookEntity
import com.infaithlife.android.data.local.offline.OfflineBibleBundleEntity
import com.infaithlife.android.data.local.offline.OfflineBibleChapterEntity
import com.infaithlife.android.data.local.offline.OfflineBibleDao
import com.infaithlife.android.data.local.offline.OfflineBibleDatabase
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleVerseLine
import com.infaithlife.android.data.offline.OfflineDownloadOwnerResolver
import com.infaithlife.android.data.remote.api.BibleApiService
import com.infaithlife.android.data.remote.dto.BibleOfflineDownloadDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Full offline Bible text (JSON import). Rows are scoped per account via [OfflineDownloadOwnerResolver];
 * data remains after logout and is shown again when that account signs back in.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class OfflineBibleRepository @Inject constructor(
    private val offlineDb: OfflineBibleDatabase,
    private val bibleApi: BibleApiService,
    private val ownerResolver: OfflineDownloadOwnerResolver,
) {

    private val dao: OfflineBibleDao get() = offlineDb.offlineBibleDao()

    fun observeInstalledBibles(): Flow<List<Bible>> =
        ownerResolver.observeOwnerKey().flatMapLatest { key ->
            if (key.isNullOrBlank()) flowOf(emptyList())
            else dao.observeBundles(key).map { rows -> rows.map { it.toBible() } }
        }

    suspend fun listInstalled(): List<Bible> {
        val key = ownerResolver.currentOwnerKey() ?: return emptyList()
        return dao.getAllBundles(key).map { it.toBible() }
    }

    suspend fun hasFullOffline(versionCode: String): Boolean {
        val key = ownerResolver.currentOwnerKey() ?: return false
        return dao.hasBundle(key, versionCode.trim())
    }

    suspend fun listBooks(versionCode: String): List<BibleBook> {
        val key = ownerResolver.currentOwnerKey() ?: return emptyList()
        val code = versionCode.trim()
        return dao.listBooks(key, code).map { it.toDomain() }
    }

    suspend fun listChapters(bookNumber: Int, versionCode: String): List<BibleChapter> {
        val key = ownerResolver.currentOwnerKey() ?: return emptyList()
        val code = versionCode.trim()
        val rows = dao.listChapterRows(key, code, bookNumber)
        return rows.map { row ->
            BibleChapter(
                id = syntheticChapterId(code, bookNumber, row.chapterNumber),
                chapterNumber = row.chapterNumber,
                verseCount = row.verseCount.coerceAtLeast(0),
                audioUrl = "stream_online",
                audioStatus = "online",
            )
        }
    }

    suspend fun getChapter(bookNumber: Int, chapterNumber: Int, versionCode: String): BibleChapterDetail? {
        val key = ownerResolver.currentOwnerKey() ?: return null
        val code = versionCode.trim()
        val row = dao.getChapter(key, code, bookNumber, chapterNumber) ?: return null
        val verses = row.versesJson.sortedBy { it.number }
        return BibleChapterDetail(
            id = row.chapterId,
            chapterNumber = row.chapterNumber,
            verseCount = row.verseCount,
            bookName = row.bookName,
            bookNumber = row.bookNumber,
            versionCode = code,
            verses = verses,
        )
    }

    /**
     * Download JSON + import scripture text only (audio remains streamed online).
     * [onProgress] is 0f..1f for the whole operation.
     */
    suspend fun downloadFullBible(
        catalogBible: Bible,
        onProgress: suspend (Float) -> Unit,
    ): Result<Unit> {
        val ownerKey = ownerResolver.currentOwnerKey()
            ?: return Result.failure(IllegalStateException("Sign in required to download"))
        val code = catalogBible.shortName.trim()
        if (code.isEmpty()) return Result.failure(IllegalArgumentException("version code required"))
        return try {
            withContext(Dispatchers.IO) {
                onProgress(0.02f)
                val dto = bibleApi.downloadOfflineBible(code)
                onProgress(0.08f)

                val (bundle, books, chapters) = dto.toEntities(ownerKey, catalogBible)
                dao.replaceTextBundle(bundle, books, chapters)
                onProgress(0.12f)

                val smoothSteps = dto.books.size.coerceAtLeast(1)
                dto.books.forEachIndexed { index, _ ->
                    val fraction = (index + 1).toFloat() / smoothSteps.toFloat()
                    onProgress(0.12f + 0.76f * fraction)
                }
                dao.setAudioComplete(ownerKey, code, true)
                onProgress(1f)
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            withContext(Dispatchers.IO) {
                runCatching { purgeVersion(ownerKey, code) }
            }
            Result.failure(t)
        }
    }

    suspend fun purgeVersion(versionCode: String) {
        val key = ownerResolver.currentOwnerKey() ?: return
        purgeVersion(key, versionCode.trim())
    }

    private suspend fun purgeVersion(ownerKey: String, versionCode: String) {
        val code = versionCode.trim()
        if (code.isEmpty()) return
        dao.deleteAudioForVersion(ownerKey, code)
        dao.deleteChaptersForVersion(ownerKey, code)
        dao.deleteBooksForVersion(ownerKey, code)
        dao.deleteBundleRow(ownerKey, code)
    }

    private fun syntheticChapterId(versionCode: String, book: Int, chapter: Int) =
        "offline_ch_${versionCode}_${book}_$chapter"

    private fun BibleOfflineDownloadDto.toEntities(
        ownerKey: String,
        catalog: Bible,
    ): Triple<OfflineBibleBundleEntity, List<OfflineBibleBookEntity>, List<OfflineBibleChapterEntity>> {
        val vCode = versionCode.trim().ifEmpty { catalog.shortName.trim() }
        val now = System.currentTimeMillis()
        val bundle = OfflineBibleBundleEntity(
            ownerKey = ownerKey,
            versionCode = vCode,
            catalogBibleId = catalog.id,
            versionName = versionName.ifBlank { catalog.fullName },
            languageCode = languageCode.ifBlank { catalog.languageCode },
            sortOrder = catalog.sortOrder,
            installedAt = now,
            audioComplete = false,
        )
        val bookEntities = ArrayList<OfflineBibleBookEntity>()
        val chapterEntities = ArrayList<OfflineBibleChapterEntity>()
        for (book in books) {
            val bn = book.bookNumber
            val old = book.testament.toBooleanOldTestamentStrict() ?: (bn in 1..39)
            val chCount = book.chapters.size.coerceAtLeast(1)
            bookEntities += OfflineBibleBookEntity(
                ownerKey = ownerKey,
                versionCode = vCode,
                bookNumber = bn,
                bookId = "offline_book_${vCode}_$bn",
                name = book.name.trim(),
                abbreviation = book.abbreviation?.trim().orEmpty(),
                isOldTestament = old,
                chapterCount = chCount,
            )
            for (ch in book.chapters) {
                val cn = ch.chapterNumber
                val verseLines = ch.verses.map { v ->
                    BibleVerseLine(
                        id = v.id.trim(),
                        number = v.verseNumber,
                        text = v.text.trim(),
                        audioUrl = null,
                        audioStatus = null,
                    )
                }
                chapterEntities += OfflineBibleChapterEntity(
                    ownerKey = ownerKey,
                    versionCode = vCode,
                    bookNumber = bn,
                    chapterNumber = cn,
                    chapterId = syntheticChapterId(vCode, bn, cn),
                    bookName = book.name.trim(),
                    verseCount = verseLines.size.coerceAtLeast(0),
                    versesJson = verseLines,
                )
            }
        }
        return Triple(bundle, bookEntities, chapterEntities)
    }

    private fun OfflineBibleBundleEntity.toBible() = Bible(
        id = catalogBibleId,
        shortName = versionCode,
        fullName = versionName,
        languageCode = languageCode,
        sortOrder = sortOrder,
    )

    private fun OfflineBibleBookEntity.toDomain() = BibleBook(
        id = bookId,
        code = abbreviation,
        name = name,
        sortOrder = bookNumber,
        chapterCount = chapterCount.coerceAtLeast(1),
        isOldTestament = isOldTestament,
    )

    private fun String?.toBooleanOldTestamentStrict(): Boolean? {
        if (this.isNullOrBlank()) return null
        return when (uppercase(Locale.ROOT)) {
            "OT", "OLD", "O", "OLD_TESTAMENT", "OLDTESTAMENT" -> true
            "NT", "NEW", "N", "NEW_TESTAMENT", "NEWTESTAMENT" -> false
            else -> null
        }
    }
}
