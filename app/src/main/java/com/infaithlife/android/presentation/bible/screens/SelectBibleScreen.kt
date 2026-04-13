package com.infaithlife.android.presentation.bible.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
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
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
            if (isGuest) onGuestDownloadBlocked(id) else viewModel.advanceDownload(id)
        },
        onReadOnline = onReadOnline,
        modifier = modifier,
    )

    LaunchedEffect(pendingAutoDownloadBibleId, isGuest) {
        val id = pendingAutoDownloadBibleId ?: return@LaunchedEffect
        if (isGuest) return@LaunchedEffect
        viewModel.runPendingAutoDownload(id)
        onConsumedPendingAutoDownload()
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
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val primary = MaterialTheme.colorScheme.primary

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
                .padding(horizontal = BibleUiTokens.ScreenHorizontalPadding)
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
                            SelectBibleScreenShimmer(modifier = Modifier.fillMaxSize())
                        }

                        state.loadError != null -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.loadError,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = OnboardingInter,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onRetry,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Text(
                                        text = stringResource(R.string.bible_versions_retry),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = OnboardingInter,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }

                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 28.dp)
                            ) {
                                item { Spacer(modifier = Modifier.height(20.dp)) }
                                item {
                                    BibleLanguageSummaryCard(
                                        selectedLanguageDisplay = state.selectedLanguageDisplay,
                                        onOpenLanguagePicker = onOpenLanguagePicker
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
        )
    }
}
