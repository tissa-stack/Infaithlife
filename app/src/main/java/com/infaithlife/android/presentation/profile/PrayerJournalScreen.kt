package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.JournalEntry
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val cardDateFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)
private const val chipsPerRow = 5

private data class JournalMoodChip(val emoji: String, val label: String)

private val journalMoodChips = listOf(
    JournalMoodChip("🙏", "Grateful"),
    JournalMoodChip("😊", "Happy"),
    JournalMoodChip("🙂", "Okay"),
    JournalMoodChip("😁", "Excited"),
    JournalMoodChip("😄", "Cheerful"),
    JournalMoodChip("🥰", "Affectionate"),
    JournalMoodChip("😇", "Blessed"),
    JournalMoodChip("🤗", "Encouraged"),
    JournalMoodChip("🫶", "Warm"),
    JournalMoodChip("🌿", "Calm"),
    JournalMoodChip("✨", "Reflective"),
    JournalMoodChip("🌼", "Hopeful"),
    JournalMoodChip("😴", "Tired"),
    JournalMoodChip("😟", "Anxious"),
    JournalMoodChip("😔", "Low"),
    JournalMoodChip("😢", "Sad"),
    JournalMoodChip("😭", "Overwhelmed"),
    JournalMoodChip("😤", "Frustrated"),
    JournalMoodChip("😶‍🌫️", "Foggy"),
    JournalMoodChip("🥺", "Vulnerable"),
    JournalMoodChip("😌", "Relieved"),
    JournalMoodChip("🎉", "Joyful"),
    JournalMoodChip("💛", "Loved"),
    JournalMoodChip("🔥", "Inspired"),
    JournalMoodChip("💪", "Strong"),
    JournalMoodChip("🕊️", "Peaceful"),
    JournalMoodChip("🌈", "Optimistic"),
    JournalMoodChip("😎", "Confident"),
    JournalMoodChip("🤔", "Thinking"),
    JournalMoodChip("🫤", "Unsure"),
    JournalMoodChip("😬", "Stressed"),
    JournalMoodChip("😶", "Quiet"),
    JournalMoodChip("🥹", "Touched"),
    JournalMoodChip("🤍", "Comforted"),
)

private val journalTitleSuggestions = listOf(
    "Morning Prayer",
    "Evening Reflection",
    "Gratitude Note",
    "Faith Journal",
    "Prayer Request",
)

@Composable
fun PrayerJournalScreen(
    entries: List<JournalEntry>,
    onBack: () -> Unit,
    onCreateNew: () -> JournalEntry,
    onSaveDraft: (entryId: String, title: String?, body: String, mood: String?) -> Unit,
    onDeleteEntry: (entryId: String) -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }

    if (editingEntry != null) {
        PrayerJournalEditor(
            entry = editingEntry!!,
            onBack = { editingEntry = null },
            onSaveDraft = onSaveDraft,
            contentBottomPadding = contentBottomPadding,
            modifier = modifier,
        )
        return
    }

    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val grouped = remember(entries) {
        entries.groupBy {
            monthFormatter.format(it.updatedAt.atZone(ZoneId.systemDefault()))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 8.dp + contentBottomPadding,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onBack),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(R.string.prayer_journal_title),
                        fontFamily = OnboardingPlayfairDisplay,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.prayer_journal_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = OnboardingInter,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.prayer_journal_empty_tag),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = OnboardingInter,
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    grouped.forEach { (month, monthEntries) ->
                        item(month) {
                            Text(
                                text = month.uppercase(Locale.US),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = OnboardingInter,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        items(monthEntries, key = { it.id }) { entry ->
                            JournalEntryCard(
                                entry = entry,
                                onEdit = { editingEntry = entry },
                                onDelete = {
                                    if (editingEntry?.id == entry.id) {
                                        editingEntry = null
                                    }
                                    onDeleteEntry(entry.id)
                                },
                            )
                        }
                    }
                    item("journal_list_bottom_fab_clearance") {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingEntry = onCreateNew() },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 12.dp + contentBottomPadding),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = stringResource(R.string.prayer_journal_add),
            )
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val moodText = entry.mood.orEmpty().trim()
    val moodEmoji = journalMoodChips.firstOrNull { moodText.startsWith(it.emoji) }?.emoji ?: "📝"
    val displayTitle = entry.title?.trim().orEmpty()
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        ),
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(cardBrush)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = moodEmoji, fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (displayTitle.isNotEmpty()) {
                        Text(
                            text = displayTitle,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = OnboardingInter,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.profile_dialog_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onDelete),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = entry.body.ifBlank { stringResource(R.string.prayer_journal_empty_body_hint) },
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = OnboardingInter,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = cardDateFormatter.format(entry.updatedAt.atZone(ZoneId.systemDefault())),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontFamily = OnboardingInter,
                )
            }
        }
    }
}

