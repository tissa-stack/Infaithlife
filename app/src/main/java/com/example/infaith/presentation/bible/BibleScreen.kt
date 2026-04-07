package com.example.infaith.presentation.bible

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.presentation.onboarding.OnboardingInter
import com.example.infaith.presentation.onboarding.OnboardingPlayfairDisplay
import com.example.infaith.ui.theme.InFaithTheme

private data class BibleBookUi(val index: Int, val title: String)

@Composable
fun BibleScreen(
    selectedBibleShortName: String,
    onOpenSelectBible: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val outline = primary.copy(alpha = 0.45f)
    var oldTestamentSelected by remember { mutableStateOf(true) }

    val books = remember {
        listOf(
            BibleBookUi(1, "Job"),
            BibleBookUi(2, "Psalms"),
            BibleBookUi(3, "Proverbs"),
            BibleBookUi(4, "Ecclesiastes"),
            BibleBookUi(5, "Song of Solomon")
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = BibleUiTokens.ScreenHorizontalPadding, vertical = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.bible_home_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 20.sp,
                    color = onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.bible_home_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    fontSize = 13.sp,
                    color = onBackground
                )
            }
            BibleVersionChip(
                value = selectedBibleShortName,
                onClick = onOpenSelectBible,
                showBorder = !isDark
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SearchCard(showBorder = !isDark)

        Spacer(modifier = Modifier.height(20.dp))

        TestamentToggle(
            oldSelected = oldTestamentSelected,
            onOldSelected = { oldTestamentSelected = true },
            onNewSelected = { oldTestamentSelected = false }
        )

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(books, key = { it.index }) { book ->
                BookCard(
                    book = book,
                    showBorder = !isDark,
                    borderColor = outline
                )
            }
        }
    }
}

@Composable
private fun BibleVersionChip(
    value: String,
    onClick: () -> Unit,
    showBorder: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .then(if (showBorder) Modifier.border(1.dp, primary.copy(alpha = 0.5f), shape) else Modifier)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_globe),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.Bold
            ),
            color = onSurface
        )
    }
}

@Composable
private fun SearchCard(showBorder: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (showBorder) Modifier.border(1.dp, primary.copy(alpha = 0.5f), shape) else Modifier)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.bible_home_search_hint),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = onSurface
        )
    }
}

@Composable
private fun TestamentToggle(
    oldSelected: Boolean,
    onOldSelected: () -> Unit,
    onNewSelected: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        TestamentPill(
            text = stringResource(R.string.bible_old_testament),
            selected = oldSelected,
            onClick = onOldSelected
        )
        Spacer(modifier = Modifier.width(16.dp))
        TestamentPill(
            text = stringResource(R.string.bible_new_testament),
            selected = !oldSelected,
            onClick = onNewSelected
        )
    }
}

@Composable
private fun TestamentPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.background(primary, shape)
                else Modifier
                    .border(1.dp, onSurface.copy(alpha = 0.35f), shape)
                    .background(Color.Transparent, shape)
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ), fontSize = 13.sp,
            color = if (selected) Color.White else onSurface
        )
    }
}

