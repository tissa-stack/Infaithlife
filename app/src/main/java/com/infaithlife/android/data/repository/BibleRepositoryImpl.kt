package com.infaithlife.android.data.repository

import com.infaithlife.android.data.local.CacheConfig
import com.infaithlife.android.data.local.dao.BibleBookDao
import com.infaithlife.android.data.local.dao.BibleChapterDao
import com.infaithlife.android.data.local.dao.BibleChapterDetailDao
import com.infaithlife.android.data.local.dao.BibleLanguageDao
import com.infaithlife.android.data.local.dao.BibleVersionDao
import com.infaithlife.android.data.local.dao.UserSavedContentDao
import com.infaithlife.android.data.local.entity.BibleBookEntity
import com.infaithlife.android.data.local.entity.BibleChapterDetailEntity
import com.infaithlife.android.data.local.entity.BibleChapterEntity
import com.infaithlife.android.data.local.entity.BibleLanguageEntity
import com.infaithlife.android.data.local.entity.BibleVersionEntity
import com.infaithlife.android.data.local.entity.UserCollectionSummaryEntity
import com.infaithlife.android.data.local.entity.UserSavedContentMetaEntity
import com.infaithlife.android.data.offline.OfflineDownloadOwnerResolver
import com.infaithlife.android.data.local.toBibleCollection
import com.infaithlife.android.data.local.toEntity
import com.infaithlife.android.data.local.toSavedVerse
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterAudio
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.data.models.BibleCollection
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.BibleSearchHit
import com.infaithlife.android.data.models.BibleSearchPage
import com.infaithlife.android.data.models.BibleVerseLine
import com.infaithlife.android.data.models.BibleVerseTiming
import com.infaithlife.android.data.models.BibleVerseAudio
import com.infaithlife.android.data.models.SavedVerse
import com.infaithlife.android.data.models.SavedVersesPage
import com.infaithlife.android.data.models.UserSavedContentSnapshot
import com.infaithlife.android.data.remote.api.BibleApiService
import com.infaithlife.android.data.remote.dto.BibleBookDto
import com.infaithlife.android.data.remote.dto.BibleChapterAudioDto
import com.infaithlife.android.data.remote.dto.BibleChapterDetailDto
import com.infaithlife.android.data.remote.dto.BibleCollectionBodyDto
import com.infaithlife.android.data.remote.dto.BibleCollectionResponseDto
import com.infaithlife.android.data.remote.dto.BibleCollectionsListParser
import com.infaithlife.android.data.remote.dto.AddCollectionVerseRequest
import com.infaithlife.android.data.remote.dto.BibleVerseAudioDto
import com.infaithlife.android.data.remote.dto.BibleSearchHitDto
import com.infaithlife.android.data.remote.dto.BibleVerseDto
import com.infaithlife.android.data.remote.dto.BibleVerseTimingDto
import com.infaithlife.android.data.remote.dto.CreateCollectionRequest
import com.infaithlife.android.data.remote.dto.SaveVerseRequest
import com.infaithlife.android.data.remote.dto.SavedVerseItemDto
import com.infaithlife.android.data.remote.dto.SavedVersesResponseDto
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.util.writeLog
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class BibleRepositoryImpl @Inject constructor(
    private val bibleApi: BibleApiService,
    private val gson: Gson,
    private val versionDao: BibleVersionDao,
    private val languageDao: BibleLanguageDao,
    private val bookDao: BibleBookDao,
    private val chapterDao: BibleChapterDao,
    private val chapterDetailDao: BibleChapterDetailDao,
    private val offlineBibleRepository: OfflineBibleRepository,
    private val userSavedContentDao: UserSavedContentDao,
    private val offlineDownloadOwnerResolver: OfflineDownloadOwnerResolver,
) : BibleRepository {

    companion object {
        private const val BOOKS_PER_PAGE = 66
        private const val MAX_PAGES_SAFETY = 500
    }

    private val userSavedSyncLock = Mutex()

    // ─────────────────────────────────────────────────────────────────────────
    // Versions
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun listVersions(): Result<List<Bible>> {
        val cached = versionDao.getAll()
        val oldestAt = versionDao.oldestCachedAt() ?: 0L
        if (cached.isNotEmpty() && isFresh(oldestAt, CacheConfig.BIBLE_VERSIONS_TTL_MS)) {
            return Result.success(cached.map { it.toDomain() }.sortedBy { it.sortOrder })
        }

        return runCatching {
            val fresh = bibleApi.listVersions()
            val now = System.currentTimeMillis()
            versionDao.deleteAll()
            versionDao.upsertAll(fresh.map { dto ->
                BibleVersionEntity(
                    id = dto.id,
                    code = dto.code,
                    name = dto.name,
                    languageCode = dto.languageCode,
                    sortOrder = dto.sortOrder,
                    cachedAt = now,
                )
            })
            versionDao.getAll().map { it.toDomain() }.sortedBy { it.sortOrder }
        }.recoverWith(cached) { it.map { e -> e.toDomain() }.sortedBy { it.sortOrder } }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Languages
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun listLanguages(): Result<List<BibleLanguage>> {
        val cached = languageDao.getAll()
        val oldestAt = languageDao.oldestCachedAt() ?: 0L
        if (cached.isNotEmpty() && isFresh(oldestAt, CacheConfig.BIBLE_LANGUAGES_TTL_MS)) {
            return Result.success(cached.map { it.toDomain() }.sortedBy { it.displayName.lowercase() })
        }

        return runCatching {
            val fresh = bibleApi.listLanguages()
            val now = System.currentTimeMillis()
            languageDao.deleteAll()
            languageDao.upsertAll(fresh.map { dto ->
                BibleLanguageEntity(
                    id = dto.id,
                    code = dto.code,
                    name = dto.name.trim(),
                    nativeName = dto.nativeName.trim(),
                    hasAudio = dto.hasAudio,
                    cachedAt = now,
                )
            })
            languageDao.getAll().map { it.toDomain() }.sortedBy { it.displayName.lowercase() }
        }.recoverWith(cached) { it.map { e -> e.toDomain() }.sortedBy { it.displayName.lowercase() } }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Books
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun listBooks(versionCode: String): Result<List<BibleBook>> {
        val code = versionCode.trim()
        require(code.isNotEmpty()) { "version code required" }

        if (offlineBibleRepository.hasFullOffline(code)) {
            return Result.success(offlineBibleRepository.listBooks(code))
        }

        val cached = bookDao.getByVersion(code)
        val oldestAt = bookDao.oldestCachedAt(code) ?: 0L
        if (cached.isNotEmpty() && isFresh(oldestAt, CacheConfig.BIBLE_BOOKS_TTL_MS)) {
            return Result.success(cached.toSortedBooks())
        }

        return runCatching {
            refreshBooksFromNetwork(code)
        }.recoverWith(cached) { it.toSortedBooks() }
    }

    private suspend fun refreshBooksFromNetwork(code: String): List<BibleBook> {
        val fresh = fetchAllBooks(code)
        val now = System.currentTimeMillis()
        bookDao.deleteByVersion(code)
        bookDao.upsertAll(
            fresh.map { book ->
                BibleBookEntity(
                    id = book.id,
                    versionCode = code,
                    bookNumber = book.sortOrder,
                    name = book.name,
                    abbreviation = book.code,
                    isOldTestament = book.isOldTestament,
                    chapterCount = book.chapterCount,
                    cachedAt = now,
                )
            },
        )
        return bookDao.getByVersion(code).toSortedBooks()
    }

    private suspend fun fetchAllBooks(versionCode: String): List<BibleBook> {
        val accumulated = mutableListOf<BibleBook>()
        var page = 1
        val perPage = BOOKS_PER_PAGE
        while (page <= MAX_PAGES_SAFETY) {
            val response = bibleApi.listBooks(version = versionCode, page = page, perPage = perPage)
            if (response.success == false) {
                error(response.message?.takeIf { it.isNotBlank() } ?: "Books request failed")
            }
            val chunk = response.data.orEmpty()
            chunk.forEach { accumulated += it.toBibleBook() }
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
        return accumulated.distinctBy { it.id }
            .sortedWith(compareBy({ !it.isOldTestament }, { it.sortOrder }, { it.name }))
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Chapters
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun listChapters(bookNumber: Int, versionCode: String): Result<List<BibleChapter>> {
        val version = versionCode.trim()
        require(version.isNotEmpty()) { "version code required" }
        require(bookNumber > 0) { "book_number must be positive" }

        if (offlineBibleRepository.hasFullOffline(version)) {
            return Result.success(offlineBibleRepository.listChapters(bookNumber, version))
        }

        val cached = chapterDao.getByBook(bookNumber, version)
        val oldestAt = chapterDao.oldestCachedAt(bookNumber, version) ?: 0L
        if (cached.isNotEmpty() && isFresh(oldestAt, CacheConfig.BIBLE_CHAPTERS_TTL_MS)) {
            return Result.success(cached.map { it.toDomain() }.sortedBy { it.chapterNumber })
        }

        return runCatching {
            val fresh = bibleApi.listChapters(bookNumber = bookNumber, version = version)
            val now = System.currentTimeMillis()
            chapterDao.deleteByBook(bookNumber, version)
            chapterDao.upsertAll(fresh.map { dto ->
                BibleChapterEntity(
                    id = dto.id,
                    versionCode = version,
                    bookNumber = bookNumber,
                    chapterNumber = dto.chapterNumber,
                    verseCount = dto.verseCount.coerceAtLeast(0),
                    audioUrl = dto.audioUrl?.takeIf { it.isNotBlank() },
                    audioStatus = dto.audioStatus?.takeIf { it.isNotBlank() },
                    cachedAt = now,
                )
            })
            chapterDao.getByBook(bookNumber, version).map { it.toDomain() }.sortedBy { it.chapterNumber }
        }.recoverWith(cached) { it.map { e -> e.toDomain() }.sortedBy { it.chapterNumber } }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Chapter Detail (scripture text — long TTL, offline-critical)
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun getChapter(
        bookNumber: Int,
        chapterNumber: Int,
        versionCode: String,
    ): Result<BibleChapterDetail> {
        val version = versionCode.trim()
        require(version.isNotEmpty()) { "version code required" }
        require(bookNumber > 0) { "book_number must be positive" }
        require(chapterNumber > 0) { "chapter_number must be positive" }

        if (offlineBibleRepository.hasFullOffline(version)) {
            offlineBibleRepository.getChapter(bookNumber, chapterNumber, version)?.let {
                return Result.success(it)
            }
        }

        val cached = chapterDetailDao.get(version, bookNumber, chapterNumber)
        if (cached != null && isFresh(cached.cachedAt, CacheConfig.BIBLE_CHAPTER_DETAIL_TTL_MS)) {
            return Result.success(cached.toDomain())
        }

        return runCatching {
            val dto = bibleApi.getChapter(
                bookNumber = bookNumber,
                chapterNumber = chapterNumber,
                version = version,
            )
            val detail = dto.toDomain()
            chapterDetailDao.upsert(
                BibleChapterDetailEntity(
                    versionCode = version,
                    bookNumber = bookNumber,
                    chapterNumber = chapterNumber,
                    id = dto.id,
                    verseCount = dto.verseCount,
                    bookName = dto.bookName.trim(),
                    versesJson = detail.verses,
                    cachedAt = System.currentTimeMillis(),
                )
            )
            detail
        }.recoverWith(cached) { it.toDomain() }
    }

    override suspend fun searchVerses(
        q: String,
        versionCode: String,
        page: Int,
        perPage: Int,
    ): Result<BibleSearchPage> = runCatching {
        val query = q.trim()
        require(query.length in 2..200) { "Search query must be 2–200 characters." }
        val version = versionCode.trim()
        require(version.isNotEmpty()) { "version code required" }
        require(page >= 1) { "page must be positive" }
        require(perPage in 1..100) { "per_page must be between 1 and 100" }
        val response = bibleApi.searchVerses(q = query, version = version, page = page, perPage = perPage)
        if (response.success == false) {
            error(response.message?.takeIf { it.isNotBlank() } ?: "Search failed")
        }
        val items = response.data.orEmpty().map { it.toBibleSearchHit() }
        val meta = response.meta
        BibleSearchPage(
            items = items,
            page = meta?.page ?: page,
            perPage = meta?.perPage ?: perPage,
            total = meta?.total ?: items.size,
            totalPages = meta?.totalPages?.coerceAtLeast(1) ?: 1,
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Chapter audio — not cached (CDN URLs may expire)
    // ─────────────────────────────────────────────────────────────────────────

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

    // ─────────────────────────────────────────────────────────────────────────
    // Saved verses / collections — server-of-record; Room cache via syncUserSavedBibleContentToLocal
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun saveVerse(verseId: String, note: String): Result<Unit> = runCatching {
        val id = verseId.trim()
        require(id.isNotEmpty()) { "verse_id required" }
        bibleApi.saveVerse(verseId = id, body = SaveVerseRequest(note = note))
        // Profile / saved-verses UI observes Room; refresh cache so the new verse appears immediately.
        syncUserSavedBibleContentToLocal().onFailure { e ->
            writeLog("BibleRepository: saveVerse succeeded but syncUserSavedBibleContentToLocal failed: $e")
        }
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
        bibleApi.listSavedVerses(
            page = page,
            perPage = perPage,
            search = search?.trim()?.ifBlank { null },
            languageCode = languageCode?.trim()?.ifBlank { null },
            versionCode = versionCode?.trim()?.ifBlank { null },
            bookNumber = bookNumber,
            chapterNumber = chapterNumber,
            sort = sort,
        ).toDomainPage()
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
        fetchAllCollectionsFromApi()
    }

    override suspend fun createCollection(name: String, description: String): Result<BibleCollection> = runCatching {
        val resolvedName = name.trim()
        require(resolvedName.isNotEmpty()) { "collection name required" }
        bibleApi.createCollection(
            CreateCollectionRequest(name = resolvedName, description = description.trim())
        ).toDomainModel(gson)
    }

    override suspend fun getCollectionDetail(collectionId: String): Result<BibleCollection> {
        val id = collectionId.trim()
        if (id.isEmpty()) return Result.failure(IllegalArgumentException("collection_id required"))
        val owner = offlineDownloadOwnerResolver.currentOwnerKey()
        val network = runCatching { bibleApi.getCollectionDetail(id).toDomainModel(gson) }
        if (network.isSuccess) {
            val detail = network.getOrThrow()
            owner?.let { persistCollectionDetailAfterNetworkFetch(it, detail) }
            return network
        }
        val cached = owner?.let { o -> userSavedContentDao.getCollectionSummary(o, id)?.toBibleCollection() }
        return if (cached != null) {
            Result.success(cached)
        } else {
            network
        }
    }

    override suspend fun peekCachedCollectionDetail(collectionId: String): BibleCollection? {
        val id = collectionId.trim()
        if (id.isEmpty()) return null
        val owner = offlineDownloadOwnerResolver.currentOwnerKey() ?: return null
        return userSavedContentDao.getCollectionSummary(owner, id)?.toBibleCollection()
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
        bibleApi.addVerseToCollection(collectionId = cid, body = AddCollectionVerseRequest(verseId = vid, note = note))
        Unit
    }

    override suspend fun removeVerseFromCollection(collectionId: String, verseId: String): Result<Unit> = runCatching {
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
        // Remove from Room immediately so the observeUserCollectionSummariesForCache() Flow
        // fires right away and the SavedVerses list updates without waiting for a full sync.
        val owner = offlineDownloadOwnerResolver.currentOwnerKey()
        if (owner != null) {
            userSavedContentDao.deleteCollectionSummary(owner, cid)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Saved verses / collections — Room cache keyed by offline owner
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun syncUserSavedBibleContentToLocal(): Result<Unit> = runCatching {
        userSavedSyncLock.withLock {
            val owner = offlineDownloadOwnerResolver.currentOwnerKey()
                ?: error("No owner key; cannot sync saved Bible content")
            val allVerses = ArrayList<SavedVerse>(256)
            var page = 1
            var totalPages = 1
            var serverTotal = 0
            val perPage = 100
            while (page <= totalPages && page <= MAX_PAGES_SAFETY) {
                val body = bibleApi.listSavedVerses(
                    page = page,
                    perPage = perPage,
                    search = null,
                    languageCode = null,
                    versionCode = null,
                    bookNumber = null,
                    chapterNumber = null,
                    sort = "newest",
                ).toDomainPage()
                if (page == 1) serverTotal = body.total
                allVerses.addAll(body.items)
                totalPages = body.totalPages.coerceAtLeast(1)
                val done = page >= totalPages || body.items.isEmpty()
                if (done) break
                page++
            }
            val collections = fetchAllCollectionsFromApi()
            val collectionEntities = hydrateCollectionRowsWithDetails(owner, collections)
            val verseEntities = allVerses.map { it.toEntity(owner) }
            val meta = UserSavedContentMetaEntity(
                ownerKey = owner,
                savedVersesServerTotal = serverTotal.coerceAtLeast(allVerses.size),
                lastSyncedAtEpochMs = System.currentTimeMillis(),
            )
            userSavedContentDao.replaceAllForOwner(owner, verseEntities, collectionEntities, meta)
        }
    }

    override fun observeUserSavedContentSnapshot(): Flow<UserSavedContentSnapshot> =
        offlineDownloadOwnerResolver.observeOwnerKey()
            .flatMapLatest { owner ->
                if (owner.isNullOrBlank()) {
                    flowOf(UserSavedContentSnapshot(emptyList(), 0))
                } else {
                    combine(
                        userSavedContentDao.observeSavedVerses(owner),
                        userSavedContentDao.observeMeta(owner),
                    ) { rows, meta ->
                        val verses = rows.map { it.toSavedVerse() }
                        UserSavedContentSnapshot(
                            verses = verses,
                            serverTotal = meta?.savedVersesServerTotal?.takeIf { it > 0 } ?: verses.size,
                        )
                    }
                }
            }

    override fun observeUserCollectionSummariesForCache(): Flow<List<BibleCollection>> =
        offlineDownloadOwnerResolver.observeOwnerKey()
            .flatMapLatest { owner ->
                if (owner.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    userSavedContentDao.observeCollectionSummaries(owner).map { rows ->
                        rows.map { it.toBibleCollection() }
                    }
                }
            }

    override suspend fun getCachedCollectionIdsOrdered(): List<String> {
        val owner = offlineDownloadOwnerResolver.currentOwnerKey() ?: return emptyList()
        return userSavedContentDao.getCollectionIdsOrdered(owner)
    }

    override suspend fun removeCachedSavedVerse(verseId: String) {
        val owner = offlineDownloadOwnerResolver.currentOwnerKey() ?: return
        val id = verseId.trim()
        if (id.isEmpty()) return
        userSavedContentDao.deleteSavedVerse(owner, id)
    }

    private suspend fun fetchAllCollectionsFromApi(): List<BibleCollection> {
        val accumulated = mutableListOf<BibleCollection>()
        var page = 1
        var totalPages = 1
        val perPage = 100
        while (page <= totalPages && page <= MAX_PAGES_SAFETY) {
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
                    verseCount = s.verseCount ?: 0,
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
        return accumulated.distinctBy { it.id }
    }

    private suspend fun hydrateCollectionRowsWithDetails(
        owner: String,
        summaries: List<BibleCollection>,
    ): List<UserCollectionSummaryEntity> = coroutineScope {
        if (summaries.isEmpty()) return@coroutineScope emptyList()
        val sem = Semaphore(5)
        summaries.mapIndexed { index, summary ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val detail = runCatching {
                        bibleApi.getCollectionDetail(summary.id).toDomainModel(gson)
                    }.getOrNull()
                    collectionEntityFromListAndDetail(owner, index, summary, detail)
                }
            }
        }.awaitAll()
    }

    private fun collectionEntityFromListAndDetail(
        owner: String,
        index: Int,
        listRow: BibleCollection,
        detail: BibleCollection?,
    ): UserCollectionSummaryEntity {
        val mergedName = detail?.name?.trim()?.takeIf { it.isNotBlank() } ?: listRow.name
        val mergedCount = when {
            detail != null && detail.verseCount > 0 -> detail.verseCount
            listRow.verseCount > 0 -> listRow.verseCount
            detail != null -> detail.verses.size
            else -> listRow.verseCount
        }
        val verses = detail?.verses.orEmpty()
        val (pt, pr) = if (detail != null) previewPair(detail) else null to null
        return UserCollectionSummaryEntity(
            ownerKey = owner,
            collectionId = listRow.id,
            name = mergedName,
            verseCount = mergedCount,
            listOrdinal = index,
            previewVerseText = pt,
            previewVerseReference = pr,
            cachedVerses = verses,
        )
    }

    private fun previewPair(collection: BibleCollection): Pair<String?, String?> {
        val verses = collection.verses
        if (verses.isEmpty()) return null to null
        val v = verses.maxWithOrNull(compareBy<SavedVerse>({ it.createdAt }, { it.id }))!!
        val text = v.text.trim().takeIf { it.isNotBlank() }
        val ref = v.verseReference.trim().takeIf { it.isNotBlank() }
        return text to ref
    }

    private suspend fun persistCollectionDetailAfterNetworkFetch(owner: String, detail: BibleCollection) {
        val existing = userSavedContentDao.getCollectionSummary(owner, detail.id)
        val (pt, pr) = previewPair(detail)
        userSavedContentDao.upsertCollectionSummary(
            UserCollectionSummaryEntity(
                ownerKey = owner,
                collectionId = detail.id,
                name = detail.name,
                verseCount = detail.verseCount.takeIf { it > 0 } ?: detail.verses.size,
                listOrdinal = existing?.listOrdinal ?: Int.MAX_VALUE,
                previewVerseText = pt,
                previewVerseReference = pr,
                cachedVerses = detail.verses,
            ),
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Prefetch — runs silently in background at app startup
    // ─────────────────────────────────────────────────────────────────────────

    override suspend fun prefetchDefaultBible() {
        try {
            val versions = listVersions().getOrNull() ?: return
            val default = versions.minByOrNull { it.sortOrder } ?: return
            val code = default.shortName
            if (offlineBibleRepository.hasFullOffline(code)) return
            // Bypass TTL: always try to refresh the default version's book list at launch (Room fallback if offline).
            runCatching { refreshBooksFromNetwork(code) }
        } catch (_: Exception) {
            // Prefetch failures are silent — the user can still load data on demand
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private fun isFresh(cachedAt: Long, ttlMs: Long): Boolean =
        System.currentTimeMillis() - cachedAt < ttlMs

    /**
     * If the network call succeeded, return network data.
     * If the network call failed AND there is stale cached data, return the stale data (offline graceful degradation).
     * Otherwise propagate the original network failure.
     */
    private fun <T, C> Result<T>.recoverWith(stale: C?, mapper: (C) -> T): Result<T> {
        if (isSuccess) return this
        if (stale != null && (stale as? List<*>)?.isNotEmpty() != false) {
            return Result.success(mapper(stale))
        }
        return this
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Private extension mappers (DTO → domain)
// ─────────────────────────────────────────────────────────────────────────────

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
    BibleVerseTiming(verseNumber = verseNumber, startMs = startMs, endMs = endMs)

private fun BibleCollectionResponseDto.toDomainModel(gson: Gson): BibleCollection {
    if (success == false) error(message?.takeIf { it.isNotBlank() } ?: "Collection request failed")
    val body = resolveBody() ?: error("Missing collection body")
    return body.toDomain(gson)
}

private fun BibleCollectionBodyDto.toDomain(gson: Gson): BibleCollection {
    val rid = id?.trim().orEmpty()
    val rname = name?.trim().orEmpty().ifBlank { "Collection" }
    require(rid.isNotEmpty()) { "collection id required" }
    val verseJson = when {
        items != null -> items
        verses != null -> verses
        previewVerses != null -> previewVerses
        else -> null
    }
    val verseList = parseCollectionVerses(verseJson, gson)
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
        runCatching { gson.fromJson(el, SavedVerseItemDto::class.java).toDomain() }.onSuccess { out.add(it) }
    }
    return out
}

private fun BibleVerseAudioDto.toDomain(): BibleVerseAudio =
    BibleVerseAudio(audioUrl = resolvedUrl(), durationMs = resolvedDurationMs())

private fun BibleVerseDto.toDomain(): BibleVerseLine =
    BibleVerseLine(
        id = id,
        number = verseNumber,
        text = text.trim(),
        audioUrl = audioUrl?.takeIf { it.isNotBlank() },
        audioStatus = audioStatus?.takeIf { it.isNotBlank() },
    )

private fun SavedVersesResponseDto.toDomainPage(): SavedVersesPage {
    if (success == false) error(message?.takeIf { it.isNotBlank() } ?: "Saved verses request failed")
    return SavedVersesPage(
        page = meta?.page ?: 1,
        perPage = meta?.perPage ?: 20,
        total = meta?.total ?: 0,
        totalPages = meta?.totalPages ?: 1,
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

private fun BibleSearchHitDto.toBibleSearchHit(): BibleSearchHit =
    BibleSearchHit(
        verseId = verseId.trim(),
        bookName = bookName.trim(),
        bookNumber = bookNumber,
        chapterNumber = chapterNumber,
        verseNumber = verseNumber,
        text = text.trim(),
        versionCode = versionCode.trim(),
    )

private fun BibleBookDto.toBibleBook(): BibleBook {
    val old = testament.toBooleanOldTestamentStrict() ?: (bookNumber in 1..39)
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

private fun List<com.infaithlife.android.data.local.entity.BibleBookEntity>.toSortedBooks(): List<BibleBook> =
    map { it.toDomain() }
        .sortedWith(compareBy({ !it.isOldTestament }, { it.sortOrder }, { it.name }))
