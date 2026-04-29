package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.JournalEntry
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val cardDateFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)

@Composable
fun PrayerJournalScreen(
    entries: List<JournalEntry>,
    onBack: () -> Unit,
    onCreateNew: () -> JournalEntry,
    onSaveDraft: (entryId: String, title: String?, body: String, mood: String?) -> Unit,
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
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 8.dp,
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
                        fontFamily = OnboardingInter,
                        fontSize = 30.sp,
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
                    contentPadding = PaddingValues(bottom = 80.dp + contentBottomPadding),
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
                            JournalEntryCard(entry = entry, onClick = { editingEntry = entry })
                        }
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
                .padding(end = 24.dp, bottom = 24.dp + contentBottomPadding),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = stringResource(R.string.prayer_journal_add),
            )
        }
    }
}

@Composable
private fun JournalEntryCard(entry: JournalEntry, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!entry.mood.isNullOrBlank()) {
                Text(text = entry.mood, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(4.dp))
            }
            if (!entry.title.isNullOrBlank()) {
                Text(
                    text = entry.title,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = OnboardingInter,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = entry.body.ifBlank { stringResource(R.string.prayer_journal_empty_body_hint) },
                maxLines = 4,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = cardDateFormatter.format(entry.updatedAt.atZone(ZoneId.systemDefault())),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 12.dp + contentBottomPadding,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.action_back),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        onSaveDraft(entry.id, title, body, mood)
                        onBack()
                    },
                )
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
            OutlinedTextField(
                value = mood,
                onValueChange = {
                    mood = it
                    onSaveDraft(entry.id, title, body, mood)
                },
                label = { Text(stringResource(R.string.prayer_journal_mood)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    onSaveDraft(entry.id, title, body, mood)
                },
                label = { Text(stringResource(R.string.prayer_journal_entry_title)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = body,
                onValueChange = {
                    body = it
                    onSaveDraft(entry.id, title, body, mood)
                },
                label = { Text(stringResource(R.string.prayer_journal_body)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}