@Composable
private fun PrayerJournalEditor(
    entry: JournalEntry,
    onBack: () -> Unit,
    onSaveDraft: (entryId: String, title: String?, body: String, mood: String?) -> Unit,
    contentBottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var title by rememberSaveable(entry.id) { mutableStateOf(entry.title.orEmpty()) }
    var mood by rememberSaveable(entry.id) { mutableStateOf(entry.mood.orEmpty()) }
    var body by rememberSaveable(entry.id) { mutableStateOf(entry.body) }

    val editorScrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 8.dp + contentBottomPadding,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable {
                            onSaveDraft(entry.id, title, body, mood)
                            onBack()
                        },
                )
                Spacer(modifier = Modifier.width(10.dp))
//                Text(
//                    text = stringResource(R.string.prayer_journal_title),
//                    color = MaterialTheme.colorScheme.onSurface,
//                    fontFamily = OnboardingPlayfairDisplay,
//                    fontSize = 20.sp,
//                    fontWeight = FontWeight.SemiBold,
//                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.prayer_journal_done),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        onSaveDraft(entry.id, title, body, mood)
                        onBack()
                    },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            // Do not use [ColumnScope.weight] here: it forces this column to fill all space below the
            // toolbar, so the scroll viewport becomes a tall empty band above the IME. Wrap content
            // height instead; [verticalScroll] still allows long entries to scroll when needed.
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(editorScrollState),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = 0.6f
                    ) else MaterialTheme.colorScheme.primary.copy(alpha = 0.03f),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "How are you feeling?",
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.7.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val moodPages =
                            remember(journalMoodChips) { journalMoodChips.chunked(chipsPerRow * 3) }
                        val moodPagerState = rememberPagerState(pageCount = { moodPages.size })
                        HorizontalPager(
                            state = moodPagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp),
                            verticalAlignment = Alignment.Top,
                        ) { page ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                moodPages[page].chunked(chipsPerRow).forEach { rowItems ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        rowItems.forEach { option ->
                                            val moodValue = "${option.emoji} ${option.label}"
                                            val selected = mood == moodValue
                                            val containerColor = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                            val borderColor = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(containerColor)
                                                    .border(
                                                        1.dp,
                                                        borderColor,
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        mood = moodValue
                                                        onSaveDraft(entry.id, title, body, mood)
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = option.emoji,
                                                    fontSize = 20.sp,
                                                )
                                            }
                                        }
                                        repeat(chipsPerRow - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                        if (moodPages.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Swipe",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = OnboardingInter,
                                    fontSize = 11.sp,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_right),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Quick titles",
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val titleRows = remember { journalTitleSuggestions.chunked(2) }
                titleRows.forEachIndexed { index, rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowItems.forEach { suggestion ->
                            FilterChip(
                                selected = title == suggestion,
                                onClick = {
                                    title = suggestion
                                    onSaveDraft(entry.id, title, body, mood)
                                },
                                label = {
                                    Text(
                                        text = suggestion,
                                        fontFamily = OnboardingInter,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 36.dp, max = 52.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = title == suggestion,
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                        if (rowItems.size < 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    if (index < titleRows.lastIndex) {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        onSaveDraft(entry.id, title, body, mood)
                    },
                    label = { Text(stringResource(R.string.prayer_journal_entry_title)) },
                    shape = RoundedCornerShape(18.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = {
                        body = it
                        onSaveDraft(entry.id, title, body, mood)
                    },
                    label = { Text(stringResource(R.string.prayer_journal_body)) },
                    shape = RoundedCornerShape(18.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Preview
@Composable
private fun PrayerJournalScreenPreview() {
    val sampleEntries = listOf(
        JournalEntry(
            title = "Morning Prayer",
            body = "Thank you for this beautiful day. Guide me in all my ways.",
            createdAt = Instant.now(),
            updatedAt = Instant.now(),
            mood = "🙏",
        ),
        JournalEntry(
            title = "Evening Reflection",
            body = "Reflecting on the blessings of today. Grateful for family and health.",
            createdAt = Instant.now().minusSeconds(86400),
            updatedAt = Instant.now().minusSeconds(86400),
            mood = "✨",
        ),
        JournalEntry(
            title = "Gratitude",
            body = "Feeling very thankful for the new opportunities coming my way.",
            createdAt = Instant.now().minusSeconds(86400 * 30),
            updatedAt = Instant.now().minusSeconds(86400 * 30),
            mood = "😊",
        )
    )

    InFaithTheme {
        Surface {
            PrayerJournalScreen(
                entries = sampleEntries,
                onBack = {},
                onCreateNew = {
                    JournalEntry(
                        body = "",
                        createdAt = Instant.now(),
                        updatedAt = Instant.now()
                    )
                },
                onSaveDraft = { _, _, _, _ -> },
                onDeleteEntry = {},
            )
        }
    }
}

@Preview
@Composable
private fun PrayerJournalEditorPreview() {
    val sampleEntry = JournalEntry(
        title = "Morning Prayer",
        body = "Thank you for this beautiful day. Guide me in all my ways.",
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
        mood = "🙏",
    )

    InFaithTheme {
        Surface {
            PrayerJournalEditor(
                entry = sampleEntry,
                onBack = {},
                onSaveDraft = { _, _, _, _ -> },
                contentBottomPadding = 0.dp
            )
        }
    }
}
