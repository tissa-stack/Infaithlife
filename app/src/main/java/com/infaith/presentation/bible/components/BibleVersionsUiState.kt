package com.infaith.presentation.bible.components

import com.infaith.data.models.Bible
import com.infaith.data.models.BibleLanguage
import com.infaith.data.models.DownloadStatus

/**
 * UI state for the Bible hub. Later: hoist to ViewModel, inject `Flow`/`PagingData` for lists.
 */
data class BibleVersionsUiState(
    val selectedLanguageDisplay: String,
    /** When true, main body is replaced by the full language list (header stays). */
    val isLanguagePickerVisible: Boolean,
    val isLanguageSearchVisible: Boolean,
    val languageSearchQuery: String,
    val languages: List<BibleLanguage>,
    val downloadedBibles: List<Bible>,
    val availableBibles: List<Bible>,
    /** Download progress only for items still in [availableBibles]. */
    val downloadStatusById: Map<String, DownloadStatus>
) {
    companion object {
        fun initial(): BibleVersionsUiState = BibleVersionsUiState(
            selectedLanguageDisplay = "English",
            isLanguagePickerVisible = false,
            isLanguageSearchVisible = false,
            languageSearchQuery = "",
            languages = BibleVersionsMockData.languages,
            downloadedBibles = BibleVersionsMockData.initialDownloadedBibles,
            availableBibles = BibleVersionsMockData.initialAvailableBibles,
            downloadStatusById = BibleVersionsMockData.initialDownloadStatuses()
        )
    }
}
