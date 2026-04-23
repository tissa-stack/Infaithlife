package com.infaithlife.android.presentation.bible.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.models.BibleSearchHit
import com.infaithlife.android.domain.repository.BibleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

private const val SEARCH_DEBOUNCE_MS = 300L
private const val PER_PAGE = 20
private const val PREFIX_BOOK = "book_"
private const val PREFIX_CHAPTER = "chapter_"

data class BibleSearchUiState(
    val queryInput: String = "",
    val items: List<BibleSearchHit> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    /** Only UI for “no network”: connectivity banner; all other failures look like empty results. */
    val showOfflineHelp: Boolean = false,
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val hasSearched: Boolean = false,
) {
    val canLoadMore: Boolean get() = !loading && !loadingMore && currentPage < totalPages && items.isNotEmpty()
}

@HiltViewModel
class BibleSearchViewModel @Inject constructor(
    private val bibleRepository: BibleRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BibleSearchUiState())
    val uiState: StateFlow<BibleSearchUiState> = _uiState.asStateFlow()

    private var versionCode: String = ""
    private var debouncedSearchJob: Job? = null
    private var loadMoreJob: Job? = null

    fun setVersionCode(code: String) {
        versionCode = code.trim()
    }

    fun onQueryChange(text: String) {
        _uiState.update {
            it.copy(
                queryInput = text,
                showOfflineHelp = false,
            )
        }
        debouncedSearchJob?.cancel()
        debouncedSearchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            val q = text.trim()
            when {
                q.isEmpty() -> {
                    _uiState.update {
                        it.copy(
                            items = emptyList(),
                            hasSearched = false,
                            loading = false,
                            loadingMore = false,
                            showOfflineHelp = false,
                            currentPage = 1,
                            totalPages = 1,
                        )
                    }
                }
                q.length < 2 -> {
                    _uiState.update {
                        it.copy(
                            items = emptyList(),
                            hasSearched = false,
                            loading = false,
                            loadingMore = false,
                            showOfflineHelp = false,
                            currentPage = 1,
                            totalPages = 1,
                        )
                    }
                }
                q.length > 200 -> {
                    _uiState.update {
                        it.copy(
                            items = emptyList(),
                            hasSearched = false,
                            loading = false,
                            loadingMore = false,
                            showOfflineHelp = false,
                            currentPage = 1,
                            totalPages = 1,
                        )
                    }
                }
                else -> runSearch(trimmedQuery = q, page = 1, append = false)
            }
        }
    }

    fun loadMore() {
        val snap = _uiState.value
        if (snap.loading || snap.loadingMore) return
        if (snap.currentPage >= snap.totalPages) return
        val q = snap.queryInput.trim()
        if (q.length !in 2..200) return
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            runSearch(trimmedQuery = q, page = snap.currentPage + 1, append = true)
        }
    }

    fun retry() {
        val q = _uiState.value.queryInput.trim()
        if (q.length !in 2..200) return
        viewModelScope.launch {
            runSearch(trimmedQuery = q, page = 1, append = false)
        }
    }

    /** Call when opening/closing overlay so stale jobs don’t apply wrong version. */
    fun resetForClose() {
        debouncedSearchJob?.cancel()
        loadMoreJob?.cancel()
        _uiState.value = BibleSearchUiState()
    }

    private suspend fun runSearch(trimmedQuery: String, page: Int, append: Boolean) {
        val v = versionCode
        if (v.isEmpty()) {
            _uiState.update {
                it.copy(
                    loading = false,
                    loadingMore = false,
                    showOfflineHelp = false,
                )
            }
            return
        }
        if (append) {
            _uiState.update {
                it.copy(loadingMore = true, showOfflineHelp = false)
            }
        } else {
            _uiState.update {
                it.copy(
                    loading = true,
                    showOfflineHelp = false,
                )
            }
        }
        bibleRepository.searchVerses(
            q = trimmedQuery,
            versionCode = v,
            page = page,
            perPage = PER_PAGE,
        ).fold(
            onSuccess = { result ->
                val localItems = if (page == 1) {
                    buildLocalSearchItems(trimmedQuery, v)
                } else {
                    emptyList()
                }
                _uiState.update { prev ->
                    prev.copy(
                        loading = false,
                        loadingMore = false,
                        hasSearched = true,
                        items = if (append) {
                            prev.items + result.items
                        } else {
                            (localItems + result.items).distinctBy { it.verseId }
                        },
                        currentPage = result.page,
                        totalPages = result.totalPages.coerceAtLeast(1),
                        showOfflineHelp = false,
                    )
                }
            },
            onFailure = { e ->
                if (e.shouldIgnoreSearchFailure()) {
                    _uiState.update { prev ->
                        prev.copy(loading = false, loadingMore = false)
                    }
                    return@fold
                }
                val offline = !appContext.isNetworkAvailable()
                _uiState.update { prev ->
                    if (!append) {
                        prev.copy(
                            loading = false,
                            loadingMore = false,
                            showOfflineHelp = offline,
                            hasSearched = !offline,
                            items = emptyList(),
                        )
                    } else {
                        prev.copy(
                            loadingMore = false,
                            showOfflineHelp = offline && prev.items.isEmpty(),
                        )
                    }
                }
            },
        )
    }

    private suspend fun buildLocalSearchItems(query: String, versionCode: String): List<BibleSearchHit> {
        val normalized = query.trim().lowercase(Locale.US)
        if (normalized.length < 2) return emptyList()
        val books = bibleRepository.listBooks(versionCode).getOrNull().orEmpty()
        if (books.isEmpty()) return emptyList()

        val chapterQuery = normalized.startsWith("ch")
        val chapterNumber = extractChapterNumber(normalized) ?: if (chapterQuery) 1 else null
        val chapterHits = if (chapterNumber != null) {
            books
                .filter { it.chapterCount >= chapterNumber }
                .take(20)
                .map { book ->
                    BibleSearchHit(
                        verseId = "${PREFIX_CHAPTER}${book.sortOrder}_$chapterNumber",
                        bookName = book.name,
                        bookNumber = book.sortOrder,
                        chapterNumber = chapterNumber,
                        verseNumber = 1,
                        text = "Chapter $chapterNumber",
                        versionCode = versionCode,
                    )
                }
        } else {
            emptyList()
        }

        val bookHits = books
            .filter { it.name.lowercase(Locale.US).contains(normalized) }
            .take(20)
            .map { book ->
                BibleSearchHit(
                    verseId = "${PREFIX_BOOK}${book.sortOrder}",
                    bookName = book.name,
                    bookNumber = book.sortOrder,
                    chapterNumber = 1,
                    verseNumber = 1,
                    text = "Book",
                    versionCode = versionCode,
                )
            }

        return if (chapterQuery) {
            chapterHits.distinctBy { it.verseId }
        } else {
            (bookHits + chapterHits).distinctBy { it.verseId }
        }
    }

    private fun extractChapterNumber(query: String): Int? {
        val byChapterToken = Regex("""\b(?:chapter|ch)\s*[-:]?\s*(\d{1,3})\b""")
            .find(query)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
        if (byChapterToken != null) return byChapterToken
        return Regex("""^\d{1,3}$""").matches(query).let {
            if (it) query.toIntOrNull() else null
        }?.takeIf { it > 0 }
    }
}

private fun Context.isNetworkAvailable(): Boolean {
    val connectivityManager =
        getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun Throwable.shouldIgnoreSearchFailure(): Boolean {
    if (this is CancellationException) return true
    var c: Throwable? = cause
    while (c != null) {
        if (c is CancellationException) return true
        c = c.cause
    }
    val m = message
    if (m != null && m.contains("cancelled", ignoreCase = true)) {
        if (m.contains("coroutine", ignoreCase = true) ||
            m.contains("standalone", ignoreCase = true) ||
            m.contains("job", ignoreCase = true)
        ) {
            return true
        }
    }
    return false
}
