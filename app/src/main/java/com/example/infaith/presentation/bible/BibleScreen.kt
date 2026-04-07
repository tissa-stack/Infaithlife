package com.example.infaith.presentation.bible

import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.presentation.onboarding.OnboardingInter
import com.example.infaith.presentation.onboarding.OnboardingPlayfairDisplay
import com.example.infaith.ui.theme.InFaithTheme

private enum class BibleUiMode {
    BOOKS, CHAPTERS, VERSE_OVERVIEW
}

private data class BibleBookUi(val index: Int, val title: String)
private data class BibleChapterUi(val index: Int)
private data class VerseUi(val number: Int, val text: String)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BibleScreen(
    selectedBibleShortName: String,
    onBack: () -> Unit,
    onOpenSelectBible: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val outline = primary.copy(alpha = 0.45f)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var oldTestamentSelected by rememberSaveable { mutableStateOf(true) }
    var uiMode by rememberSaveable { mutableStateOf(BibleUiMode.BOOKS) }
    var selectedBook by remember { mutableStateOf<BibleBookUi?>(null) }
    var selectedChapter by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedVerse by rememberSaveable { mutableStateOf<Int?>(null) }
    var showVerseActions by rememberSaveable { mutableStateOf(false) }

    val books = remember {
        listOf(
            BibleBookUi(1, "Job"),
            BibleBookUi(2, "Psalms"),
            BibleBookUi(3, "Proverbs"),
            BibleBookUi(4, "Ecclesiastes"),
            BibleBookUi(5, "Song of Solomon")
        )
    }
    val chapters = remember { (1..7).map { BibleChapterUi(it) } }
    val verses = remember {
        listOf(
            VerseUi(
                1,
                "There was a man in the land of Uz, whose name was Job; and that man was perfect and upright, and one that feared God, and eschewed evil."
            ),
            VerseUi(2, "And there were born unto him seven sons and three daughters."),
            VerseUi(
                3,
                "And the Lord said unto Satan, Whence comest thou? Then Satan answered the Lord, and said, From going to and fro in the earth, and from walking up and down in it."
            ),
            VerseUi(
                4,
                "Hast not thou made an hedge about him, and about his house, and about all that he hath on every side? Thou hast blessed the work of his hands, and his substance is increased in the land."
            ),
            VerseUi(
                5,
                "For Job said, It may be that my sons have sinned, and cursed God in their hearts. Thus did Job continually."
            ),
            VerseUi(
                6,
                "And the Lord said unto Satan, Behold, all that he hath is in thy power; only upon himself put not forth thine hand."
            )
        )
    }

    fun onBackPressed() {
        when (uiMode) {
            BibleUiMode.VERSE_OVERVIEW -> {
                uiMode = BibleUiMode.CHAPTERS
                selectedVerse = null
                showVerseActions = false
            }

            BibleUiMode.CHAPTERS -> {
                uiMode = BibleUiMode.BOOKS
                selectedChapter = null
                selectedVerse = null
                showVerseActions = false
                selectedBook = null
            }

            BibleUiMode.BOOKS -> onBack()
        }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onBackPressed() }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.bible_back_content_description),
                        tint = onBackground,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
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
            }
            BibleVersionChip(
                value = selectedBibleShortName,
                onClick = onOpenSelectBible,
                showBorder = !isDark
            )
        }

        if (uiMode == BibleUiMode.BOOKS) {
            Spacer(modifier = Modifier.height(16.dp))
            SearchCard(showBorder = !isDark)
            Spacer(modifier = Modifier.height(20.dp))
            TestamentToggle(
                oldSelected = oldTestamentSelected,
                onOldSelected = { oldTestamentSelected = true },
                onNewSelected = { oldTestamentSelected = false }
            )
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        when (uiMode) {
            BibleUiMode.BOOKS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(books, key = { it.index }) { book ->
                        BookCard(
                            book = book,
                            showBorder = !isDark,
                            borderColor = outline,
                            onClick = {
                                selectedBook = book
                                uiMode = BibleUiMode.CHAPTERS
                            }
                        )
                    }
                }
            }

            BibleUiMode.CHAPTERS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(chapters, key = { it.index }) { chapter ->
                        ChapterCard(
                            chapter = chapter,
                            bookTitle = selectedBook?.title ?: "Job",
                            showBorder = !isDark,
                            borderColor = outline,
                            onClick = {
                                selectedChapter = chapter.index
                                selectedVerse = null
                                showVerseActions = false
                                uiMode = BibleUiMode.VERSE_OVERVIEW
                            }
                        )
                    }
                }
            }

            BibleUiMode.VERSE_OVERVIEW -> {
                VerseOverviewBody(
                    bookTitle = selectedBook?.title ?: "Job",
                    chapter = selectedChapter ?: 1,
                    verses = verses,
                    showBorder = !isDark,
                    borderColor = outline,
                    selectedVerse = selectedVerse,
                    onVerseClick = { verse ->
                        selectedVerse = verse.number
                        showVerseActions = true
                    }
                )
            }
        }
    }

    if (showVerseActions && uiMode == BibleUiMode.VERSE_OVERVIEW) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showVerseActions = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = {
                Column() {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                }
            },
            shape = RoundedCornerShape(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 37.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                VerseActionButton(
                    text = stringResource(R.string.bible_action_save_prefixed),
                    iconRes = R.drawable.ic_book,
                    showBorder = !isDark,
                    onClick = { showVerseActions = false },
                    modifier = Modifier.weight(1f)
                )
                VerseActionButton(
                    text = stringResource(R.string.bible_action_copy),
                    iconRes = R.drawable.ic_copy,
                    showBorder = !isDark,
                    onClick = {
                        val verse = verses.firstOrNull { it.number == selectedVerse }
                        if (verse == null) return@VerseActionButton
                        clipboard.setText(AnnotatedString("${verse.number}. ${verse.text}"))
                        showVerseActions = false
                    },
                    modifier = Modifier.weight(1f)
                )
                VerseActionButton(
                    text = stringResource(R.string.bible_action_share),
                    iconRes = R.drawable.ic_share,
                    showBorder = !isDark,
                    onClick = {
                        val verse = verses.firstOrNull { it.number == selectedVerse }
                        if (verse == null) return@VerseActionButton
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${verse.number}. ${verse.text}")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                        showVerseActions = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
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
            .then(
                if (showBorder) Modifier.border(
                    1.dp,
                    primary.copy(alpha = 0.5f),
                    shape
                ) else Modifier
            )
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
            .then(
                if (showBorder) Modifier.border(
                    1.dp,
                    primary.copy(alpha = 0.5f),
                    shape
                ) else Modifier
            )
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
    borderColor: Color,
    onClick: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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

@Composable
private fun ChapterCard(
    chapter: BibleChapterUi,
    bookTitle: String,
    showBorder: Boolean,
    borderColor: Color,
    onClick: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                        text = bookTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                        color = onSurface,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.bible_chapter_label, chapter.index),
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

@Composable
private fun VerseOverviewBody(
    bookTitle: String,
    chapter: Int,
    verses: List<VerseUi>,
    showBorder: Boolean,
    borderColor: Color,
    selectedVerse: Int?,
    onVerseClick: (VerseUi) -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_back_arrow),
                    contentDescription = null,
                    tint = onSurface,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(11.dp)
                )
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$bookTitle /",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                        color = onSurface,
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = stringResource(R.string.bible_chapter_label, chapter),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    ),
                    color = onSurface,
                    fontSize = 14.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.bible_listen_label),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    fontSize = 15.sp,
                    color = onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_headset),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceVariant),
            border = if (showBorder) BorderStroke(1.dp, borderColor) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(verses, key = { it.number }) { verse ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVerseClick(verse) },
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${verse.number}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = OnboardingInter,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (selectedVerse == verse.number) primary else onSurface,
                            modifier = Modifier.padding(top = 2.dp), fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = verse.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = OnboardingPlayfairDisplay,
                                fontWeight = FontWeight.Bold
                            ),
                            lineHeight = 22.sp,
                            fontSize = 15.sp,
                            color = onSurface
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun VerseActionButton(
    text: String,
    iconRes: Int,
    showBorder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .heightIn(74.dp)
            .clickable(onClick = onClick)
            .border(
                0.5.dp,
                primary,
                shape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold
            ),
            fontSize = 15.sp,
            color = primary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        BibleScreen(selectedBibleShortName = "KJV", onBack = {}, onOpenSelectBible = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun VerseOverviewBodyPreview() {
    val sampleVerses = listOf(
        VerseUi(
            1,
            "There was a man in the land of Uz, whose name was Job; and that man was perfect and upright, and one that feared God, and eschewed evil."
        ),
        VerseUi(2, "And there were born unto him seven sons and three daughters."),
        VerseUi(
            3,
            "And the Lord said unto Satan, Whence comest thou? Then Satan answered the Lord, and said, From going to and fro in the earth, and from walking up and down in it."
        )
    )
    InFaithTheme {
        VerseOverviewBody(
            bookTitle = "Job",
            chapter = 1,
            verses = sampleVerses,
            showBorder = true,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            selectedVerse = 1,
            onVerseClick = {}
        )
    }
}
