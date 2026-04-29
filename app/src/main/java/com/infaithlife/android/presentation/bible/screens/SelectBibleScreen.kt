package com.infaithlife.android.presentation.bible.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.presentation.bible.components.BibleAvailableSection
import com.infaithlife.android.presentation.bible.components.BibleDownloadedSection
import com.infaithlife.android.presentation.bible.components.BibleLanguagePickerBody
import com.infaithlife.android.presentation.bible.components.BibleLanguageSummaryCard
import com.infaithlife.android.presentation.bible.components.BibleUiTokens
import com.infaithlife.android.presentation.bible.components.BibleVersionsTopBar
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

@Composable
fun SelectBibleScreen(
    viewModel: SelectBibleViewModel,
    onBack: () -> Unit,
    onBibleSelected: (Bible) -> Unit,
    onReadOnline: (Bible) -> Unit,
    modifier: Modifier = Modifier,
    isGuest: Boolean = false,
    onGuestDownloadBlocked: (bibleId: String) -> Unit = {},
    pendingAutoDownloadBibleId: String? = null,
    onConsumedPendingAutoDownload: () -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var removeCandidate by remember { mutableStateOf<Bible?>(null) }
    SelectBibleScreenContent(
        state = state,
        onBack = onBack,
        onBibleSelected = onBibleSelected,
        onRetry = viewModel::refresh,
        onOpenLanguagePicker = { viewModel.setLanguagePickerVisible(true) },
        onCloseLanguagePicker = { viewModel.setLanguagePickerVisible(false) },
        onLanguageSearchVisibleChange = viewModel::setLanguageSearchVisible,
        onLanguageSearchQueryChange = viewModel::setLanguageSearchQuery,
        onLanguageSelected = viewModel::onLanguageSelected,
        onDownloadClick = { id ->
            if (isGuest) onGuestDownloadBlocked(id) else viewModel.requestOfflineDownload(id)
        },
        onReadOnline = onReadOnline,
        onDownloadedLongPress = { removeCandidate = it },
        contentBottomPadding = contentBottomPadding,
        modifier = modifier,
    )

    LaunchedEffect(pendingAutoDownloadBibleId, isGuest) {
        val id = pendingAutoDownloadBibleId ?: return@LaunchedEffect
        if (isGuest) return@LaunchedEffect
        viewModel.runPendingAutoDownload(id)
        onConsumedPendingAutoDownload()
    }

    if (removeCandidate != null) {
        val bible = removeCandidate!!
        AlertDialog(
            onDismissRequest = { removeCandidate = null },
            title = { Text(text = stringResource(R.string.bible_remove_download_title)) },
            text = { Text(text = stringResource(R.string.bible_remove_download_message, bible.shortName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeDownloadedBible(bible.id)
                        removeCandidate = null
                    },
                ) {
                    Text(text = stringResource(R.string.bible_remove_download_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { removeCandidate = null }) {
                    Text(text = stringResource(R.string.bible_collection_cancel))
                }
            },
        )
    }
}

@Composable
private fun SelectBibleScreenContent(
    state: SelectBibleUiState,
    onBack: () -> Unit,
    onBibleSelected: (Bible) -> Unit,
    onRetry: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onCloseLanguagePicker: () -> Unit,
    onLanguageSearchVisibleChange: (Boolean) -> Unit,
    onLanguageSearchQueryChange: (String) -> Unit,
    onLanguageSelected: (BibleLanguage) -> Unit,
    onDownloadClick: (String) -> Unit,
    onReadOnline: (Bible) -> Unit,
    onDownloadedLongPress: (Bible) -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val listState = rememberLazyListState()

    fun handleBack() {
        if (state.isLanguagePickerVisible) onCloseLanguagePicker() else onBack()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = BibleUiTokens.ScreenHorizontalPadding,
                    end = BibleUiTokens.ScreenHorizontalPadding,
                    top = statusBarsTopPadding,
                )
        ) {
            BibleVersionsTopBar(onBack = ::handleBack)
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
                        onSearchVisibleChange = onLanguageSearchVisibleChange,
                        searchQuery = state.languageSearchQuery,
                        onSearchQueryChange = onLanguageSearchQueryChange,
                        languages = state.languages,
                        onLanguageSelected = onLanguageSelected
                    )
                } else {
                    when {
                        state.isLoading -> {
                            SelectBibleScreenShimmer(
                                contentBottomPadding = contentBottomPadding,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        state.loadError != null -> NetworkErrorState(
                            onRetry = onRetry,
                            modifier = Modifier.fillMaxSize(),
                        )

                        state.isOperationInProgress -> {
                            SelectBibleScreenShimmer(
                                contentBottomPadding = contentBottomPadding,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 28.dp + contentBottomPadding)
                            ) {
                                item { Spacer(modifier = Modifier.height(20.dp)) }
                                item {
                                    BibleLanguageSummaryCard(
                                        selectedLanguageDisplay = state.selectedLanguageDisplay,
                                        onOpenLanguagePicker = onOpenLanguagePicker
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(20.dp)) }
                                if(state.downloadedBibles.isNotEmpty())
                                   item {
                                    BibleDownloadedSection(
                                        bibles = state.downloadedBibles,
                                        onBibleClick = onBibleSelected,
                                        onBibleLongPress = onDownloadedLongPress,
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(20.dp)) }
                                item {
                                    BibleAvailableSection(
                                        bibles = state.availableBibles,
                                        downloadStatusById = state.downloadStatusById,
                                        downloadProgressById = state.downloadProgressById,
                                        onDownloadClick = onDownloadClick,
                                        onReadOnlineClick = onReadOnline,
                                    )
                                }
                            }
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
        SelectBibleScreenContent(
            state = SelectBibleUiState(
                isLoading = false,
                languages = listOf(BibleLanguage("en", "English")),
                selectedLanguageCode = "en",
                selectedLanguageDisplay = "English",
                catalogBibles = listOf(
                    Bible("1", "KJV", "King James Version", languageCode = "en", sortOrder = 0),
                ),
            ),
            onBack = {},
            onBibleSelected = {},
            onRetry = {},
            onOpenLanguagePicker = {},
            onCloseLanguagePicker = {},
            onLanguageSearchVisibleChange = {},
            onLanguageSearchQueryChange = {},
            onLanguageSelected = {},
            onDownloadClick = {},
            onReadOnline = {},
            onDownloadedLongPress = {},
            contentBottomPadding = 0.dp,
        )
    }
}
