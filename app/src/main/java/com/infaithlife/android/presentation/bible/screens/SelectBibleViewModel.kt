package com.infaithlife.android.presentation.bible.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.DownloadStatus
import com.infaithlife.android.data.repository.OfflineBibleRepository
import com.infaithlife.android.domain.repository.BibleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

data class SelectBibleUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val isLanguagePickerVisible: Boolean = false,
    val isLanguageSearchVisible: Boolean = false,
    val languageSearchQuery: String = "",
    val languages: List<BibleLanguage> = emptyList(),
    val selectedLanguageCode: String = "",
    val selectedLanguageDisplay: String = "",
    val catalogBibles: List<Bible> = emptyList(),
    val downloadedBibles: List<Bible> = emptyList(),
    val downloadStatusById: Map<String, DownloadStatus> = emptyMap(),
    val downloadProgressById: Map<String, Float> = emptyMap(),
    val isOperationInProgress: Boolean = false,
) {
    val availableBibles: List<Bible>
        get() = catalogBibles
            .filter { it.languageCode == selectedLanguageCode }
            .filter { candidate -> downloadedBibles.none { it.id == candidate.id } }
}

@HiltViewModel
class SelectBibleViewModel @Inject constructor(
    private val bibleRepository: BibleRepository,
    private val offlineBibleRepository: OfflineBibleRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelectBibleUiState())
    val uiState: StateFlow<SelectBibleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            offlineBibleRepository.observeInstalledBibles().collect { installed ->
                _uiState.update {
                    it.copy(downloadedBibles = installed.sortedBy { b -> b.sortOrder })
                }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, loadError = null)
            }
            val versionsDeferred = async { bibleRepository.listVersions() }
            val languagesDeferred = async { bibleRepository.listLanguages() }
            val versionsResult = versionsDeferred.await()
            val languagesResult = languagesDeferred.await()

            versionsResult.fold(
                onSuccess = { list ->
                    val fromApi = languagesResult.getOrNull()
                    val languages = when {
                        fromApi != null && fromApi.isNotEmpty() -> fromApi
                        list.isNotEmpty() -> deriveLanguagesFromVersions(list)
                        else -> fromApi.orEmpty()
                    }
                    val codesWithVersions = list.map { it.languageCode }.toSet()
                    val defaultLang = languages.firstOrNull { it.code in codesWithVersions }
                        ?: languages.firstOrNull()
                    _uiState.update {
                        SelectBibleUiState(
                            isLoading = false,
                            loadError = null,
                            languages = languages,
                            selectedLanguageCode = defaultLang?.code.orEmpty(),
                            selectedLanguageDisplay = defaultLang?.displayName.orEmpty(),
                            catalogBibles = list,
                            downloadedBibles = it.downloadedBibles,
                            downloadStatusById = it.downloadStatusById,
                            downloadProgressById = it.downloadProgressById,
                            isOperationInProgress = it.isOperationInProgress,
                        )
                    }
                },
                onFailure = {
                    val message = it.localizedMessage?.takeIf { m -> m.isNotBlank() }
                    _uiState.update { s ->
                        s.copy(
                            isLoading = false,
                            loadError = message
                                ?: appContext.getString(R.string.bible_versions_load_error),
                        )
                    }
                },
            )
        }
    }

    private fun deriveLanguagesFromVersions(versions: List<Bible>): List<BibleLanguage> {
        return versions.map { it.languageCode }
            .distinct()
            .map { code ->
                BibleLanguage(
                    code = code,
                    displayName = displayLanguageName(code),
                    hasAudio = false,
                )
            }
            .sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }

    fun setLanguagePickerVisible(visible: Boolean) {
        _uiState.update {
            if (!visible) {
                it.copy(
                    isLanguagePickerVisible = false,
                    isLanguageSearchVisible = false,
                    languageSearchQuery = "",
                )
            } else {
                it.copy(isLanguagePickerVisible = true)
            }
        }
    }

    fun setLanguageSearchVisible(visible: Boolean) {
        _uiState.update { it.copy(isLanguageSearchVisible = visible) }
    }

    fun setLanguageSearchQuery(query: String) {
        _uiState.update { it.copy(languageSearchQuery = query) }
    }

    fun onLanguageSelected(lang: BibleLanguage) {
        _uiState.update {
            it.copy(
                selectedLanguageCode = lang.code,
                selectedLanguageDisplay = lang.displayName,
                isLanguagePickerVisible = false,
                isLanguageSearchVisible = false,
                languageSearchQuery = "",
            )
        }
    }

    fun requestOfflineDownload(bibleId: String) {
        val bible = _uiState.value.availableBibles.find { it.id == bibleId } ?: return
        enqueueOfflineDownload(bible)
    }

    fun runPendingAutoDownload(bibleId: String) {
        viewModelScope.launch {
            val bible = _uiState.value.catalogBibles.find { it.id == bibleId } ?: return@launch
            if (offlineBibleRepository.hasFullOffline(bible.shortName)) return@launch
            if (_uiState.value.downloadedBibles.any { it.id == bibleId }) return@launch
            if (_uiState.value.availableBibles.none { it.id == bibleId }) return@launch
            enqueueOfflineDownload(bible)
        }
    }

    fun removeDownloadedBible(bibleId: String) {
        viewModelScope.launch {
            val bible = _uiState.value.downloadedBibles.find { it.id == bibleId } ?: return@launch
            _uiState.update { it.copy(isOperationInProgress = true) }
            runCatching { offlineBibleRepository.purgeVersion(bible.shortName) }
            _uiState.update { it.copy(isOperationInProgress = false) }
        }
    }

    private fun enqueueOfflineDownload(bible: Bible) {
        if (_uiState.value.downloadStatusById[bible.id] == DownloadStatus.DOWNLOADING) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadStatusById = it.downloadStatusById + (bible.id to DownloadStatus.DOWNLOADING),
                    downloadProgressById = it.downloadProgressById + (bible.id to 0.02f),
                )
            }
            val result = offlineBibleRepository.downloadFullBible(bible) { p ->
                withContext(Dispatchers.Main.immediate) {
                    _uiState.update { s ->
                        s.copy(downloadProgressById = s.downloadProgressById + (bible.id to p))
                    }
                }
            }
            _uiState.update { s ->
                val clearedProgress = s.downloadProgressById - bible.id
                if (result.isSuccess) {
                    s.copy(
                        downloadStatusById = s.downloadStatusById - bible.id,
                        downloadProgressById = clearedProgress,
                    )
                } else {
                    s.copy(
                        downloadStatusById = s.downloadStatusById + (bible.id to DownloadStatus.NOT_DOWNLOADED),
                        downloadProgressById = clearedProgress,
                    )
                }
            }
        }
    }

    private fun displayLanguageName(code: String): String {
        val tag = code.replace('_', '-')
        val locale = Locale.forLanguageTag(tag)
        val name = locale.getDisplayLanguage(Locale.getDefault()).trim()
        return name.takeIf { it.isNotEmpty() && !name.equals(tag, ignoreCase = true) } ?: code
    }
}
