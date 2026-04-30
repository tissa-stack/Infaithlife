package com.infaithlife.android.presentation.bible.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.data.models.BibleSearchHit
import com.infaithlife.android.presentation.bible.components.BibleVersesShimmer
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun BibleSearchOverlay(
    versionCode: String,
    viewModel: BibleSearchViewModel,
    onClose: () -> Unit,
    onResultClick: (BibleSearchHit) -> Unit,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(versionCode) {
        viewModel.setVersionCode(versionCode)
    }

    BibleSearchOverlayContent(
        uiState = ui,
        onQueryChange = viewModel::onQueryChange,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onClose = onClose,
        onResultClick = onResultClick,
        modifier = modifier,
        contentBottomPadding = contentBottomPadding
    )
}

@Composable
fun BibleSearchOverlayContent(
    uiState: BibleSearchUiState,
    onQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onResultClick: (BibleSearchHit) -> Unit,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = primary.copy(alpha = if (isDark) 0.45f else 0.5f)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val listState = rememberLazyListState()

    LaunchedEffect(listState, uiState.items.size, uiState.canLoadMore, uiState.loadingMore) {
        if (uiState.items.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val lastIndex = uiState.items.lastIndex
            lastVisible >= 0 && lastIndex >= 0 && lastVisible >= lastIndex - 1
        }
            .distinctUntilChanged()
            .collect { nearEnd ->
                if (nearEnd && uiState.canLoadMore && !uiState.loadingMore) {
                    onLoadMore()
                }
            }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    })
                }
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 16.dp + contentBottomPadding,
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.profile_edit_back_content_description),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onClose),
                    tint = onBackground,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.bible_verse_search_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.queryInput,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = false,
                maxLines = 3,
                placeholder = {
                    Text(
                        text = stringResource(R.string.bible_verse_search_field_hint),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        color = onBackground.copy(alpha = 0.45f),
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = borderColor,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.loading && uiState.items.isEmpty() -> {
                    BibleVersesShimmer(modifier = Modifier.fillMaxSize())
                }

                uiState.showOfflineHelp && uiState.items.isEmpty() -> {
                    NetworkErrorState(
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                uiState.hasSearched && uiState.items.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.bible_verse_search_empty),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onBackground.copy(alpha = 0.7f),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(
                            items = uiState.items,
                            key = { hit -> hit.verseId },
                        ) { hit ->
                            BibleSearchHitRow(
                                hit = hit,
                                showBorder = !isDark,
                                borderColor = borderColor,
                                surfaceVariant = surfaceVariant,
                                onBackground = onBackground,
                                primary = primary,
                                onClick = { onResultClick(hit) },
                            )
                        }
                        if (uiState.loadingMore) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.dp,
                                        color = primary,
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

@Composable
private fun BibleSearchHitRow(
    hit: BibleSearchHit,
    showBorder: Boolean,
    borderColor: androidx.compose.ui.graphics.Color,
    surfaceVariant: androidx.compose.ui.graphics.Color,
    onBackground: androidx.compose.ui.graphics.Color,
    primary: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val isBookResult = hit.verseId.startsWith("book_")
    val isChapterResult = hit.verseId.startsWith("chapter_")
    val titleText = when {
        isBookResult -> "${hit.bookName} · ${hit.versionCode}"
        isChapterResult -> "Chapter-${hit.chapterNumber} ${hit.bookName} · ${hit.versionCode}"
        else -> "${hit.bookName} ${hit.chapterNumber}:${hit.verseNumber} · ${hit.versionCode}"
    }
    val bodyText = when {
        isBookResult -> "Open book"
        isChapterResult -> "Open chapter"
        else -> hit.text
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceVariant),
        border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                color = primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = onBackground.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontSize = 14.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true, name = "Search Results - Light")
@Composable
fun BibleSearchOverlayResultsPreview() {
    InFaithTheme(darkTheme = false) {
        BibleSearchOverlayContent(
            uiState = BibleSearchUiState(
                queryInput = "Faith",
                hasSearched = true,
                items = listOf(
                    BibleSearchHit(
                        verseId = "1",
                        bookName = "Hebrews",
                        bookNumber = 58,
                        chapterNumber = 11,
                        verseNumber = 1,
                        text = "Now faith is the substance of things hoped for, the evidence of things not seen.",
                        versionCode = "KJV"
                    ),
                    BibleSearchHit(
                        verseId = "chapter_1_1",
                        bookName = "Genesis",
                        bookNumber = 1,
                        chapterNumber = 1,
                        verseNumber = 1,
                        text = "Open chapter",
                        versionCode = "KJV"
                    )
                )
            ),
            onQueryChange = {},
            onLoadMore = {},
            onRetry = {},
            onClose = {},
            onResultClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Search Results - Dark")
@Composable
fun BibleSearchOverlayResultsDarkPreview() {
    InFaithTheme(darkTheme = true) {
        BibleSearchOverlayContent(
            uiState = BibleSearchUiState(
                queryInput = "Faith",
                hasSearched = true,
                items = listOf(
                    BibleSearchHit(
                        verseId = "1",
                        bookName = "Hebrews",
                        bookNumber = 58,
                        chapterNumber = 11,
                        verseNumber = 1,
                        text = "Now faith is the substance of things hoped for, the evidence of things not seen.",
                        versionCode = "KJV"
                    ),
                    BibleSearchHit(
                        verseId = "chapter_1_1",
                        bookName = "Genesis",
                        bookNumber = 1,
                        chapterNumber = 1,
                        verseNumber = 1,
                        text = "Open chapter",
                        versionCode = "KJV"
                    )
                )
            ),
            onQueryChange = {},
            onLoadMore = {},
            onRetry = {},
            onClose = {},
            onResultClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Loading")
@Composable
fun BibleSearchOverlayLoadingPreview() {
    InFaithTheme {
        BibleSearchOverlayContent(
            uiState = BibleSearchUiState(
                queryInput = "Faith",
                loading = true,
                items = emptyList()
            ),
            onQueryChange = {},
            onLoadMore = {},
            onRetry = {},
            onClose = {},
            onResultClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Empty")
@Composable
fun BibleSearchOverlayEmptyPreview() {
    InFaithTheme {
        BibleSearchOverlayContent(
            uiState = BibleSearchUiState(
                queryInput = "Nonexistent",
                hasSearched = true,
                items = emptyList()
            ),
            onQueryChange = {},
            onLoadMore = {},
            onRetry = {},
            onClose = {},
            onResultClick = {}
        )
    }
}
