package com.infaithlife.android.presentation.bible.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.DownloadStatus
import com.infaithlife.android.presentation.bible.components.BibleAvailableSection
import com.infaithlife.android.presentation.bible.components.BibleDownloadedSection
import com.infaithlife.android.presentation.bible.components.BibleLanguagePickerBody
import com.infaithlife.android.presentation.bible.components.BibleLanguageSummaryCard
import com.infaithlife.android.presentation.bible.components.BibleUiTokens
import com.infaithlife.android.presentation.bible.components.BibleVersionsTopBar
import com.infaithlife.android.presentation.bible.components.BibleVersionsUiState
import com.infaithlife.android.ui.theme.InFaithTheme

@Composable
fun SelectBibleScreen(
    onBack: () -> Unit,
    onBibleSelected: (Bible) -> Unit,
    modifier: Modifier = Modifier,
    isGuest: Boolean = false,
    onGuestDownloadBlocked: (bibleId: String) -> Unit = {},
    pendingAutoDownloadBibleId: String? = null,
    onConsumedPendingAutoDownload: () -> Unit = {},
) {
    var state by remember { mutableStateOf(BibleVersionsUiState.initial()) }
    val listState = rememberLazyListState()

    fun closeLanguagePicker() {
        state = state.copy(
            isLanguagePickerVisible = false,
            isLanguageSearchVisible = false,
            languageSearchQuery = ""
        )
    }

    fun advanceDownload(bibleId: String) {
        val current = state.downloadStatusById[bibleId] ?: DownloadStatus.NOT_DOWNLOADED
        when (current) {
            DownloadStatus.NOT_DOWNLOADED -> {
                state = state.copy(
                    downloadStatusById = state.downloadStatusById + (bibleId to DownloadStatus.DOWNLOADING)
                )
            }
            DownloadStatus.DOWNLOADING -> {
                val bible = state.availableBibles.find { it.id == bibleId } ?: return
                state = state.copy(
                    downloadedBibles = state.downloadedBibles + bible,
                    availableBibles = state.availableBibles.filter { it.id != bibleId },
                    downloadStatusById = state.downloadStatusById - bibleId
                )
            }
            DownloadStatus.DOWNLOADED -> Unit
        }
    }

    LaunchedEffect(pendingAutoDownloadBibleId, isGuest) {
        val id = pendingAutoDownloadBibleId ?: return@LaunchedEffect
        if (isGuest) return@LaunchedEffect
        advanceDownload(id)
        advanceDownload(id)
        onConsumedPendingAutoDownload()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = BibleUiTokens.ScreenHorizontalPadding)
        ) {
            BibleVersionsTopBar(
                onBack = {
                    if (state.isLanguagePickerVisible) closeLanguagePicker() else onBack()
                }
            )
            Crossfade(
                targetState = state.isLanguagePickerVisible,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "bible_select_body"
            ) { languagePicker ->
                if (languagePicker) {
                    BibleLanguagePickerBody(
                        modifier = Modifier.fillMaxSize(),
                        searchVisible = state.isLanguageSearchVisible,
                        onSearchVisibleChange = { state = state.copy(isLanguageSearchVisible = it) },
                        searchQuery = state.languageSearchQuery,
                        onSearchQueryChange = { state = state.copy(languageSearchQuery = it) },
                        languages = state.languages,
                        onLanguageSelected = { lang: BibleLanguage ->
                            state = state.copy(
                                selectedLanguageDisplay = lang.displayName,
                                isLanguagePickerVisible = false,
                                isLanguageSearchVisible = false,
                                languageSearchQuery = ""
                            )
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                        item {
                            BibleLanguageSummaryCard(
                                selectedLanguageDisplay = state.selectedLanguageDisplay,
                                onOpenLanguagePicker = { state = state.copy(isLanguagePickerVisible = true) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                        item {
                            BibleDownloadedSection(
                                bibles = state.downloadedBibles,
                                onBibleClick = onBibleSelected
                            )
                        }
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                        item {
                            BibleAvailableSection(
                                bibles = state.availableBibles,
                                downloadStatusById = state.downloadStatusById,
                                onDownloadClick = { id ->
                                    if (isGuest) {
                                        onGuestDownloadBlocked(id)
                                    } else {
                                        advanceDownload(id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SelectBibleScreenPreview() {
    InFaithTheme(darkTheme = true) {
        SelectBibleScreen(onBack = {}, onBibleSelected = {})
    }
}
