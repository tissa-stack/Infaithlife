package com.infaithlife.android.presentation.bible.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.data.models.BibleBook
import com.infaithlife.android.data.models.BibleChapter
import com.infaithlife.android.data.models.BibleChapterDetail
import com.infaithlife.android.domain.repository.BibleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BibleBooksUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val books: List<BibleBook> = emptyList(),
    /** `book_number` for which [chapters] / loading / error apply. */
    val chaptersBookNumber: Int? = null,
    val chaptersLoading: Boolean = false,
    val chaptersError: String? = null,
    val chapters: List<BibleChapter> = emptyList(),
    /** Book + chapter for which [chapterContentDetail] applies. */
    val chapterContentBookNumber: Int? = null,
    val chapterContentChapterNumber: Int? = null,
    val chapterContentLoading: Boolean = false,
    val chapterContentError: String? = null,
    val chapterContentDetail: BibleChapterDetail? = null,
)

@HiltViewModel
class BibleBooksViewModel @Inject constructor(
    private val bibleRepository: BibleRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BibleBooksUiState())
    val uiState: StateFlow<BibleBooksUiState> = _uiState.asStateFlow()

    fun loadBooks(versionCode: String) {
        viewModelScope.launch {
            _uiState.update {
                BibleBooksUiState(
                    isLoading = true,
                    loadError = null,
                    books = emptyList(),
                )
            }
            bibleRepository.listBooks(versionCode).fold(
                onSuccess = { books ->
                    _uiState.update {
                        BibleBooksUiState(
                            isLoading = false,
                            loadError = null,
                            books = books,
                        )
                    }
                },
                onFailure = { e ->
                    val message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    _uiState.update {
                        BibleBooksUiState(
                            isLoading = false,
                            loadError = message
                                ?: appContext.getString(R.string.bible_books_load_error),
                            books = emptyList(),
                        )
                    }
                },
            )
        }
    }

    fun loadChapters(versionCode: String, bookNumber: Int) {
        viewModelScope.launch {
            val targetBook = bookNumber
            _uiState.update { s ->
                s.copy(
                    chaptersBookNumber = targetBook,
                    chaptersLoading = true,
                    chaptersError = null,
                    chapters = emptyList(),
                    chapterContentBookNumber = null,
                    chapterContentChapterNumber = null,
                    chapterContentLoading = false,
                    chapterContentError = null,
                    chapterContentDetail = null,
                )
            }
            bibleRepository.listChapters(bookNumber = targetBook, versionCode = versionCode).fold(
                onSuccess = { list ->
                    _uiState.update { s ->
                        if (s.chaptersBookNumber != targetBook) return@update s
                        s.copy(
                            chaptersLoading = false,
                            chaptersError = null,
                            chapters = list,
                        )
                    }
                },
                onFailure = { e ->
                    val message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    _uiState.update { s ->
                        if (s.chaptersBookNumber != targetBook) return@update s
                        s.copy(
                            chaptersLoading = false,
                            chaptersError = message
                                ?: appContext.getString(R.string.bible_chapters_load_error),
                            chapters = emptyList(),
                        )
                    }
                },
            )
        }
    }

    fun loadChapterContent(versionCode: String, bookNumber: Int, chapterNumber: Int) {
        viewModelScope.launch {
            val targetBook = bookNumber
            val targetChapter = chapterNumber
            _uiState.update { s ->
                s.copy(
                    chapterContentBookNumber = targetBook,
                    chapterContentChapterNumber = targetChapter,
                    chapterContentLoading = true,
                    chapterContentError = null,
                    chapterContentDetail = null,
                )
            }
            bibleRepository.getChapter(
                bookNumber = targetBook,
                chapterNumber = targetChapter,
                versionCode = versionCode,
            ).fold(
                onSuccess = { detail ->
                    _uiState.update { s ->
                        if (s.chapterContentBookNumber != targetBook ||
                            s.chapterContentChapterNumber != targetChapter
                        ) {
                            return@update s
                        }
                        s.copy(
                            chapterContentLoading = false,
                            chapterContentError = null,
                            chapterContentDetail = detail,
                        )
                    }
                },
                onFailure = { e ->
                    val message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    _uiState.update { s ->
                        if (s.chapterContentBookNumber != targetBook ||
                            s.chapterContentChapterNumber != targetChapter
                        ) {
                            return@update s
                        }
                        s.copy(
                            chapterContentLoading = false,
                            chapterContentError = message
                                ?: appContext.getString(R.string.bible_verses_load_error),
                            chapterContentDetail = null,
                        )
                    }
                },
            )
        }
    }

    fun retry(versionCode: String) = loadBooks(versionCode)

    fun retryChapters(versionCode: String, bookNumber: Int) = loadChapters(versionCode, bookNumber)

    fun retryChapterContent(versionCode: String, bookNumber: Int, chapterNumber: Int) =
        loadChapterContent(versionCode, bookNumber, chapterNumber)
}
