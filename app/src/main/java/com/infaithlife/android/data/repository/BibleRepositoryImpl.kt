package com.infaithlife.android.data.repository

import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterAudio
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleVerseLine
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.BibleVerseTiming
import com.infaithlife.android.data.remote.api.BibleApiService
import com.infaithlife.android.data.remote.dto.BibleBookDto
import com.infaithlife.android.data.remote.dto.BibleChapterAudioDto
import com.infaithlife.android.data.remote.dto.BibleChapterDetailDto
import com.infaithlife.android.data.remote.dto.BibleVerseDto
import com.infaithlife.android.data.remote.dto.BibleVerseTimingDto
import com.infaithlife.android.domain.repository.BibleRepository
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BibleRepositoryImpl @Inject constructor(
    private val bibleApi: BibleApiService,
) : BibleRepository {

    companion object {
        /** Match API docs / Postman (`per_page=66` for full Protestant canon in one page when desired). */
        private const val BOOKS_PER_PAGE = 66
        private const val MAX_PAGES_SAFETY = 500
    }

    override suspend fun listVersions(): Result<List<Bible>> = runCatching {
        bibleApi.listVersions()
            .map { dto ->
                Bible(
                    id = dto.id,
                    shortName = dto.code,
                    fullName = dto.name,
                    languageCode = dto.languageCode,
                    sortOrder = dto.sortOrder,
                )
            }
            .sortedBy { it.sortOrder }
    }

    override suspend fun listLanguages(): Result<List<BibleLanguage>> = runCatching {
        bibleApi.listLanguages()
            .map { dto ->
                val display = dto.name.trim().ifEmpty { dto.nativeName.trim() }.ifEmpty { dto.code }
                BibleLanguage(
                    code = dto.code,
                    displayName = display,
                    nativeName = dto.nativeName,
                    hasAudio = dto.hasAudio,
                    id = dto.id,
                )
            }
            .sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }

    override suspend fun listBooks(versionCode: String): Result<List<BibleBook>> = runCatching {
        val code = versionCode.trim()
        require(code.isNotEmpty()) { "version code required" }
        val perPage = BOOKS_PER_PAGE
        val accumulated = mutableListOf<BibleBook>()
        var page = 1

        while (page <= MAX_PAGES_SAFETY) {
            val response = bibleApi.listBooks(version = code, page = page, perPage = perPage)
            if (response.success == false) {
                val msg = response.message?.takeIf { it.isNotBlank() } ?: "Books request failed"
                error(msg)
            }
            val chunk = response.data.orEmpty()
            for (dto in chunk) {
                accumulated += dto.toBibleBook()
            }

            val meta = response.meta
            val totalPages = meta?.totalPages?.takeIf { it > 0 }
            val totalItems = meta?.total?.takeIf { it >= 0 }

            val done = when {
                chunk.isEmpty() -> true
                totalPages != null && page >= totalPages -> true
                totalItems != null && totalItems > 0 && accumulated.size >= totalItems -> true
                totalPages == null && (totalItems == null || totalItems == 0) && chunk.size < perPage -> true
                else -> false
            }
            if (done) break

            page++
        }

        accumulated
            .distinctBy { it.id }
            .sortedWith(compareBy({ !it.isOldTestament }, { it.sortOrder }, { it.name }))
    }

    override suspend fun listChapters(bookNumber: Int, versionCode: String): Result<List<BibleChapter>> =
        runCatching {
            val version = versionCode.trim()
            require(version.isNotEmpty()) { "version code required" }
            require(bookNumber > 0) { "book_number must be positive" }
            bibleApi.listChapters(bookNumber = bookNumber, version = version)
                .map { dto ->
                    BibleChapter(
                        id = dto.id,
                        chapterNumber = dto.chapterNumber,
                        verseCount = dto.verseCount.coerceAtLeast(0),
                        audioUrl = dto.audioUrl?.takeIf { it.isNotBlank() },
                        audioStatus = dto.audioStatus?.takeIf { it.isNotBlank() },
                    )
                }
                .sortedBy { it.chapterNumber }
        }

    override suspend fun getChapter(
        bookNumber: Int,
        chapterNumber: Int,
        versionCode: String,
    ): Result<BibleChapterDetail> = runCatching {
        val version = versionCode.trim()
        require(version.isNotEmpty()) { "version code required" }
        require(bookNumber > 0) { "book_number must be positive" }
        require(chapterNumber > 0) { "chapter_number must be positive" }
        bibleApi.getChapter(
            bookNumber = bookNumber,
            chapterNumber = chapterNumber,
            version = version,
        ).toDomain()
    }

    override suspend fun getChapterAudio(
        bookNumber: Int,
        chapterNumber: Int,
        versionCode: String,
    ): Result<BibleChapterAudio> = runCatching {
        val version = versionCode.trim()
        require(version.isNotEmpty()) { "version code required" }
        require(bookNumber > 0) { "book_number must be positive" }
        require(chapterNumber > 0) { "chapter_number must be positive" }
        bibleApi.getChapterAudio(
            bookNumber = bookNumber,
            chapterNumber = chapterNumber,
            version = version,
        ).toDomain()
    }
}

private fun BibleChapterDetailDto.toDomain(): BibleChapterDetail {
    val verseLines = verses.orEmpty().map { it.toDomain() }.sortedBy { it.number }
    return BibleChapterDetail(
        id = id,
        chapterNumber = chapterNumber,
        verseCount = verseCount,
        bookName = bookName.trim(),
        bookNumber = bookNumber,
        versionCode = versionCode.trim(),
        verses = verseLines,
    )
}

private fun BibleChapterAudioDto.toDomain(): BibleChapterAudio =
    BibleChapterAudio(
        chapterId = chapterId,
        bookName = bookName.trim(),
        bookNumber = bookNumber,
        chapterNumber = chapterNumber,
        audioUrl = audioUrl,
        audioStatus = audioStatus,
        audioDurationMs = audioDurationMs,
        verseTimings = verseTimings.orEmpty().map { it.toDomain() }.sortedBy { it.verseNumber },
    )

private fun BibleVerseTimingDto.toDomain(): BibleVerseTiming =
    BibleVerseTiming(
        verseNumber = verseNumber,
        startMs = startMs,
        endMs = endMs,
    )

private fun BibleVerseDto.toDomain(): BibleVerseLine =
    BibleVerseLine(
        id = id,
        number = verseNumber,
        text = text.trim(),
        audioUrl = audioUrl?.takeIf { it.isNotBlank() },
        audioStatus = audioStatus?.takeIf { it.isNotBlank() },
    )

private fun BibleBookDto.toBibleBook(): BibleBook {
    val old = testament.toBooleanOldTestamentStrict()
        ?: (bookNumber in 1..39)
    return BibleBook(
        id = id,
        code = abbreviation?.trim().orEmpty(),
        name = name,
        sortOrder = bookNumber,
        chapterCount = chapterCount?.coerceAtLeast(1) ?: 1,
        isOldTestament = old,
    )
}

private fun String?.toBooleanOldTestamentStrict(): Boolean? {
    if (this.isNullOrBlank()) return null
    return when (uppercase(Locale.ROOT)) {
        "OT", "OLD", "O", "OLD_TESTAMENT", "OLDTESTAMENT" -> true
        "NT", "NEW", "N", "NEW_TESTAMENT", "NEWTESTAMENT" -> false
        else -> null
    }
}
