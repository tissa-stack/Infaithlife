package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

@Composable
fun CollectionVersesScreen(
    collection: BibleCollectionItem,
    verses: List<SavedVerseListEntry>,
    loading: Boolean,
    mutating: Boolean,
    error: String?,
    savedVerseAudio: Map<String, SavedVerseAudioUiState>,
    savedVersePlayback: SavedVersePlaybackUi,
    onBack: () -> Unit,
    onRemoveVerseFromCollection: (verseId: String) -> Unit,
    onDeleteCollection: () -> Unit,
    onEnsureVerseAudio: (String) -> Unit,
    onToggleVersePlayback: (String) -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.85f else 0.55f)
    var showDeleteCollectionDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = 28.dp + statusBarsTopPadding,
                        bottom = 28.dp,
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.profile_edit_back_content_description),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(16.dp)
                            .clickable(onClick = onBack),
                        tint = onBackground
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showDeleteCollectionDialog = true },
                        enabled = !loading && !mutating,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_trash),
                            contentDescription = stringResource(R.string.profile_collection_detail_delete_collection_cd),
                            tint = if (loading || mutating) subtitleColor else primary,
                        )
                    }
                }
            }

            when {
                loading -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            end = 24.dp,
                            top = 8.dp,
                            bottom = 8.dp + contentBottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(4) {
                            CollectionVerseRowShimmer()
                        }
                    }
                }
                verses.isEmpty() -> {
                    val message = error?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.profile_collection_detail_empty)
                    val messageColor =
                        if (!error.isNullOrBlank()) MaterialTheme.colorScheme.error else subtitleColor
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        color = messageColor,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!error.isNullOrBlank()) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(
                                start = 24.dp,
                                end = 24.dp,
                                top = 8.dp,
                                bottom = 8.dp + contentBottomPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                        items(
                            items = verses,
                            key = { it.id }
                        ) { entry ->
                            val vId = entry.verseId
                            LaunchedEffect(vId) {
                                onEnsureVerseAudio(vId)
                            }
                            val audio = savedVerseAudio[vId]
                            SavedVerseItemCard(
                                title = entry.title,
                                reference = entry.reference,
                                body = entry.body,
                                audioLoading = audio?.loading == true,
                                playEnabled = !audio?.url.isNullOrBlank(),
                                playTimeLabel = savedVersePlayTimeLabel(vId, audio, savedVersePlayback),
                                isPlaying = savedVersePlayback.activeVerseId == vId && savedVersePlayback.isPlaying,
                                onPlayClick = { onToggleVersePlayback(vId) },
                                onRemoveFromCollectionClick = if (mutating) null else {
                                    { onRemoveVerseFromCollection(vId) }
                                },
                            )
                        }
                        }
                    }
                }
            }
        }

        if (showDeleteCollectionDialog) {
            AlertDialog(
                onDismissRequest = { if (!mutating) showDeleteCollectionDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                title = {
                    Text(
                        text = stringResource(R.string.profile_collection_detail_delete_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                text = {
                    Text(
                        text = stringResource(
                            R.string.profile_collection_detail_delete_dialog_body,
                            collection.name,
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteCollectionDialog = false
                            onDeleteCollection()
                        },
                        enabled = !mutating,
                    ) {
                        Text(
                            text = stringResource(R.string.profile_collection_detail_delete_confirm),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteCollectionDialog = false },
                        enabled = !mutating,
                    ) {
                        Text(
                            text = stringResource(R.string.profile_dialog_cancel),
                            color = primary,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun CollectionVerseRowShimmer() {
    ShimmerBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        shape = RoundedCornerShape(16.dp),
    )
}

@Preview(showBackground = true)
@Composable
private fun CollectionVersesScreenPreview() {
    InFaithTheme(darkTheme = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            CollectionVersesScreen(
                collection = BibleCollectionItem("1", "Morning verses"),
                verses = DefaultSavedVersesEntries.take(2),
                loading = false,
                mutating = false,
                error = null,
                savedVerseAudio = emptyMap(),
                savedVersePlayback = SavedVersePlaybackUi(),
                onBack = {},
                onRemoveVerseFromCollection = {},
                onDeleteCollection = {},
                onEnsureVerseAudio = {},
                onToggleVersePlayback = {},
            )
        }
    }
}
