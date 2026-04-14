package com.infaithlife.android.data.repository

import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterAudio
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleVerseLine
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.BibleVerseTiming
import com.infaithlife.android.data.models.BibleVerseAudio
import com.infaithlife.android.data.models.BibleCollection
import com.infaithlife.android.data.models.SavedVerse
import com.infaithlife.android.data.models.SavedVersesPage
import com.infaithlife.android.data.remote.api.BibleApiService
import com.infaithlife.android.data.remote.dto.BibleBookDto
import com.infaithlife.android.data.remote.dto.BibleChapterAudioDto
import com.infaithlife.android.data.remote.dto.BibleChapterDetailDto
import com.infaithlife.android.data.remote.dto.BibleVerseAudioDto
import com.infaithlife.android.data.remote.dto.BibleVerseDto
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.infaithlife.android.data.remote.dto.BibleCollectionBodyDto
import com.infaithlife.android.data.remote.dto.BibleCollectionResponseDto
import com.infaithlife.android.data.remote.dto.BibleCollectionsListParser
import com.infaithlife.android.data.remote.dto.CreateCollectionRequest
import com.infaithlife.android.data.remote.dto.AddCollectionVerseRequest
import com.infaithlife.android.data.remote.dto.BibleVerseTimingDto
import com.infaithlife.android.data.remote.dto.SaveVerseRequest
import com.infaithlife.android.data.remote.dto.SavedVerseItemDto
import com.infaithlife.android.data.remote.dto.SavedVersesResponseDto
import com.infaithlife.android.domain.repository.BibleRepository
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BibleRepositoryImpl @Inject constructor(
    private val bibleApi: BibleApiService,
    private val gson: Gson,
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

    override suspend fun saveVerse(
        verseId: String,
        note: String,
    ): Result<Unit> = runCatching {
        val id = verseId.trim()
        require(id.isNotEmpty()) { "verse_id required" }
        bibleApi.saveVerse(
            verseId = id,
            body = SaveVerseRequest(note = note),
        )
        Unit
    }

    override suspend fun listSavedVerses(
        page: Int,
        perPage: Int,
        search: String?,
        languageCode: String?,
        versionCode: String?,
        bookNumber: Int?,
        chapterNumber: Int?,
        sort: String,
    ): Result<SavedVersesPage> = runCatching {
        require(page > 0) { "page must be positive" }
        require(perPage in 1..100) { "per_page must be between 1 and 100" }
        val response = bibleApi.listSavedVerses(
            page = page,
            perPage = perPage,
            search = search?.trim()?.ifBlank { null },
            languageCode = languageCode?.trim()?.ifBlank { null },
            versionCode = versionCode?.trim()?.ifBlank { null },
            bookNumber = bookNumber,
            chapterNumber = chapterNumber,
            sort = sort,
        )
        response.toDomainPage()
    }

    override suspend fun unsaveVerse(verseId: String): Result<Unit> = runCatching {
        val id = verseId.trim()
        require(id.isNotEmpty()) { "verse_id required" }
        bibleApi.unsaveVerse(id)
        Unit
    }

    override suspend fun getVerseAudio(verseId: String): Result<BibleVerseAudio> = runCatching {
        val id = verseId.trim()
        require(id.isNotEmpty()) { "verse_id required" }
        bibleApi.getVerseAudio(id).toDomain()
    }
    override suspend fun listMyCollections(): Result<List<BibleCollection>> = runCatching {
        val accumulated = mutableListOf<BibleCollection>()
        var page = 1
        var totalPages = 1
        val perPage = 100
        while (page <= totalPages && page <= 500) {
            val http = bibleApi.listCollections(page = page, perPage = perPage)
            if (!http.isSuccessful) {
                error(
                    http.errorBody()?.string()?.takeIf { it.isNotBlank() }
                        ?: "Collections list HTTP ${http.code()}",
                )
            }
            val raw = http.body()?.string().orEmpty()
            val parsed = BibleCollectionsListParser.parse(gson, raw)
            val chunk = parsed.items.mapNotNull { s ->
                val id = s.id?.trim().orEmpty()
                if (id.isEmpty()) return@mapNotNull null
                BibleCollection(
                    id = id,
                    name = s.name?.trim().orEmpty().ifBlank { "Collection" },
                    description = "",
                    verseCount = 0,
                    createdAt = "",
                    updatedAt = "",
                    verses = emptyList(),
                )
            }
            accumulated += chunk
            totalPages = parsed.totalPages
            val done = when {
                chunk.isEmpty() -> true
                page >= totalPages -> true
                totalPages == 1 && chunk.size < perPage -> true
                else -> false
            }
            if (done) break
            page++
        }
        accumulated.distinctBy { it.id }
    }

    override suspend fun createCollection(
        name: String,
        description: String,
    ): Result<BibleCollection> = runCatching {
        val resolvedName = name.trim()
        require(resolvedName.isNotEmpty()) { "collection name required" }
        bibleApi.createCollection(
            CreateCollectionRequest(
                name = resolvedName,
                description = description.trim(),
            )
        ).toDomainModel(gson)
    }

    override suspend fun getCollectionDetail(collectionId: String): Result<BibleCollection> = runCatching {
        val id = collectionId.trim()
        require(id.isNotEmpty()) { "collection_id required" }
        bibleApi.getCollectionDetail(id).toDomainModel(gson)
    }

    override suspend fun addVerseToCollection(
        collectionId: String,
        verseId: String,
        note: String,
    ): Result<Unit> = runCatching {
        val cid = collectionId.trim()
        val vid = verseId.trim()
        require(cid.isNotEmpty()) { "collection_id required" }
        require(vid.isNotEmpty()) { "verse_id required" }
        bibleApi.addVerseToCollection(
            collectionId = cid,
            body = AddCollectionVerseRequest(verseId = vid, note = note),
        )
        Unit
    }

    override suspend fun removeVerseFromCollection(
        collectionId: String,
        verseId: String,
    ): Result<Unit> = runCatching {
        val cid = collectionId.trim()
        val vid = verseId.trim()
        require(cid.isNotEmpty()) { "collection_id required" }
        require(vid.isNotEmpty()) { "verse_id required" }
        val response = bibleApi.removeVerseFromCollection(collectionId = cid, verseId = vid)
        if (response.success == false) {
            error(response.message?.takeIf { it.isNotBlank() } ?: "Remove verse failed")
        }
        Unit
    }

    override suspend fun deleteCollection(collectionId: String): Result<Unit> = runCatching {
        val cid = collectionId.trim()
        require(cid.isNotEmpty()) { "collection_id required" }
        val response = bibleApi.deleteCollection(collectionId = cid)
        if (response.success == false) {
            error(response.message?.takeIf { it.isNotBlank() } ?: "Delete collection failed")
        }
        Unit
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

private fun BibleCollectionResponseDto.toDomainModel(gson: Gson): BibleCollection {
    if (success == false) {
        error(message?.takeIf { it.isNotBlank() } ?: "Collection request failed")
    }
    val body = resolveBody() ?: error("Missing collection body")
    return body.toDomain(gson)
}

private fun BibleCollectionBodyDto.toDomain(gson: Gson): BibleCollection {
    val rid = id?.trim().orEmpty()
    val rname = name?.trim().orEmpty().ifBlank { "Collection" }
    require(rid.isNotEmpty()) { "collection id required" }
    val verseList = parseCollectionVerses(items ?: verses, gson)
    return BibleCollection(
        id = rid,
        name = rname,
        description = description.orEmpty(),
        verseCount = verseCount ?: verseList.size,
        createdAt = createdAt.orEmpty(),
        updatedAt = updatedAt.orEmpty(),
        verses = verseList,
    )
}

private fun parseCollectionVerses(verses: JsonElement?, gson: Gson): List<SavedVerse> {
    if (verses == null || !verses.isJsonArray) return emptyList()
    val out = ArrayList<SavedVerse>()
    for (el in verses.asJsonArray) {
        if (!el.isJsonObject) continue
        runCatching { gson.fromJson(el, SavedVerseItemDto::class.java).toDomain() }
            .onSuccess { out.add(it) }
    }
    return out
}
private fun BibleVerseAudioDto.toDomain(): BibleVerseAudio =
    BibleVerseAudio(
        audioUrl = resolvedUrl(),
        durationMs = resolvedDurationMs(),
    )

private fun BibleVerseDto.toDomain(): BibleVerseLine =
    BibleVerseLine(
        id = id,
        number = verseNumber,
        text = text.trim(),
        audioUrl = audioUrl?.takeIf { it.isNotBlank() },
        audioStatus = audioStatus?.takeIf { it.isNotBlank() },
    )

private fun SavedVersesResponseDto.toDomainPage(): SavedVersesPage {
    if (success == false) {
        error(message?.takeIf { it.isNotBlank() } ?: "Saved verses request failed")
    }
    val metaDto = meta
    return SavedVersesPage(
        page = metaDto?.page ?: 1,
        perPage = metaDto?.perPage ?: 20,
        total = metaDto?.total ?: 0,
        totalPages = metaDto?.totalPages ?: 1,
        items = data.orEmpty().map { it.toDomain() },
    )
}

private fun SavedVerseItemDto.toDomain(): SavedVerse {
    val detail = verse
    return SavedVerse(
        id = id,
        verseId = verseId,
        note = note.orEmpty(),
        createdAt = createdAt.orEmpty(),
        verseNumber = detail.verseNumber,
        text = detail.text,
        bookName = detail.bookName,
        bookNumber = detail.bookNumber,
        chapterNumber = detail.chapterNumber,
        verseReference = detail.verseReference,
        versionCode = detail.versionCode.orEmpty(),
        versionName = detail.versionName.orEmpty(),
        languageCode = detail.languageCode.orEmpty(),
        languageName = detail.languageName.orEmpty(),
    )
}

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




