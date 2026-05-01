package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.bible.modal.BibleCollectionListRow
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme
import com.infaithlife.android.util.writeLog

private val previewCollectionsWithItems = listOf(
    BibleCollectionItem(
        "1",
        "Job Chapter-1",
        previewVerseText = "In the land of Uz there lived a man whose name was Job.",
        previewVerseReference = "Job 1:1",
    ),
    BibleCollectionItem("2", "Job Chapter-2", previewVerseText = null, previewVerseReference = null),
    BibleCollectionItem(
        "3",
        "Job Chapter-3",
        previewVerseText = "After this opened Job his mouth, and cursed his day.",
        previewVerseReference = "Job 3:1",
    ),
    BibleCollectionItem("4", "Job Chapter-4"),
    BibleCollectionItem("5", "Job Chapter-5"),
)

@Composable
fun SavedVersesScreen(
    collections: List<BibleCollectionItem> = emptyList(),
    collectionsLoading: Boolean = false,
    collectionsMutating: Boolean = false,
    latestVerse: SavedVerseListEntry? = null,
    totalSavedVersesCount: Int = 0,
    loadingLatestVerse: Boolean = false,
    mutatingSavedVerse: Boolean = false,
    loadError: String? = null,
    savedVerseAudio: Map<String, SavedVerseAudioUiState> = emptyMap(),
    savedVersePlayback: SavedVersePlaybackUi = SavedVersePlaybackUi(),
    createCollectionNamed: (String, (Result<String>) -> Unit) -> Unit = { _, cb ->
        cb(Result.success(""))
    },
    onEnsureVerseAudio: (String) -> Unit = {},
    onToggleVersePlayback: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onRetryLoad: () -> Unit = {},
    onViewAllVerses: () -> Unit = {},
    onUnsaveVerse: (String) -> Unit = {},
    onCollectionClick: (BibleCollectionItem) -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var showCreateCollectionSheet by remember { mutableStateOf(false) }
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.85f else 0.55f)
    // Use global count (not filtered) so “View all” stays available after visiting the full list with filters.
    val showViewAll = totalSavedVersesCount > 0 || latestVerse != null
    val showVerseShimmer = loadingLatestVerse || mutatingSavedVerse

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 28.dp + statusBarsTopPadding,
                bottom = 28.dp + contentBottomPadding,
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.profile_edit_back_content_description),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(16.dp)
                    .clickable(onClick = onBack),
                tint = onBackground
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.profile_saved_verses_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.profile_saved_verses_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = subtitleColor,
                    fontSize = 13.sp
                )
            }
            Button(
                onClick = { showCreateCollectionSheet = true },
                enabled = !collectionsMutating,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_saved_verses_create_collection),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 2
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.profile_saved_verses_section_verses),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                color = primary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            if (showViewAll) {
                Text(
                    text = stringResource(R.string.profile_saved_verses_view_all),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    modifier = Modifier.clickable(onClick = onViewAllVerses),
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            showVerseShimmer -> {
                SavedVerseCardShimmer()
            }
            !loadError.isNullOrBlank() && latestVerse == null -> {
                NetworkErrorState(
                    onRetry = onRetryLoad,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            latestVerse != null -> {
                val vId = latestVerse.verseId
                LaunchedEffect(vId) {
                    onEnsureVerseAudio(vId)
                }
                val audio = savedVerseAudio[vId]
                SavedVerseItemCard(
                    title = latestVerse.title,
                    reference = latestVerse.reference,
                    body = latestVerse.body,
                    audioLoading = audio == null || audio.loading,
                    playEnabled = !audio?.url.isNullOrBlank(),
                    playTimeLabel = savedVersePlayTimeLabel(vId, audio, savedVersePlayback),
                    isPlaying = savedVersePlayback.activeVerseId == vId && savedVersePlayback.isPlaying,
                    onPlayClick = { onToggleVersePlayback(vId) },
                    onUnsaveClick = { onUnsaveVerse(vId) },
                )
            }
            else -> {
                Text(
                    text = stringResource(R.string.profile_saved_verses_empty),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = subtitleColor,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.profile_saved_verses_section_collections),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
            color = primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        when {
            collectionsLoading -> {
                writeLog("Collections - Loading: $collections")
                Text(
                    text = stringResource(R.string.profile_saved_collections_loading),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = subtitleColor,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(4) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(24.dp),
                        )
                    }
                }
            }
            collections.isEmpty() -> {
                writeLog("Collections - Loading: $collections")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_empty_collection),
                        contentDescription = stringResource(R.string.profile_saved_collections_empty_content_description),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(180.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.profile_saved_collections_empty),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            else -> {
                writeLog("Collections - Loading: $collections")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    collections.forEach { item ->
                        val count = item.verseCount
                        val countLabel = if (count != null && count > 0) {
                            pluralStringResource(R.plurals.profile_collection_row_verse_count, count, count)
                        } else {
                            null
                        }
                        BibleCollectionListRow(
                            collectionName = item.name,
                            previewVerseText = item.previewVerseText,
                            previewVerseReference = item.previewVerseReference,
                            selected = false,
                            onClick = { onCollectionClick(item) },
                            bookmarkIconRes = R.drawable.ic_saved,
                            darkBg = MaterialTheme.colorScheme.surfaceVariant,
                            subtitle = countLabel,
                        )
                    }
                }
            }
        }
    }

    CreateVerseCollectionNameBottomSheet(
        visible = showCreateCollectionSheet,
        collections = collections,
        onDismiss = { showCreateCollectionSheet = false },
        createCollectionNamed = createCollectionNamed,
    )
}

@Composable
private fun SavedVerseCardShimmer() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            shape = RoundedCornerShape(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVersesEmptyLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SavedVersesScreen(collections = emptyList())
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVersesWithCollectionsLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SavedVersesScreen(collections = previewCollectionsWithItems)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVersesDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SavedVersesScreen(collections = emptyList())
        }
    }
}