@Composable
private fun BookCard(
    book: BibleBookUi,
    showBorder: Boolean,
    borderColor: Color
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.bible_book_label, book.index),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                        color = onSurface,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 15.sp,
                    color = onSurface
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        BibleScreen(selectedBibleShortName = "KJV", onOpenSelectBible = {})
    }
}
//package com.example.infaith.presentation.bible
//
//import androidx.compose.animation.Crossfade
//import androidx.compose.foundation.layout.Column
//import androidx.compose.foundation.layout.PaddingValues
//import androidx.compose.foundation.layout.Spacer
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.lazy.LazyColumn
//import androidx.compose.foundation.lazy.rememberLazyListState
//import androidx.compose.foundation.layout.padding
//import androidx.compose.foundation.layout.statusBarsPadding
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Surface
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.focus.focusModifier
//import androidx.compose.ui.tooling.preview.Preview
//import androidx.compose.ui.unit.dp
//import com.example.infaith.data.models.BibleLanguage
//import com.example.infaith.data.models.DownloadStatus
//import com.example.infaith.ui.theme.InFaithTheme
//
///**
// * Bible hub: header fixed; language choice replaces the body; downloads move to the Downloaded list when finished.
// */
//@Composable
//fun BibleScreen(
//    onBack: () -> Unit,
//    modifier: Modifier = Modifier
//) {
//    var state by remember { mutableStateOf(BibleVersionsUiState.initial()) }
//    val listState = rememberLazyListState()
//
//    fun closeLanguagePicker() {
//        state = state.copy(
//            isLanguagePickerVisible = false,
//            isLanguageSearchVisible = false,
//            languageSearchQuery = ""
//        )
//    }
//
//    fun advanceDownload(bibleId: String) {
//        val current = state.downloadStatusById[bibleId] ?: DownloadStatus.NOT_DOWNLOADED
//        when (current) {
//            DownloadStatus.NOT_DOWNLOADED -> {
//                state = state.copy(
//                    downloadStatusById = state.downloadStatusById + (bibleId to DownloadStatus.DOWNLOADING)
//                )
//            }
//            DownloadStatus.DOWNLOADING -> {
//                val bible = state.availableBibles.find { it.id == bibleId } ?: return
//                state = state.copy(
//                    downloadedBibles = state.downloadedBibles + bible,
//                    availableBibles = state.availableBibles.filter { it.id != bibleId },
//                    downloadStatusById = state.downloadStatusById - bibleId
//                )
//            }
//            DownloadStatus.DOWNLOADED -> Unit
//        }
//    }
//
//    Surface(
//        modifier = modifier.fillMaxSize(),
//        color = MaterialTheme.colorScheme.background
//    ) {
//        Column(
//            modifier = Modifier
//                .fillMaxSize()
//                .padding(horizontal = BibleUiTokens.ScreenHorizontalPadding)
//        ) {
//            BibleVersionsTopBar(
//                onBack = {
//                    if (state.isLanguagePickerVisible) closeLanguagePicker()
//                    else onBack()
//                }
//            )
//            Crossfade(
//                targetState = state.isLanguagePickerVisible,
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .weight(1f),
//                label = "bible_main_body"
//            ) { languagePicker ->
//                if (languagePicker) {
//                    BibleLanguagePickerBody(
//                        modifier = Modifier.fillMaxSize(),
//                        searchVisible = state.isLanguageSearchVisible,
//                        onSearchVisibleChange = { state = state.copy(isLanguageSearchVisible = it) },
//                        searchQuery = state.languageSearchQuery,
//                        onSearchQueryChange = { state = state.copy(languageSearchQuery = it) },
//                        languages = state.languages,
//                        onLanguageSelected = { lang: BibleLanguage ->
//                            state = state.copy(
//                                selectedLanguageDisplay = lang.displayName,
//                                isLanguagePickerVisible = false,
//                                isLanguageSearchVisible = false,
//                                languageSearchQuery = ""
//                            )
//                        }
//                    )
//                } else {
//                    LazyColumn(
//                        state = listState,
//                        modifier = Modifier.fillMaxSize(),
//                        contentPadding = PaddingValues(bottom = 28.dp)
//                    ) {
//                        item {
//                            Spacer(modifier=Modifier.height(20.dp))
//                        }
//                        item {
//                            BibleLanguageSummaryCard(
//                                selectedLanguageDisplay = state.selectedLanguageDisplay,
//                                onOpenLanguagePicker = {
//                                    state = state.copy(isLanguagePickerVisible = true)
//                                }
//                            )
//                        }
//                        item {
//                            Spacer(modifier=Modifier.height(20.dp))
//                        }
//                        item { BibleDownloadedSection(bibles = state.downloadedBibles) }
//                        item {
//                            Spacer(modifier=Modifier.height(20.dp))
//                        }
//                        item {
//                            BibleAvailableSection(
//                                bibles = state.availableBibles,
//                                downloadStatusById = state.downloadStatusById,
//                                onDownloadClick = { id -> advanceDownload(id) }
//                            )
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//@Preview(showBackground = true)
//@Composable
//private fun BibleScreenPreview() {
//    InFaithTheme(darkTheme = true) {
//        BibleScreen(onBack = {})
//    }
//}
