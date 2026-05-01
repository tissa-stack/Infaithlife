package com.infaithlife.android.presentation.profile

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

data class SavedVerseListEntry(
    val id: String,
    val verseId: String,
    val title: String,
    val reference: String,
    val body: String,
    val languageCode: String = "",
    val versionCode: String = "",
    val bookNumber: Int = 0,
    val chapterNumber: Int = 0,
)

@Composable
fun AllSavedVersesScreen(
    verses: List<SavedVerseListEntry>,
    collections: List<BibleCollectionItem>,
    loading: Boolean = false,
    mutating: Boolean = false,
    error: String? = null,
    searchQuery: String = "",
    appliedFilters: SavedVersesFilters = SavedVersesFilters(),
    filterLanguageOptions: List<SavedVerseFilterOption> = emptyList(),
    filterVersionOptions: List<SavedVerseFilterOption> = emptyList(),
    filterChapterNumbers: List<Int> = emptyList(),
    savedVerseAudio: Map<String, SavedVerseAudioUiState> = emptyMap(),
    savedVersePlayback: SavedVersePlaybackUi = SavedVersePlaybackUi(),
    onBack: () -> Unit = {},
    createCollectionNamed: (String, (Result<String>) -> Unit) -> Unit,
    onAddVersesToCollection: (collectionId: String, verseIds: List<String>, (Result<Unit>) -> Unit) -> Unit,
    onFilterClick: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onFiltersApplied: (SavedVersesFilters) -> Unit = {},
    onUnsaveVerse: (String) -> Unit = {},
    onEnsureVerseAudio: (String) -> Unit = {},
    onToggleVersePlayback: (String) -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.85f else 0.55f)
    val fieldBg =
        if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showAddToCollectionSheet by remember { mutableStateOf(false) }
    var showStandaloneCreateCollectionSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val previewEntry = remember(selectedIds, verses) {
        verses.firstOrNull { it.id in selectedIds }
    }
    val previewSnippet = previewEntry?.body.orEmpty().let { text ->
        if (text.length > 90) text.take(90).trimEnd() + "…" else text
    }
    val previewRef = previewEntry?.reference.orEmpty()

    val hasSelection = selectedIds.isNotEmpty()
    val showShimmer = (loading && verses.isEmpty()) || mutating

    val configuration = LocalConfiguration.current
    val tightVertical =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            configuration.screenHeightDp < 500
    val headerPadH = if (tightVertical) 16.dp else 24.dp
    val headerPadV = if (tightVertical) 8.dp else 28.dp
    val titleFontSize = if (tightVertical) 17.sp else 20.sp
    val subtitleFontSize = if (tightVertical) 11.sp else 13.sp
    val afterHeaderSpacer = if (tightVertical) 6.dp else 10.dp
    val preListSpacer = if (tightVertical) 8.dp else 16.dp
    val shimmerHeight = if (tightVertical) 132.dp else 220.dp

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    })
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = headerPadH,
                        end = headerPadH,
                        top = headerPadV + statusBarsTopPadding,
                        bottom = headerPadV,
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
                            .padding(top = if (tightVertical) 0.dp else 2.dp)
                            .size(16.dp)
                            .clickable(onClick = onBack),
                        tint = onBackground
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_saved_verses_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                            color = onBackground,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = titleFontSize,
                            maxLines = 1,
                        )
                        if (!tightVertical) {
                            Spacer(modifier = Modifier.height(2.dp))
                        } else {
                            Spacer(modifier = Modifier.height(1.dp))
                        }
                        Text(
                            text = stringResource(R.string.profile_saved_verses_all_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                            color = subtitleColor,
                            fontSize = subtitleFontSize,
                            maxLines = if (tightVertical) 1 else 2,
                        )
                    }
                    Button(
                        onClick = {
                            if (hasSelection) {
                                showAddToCollectionSheet = true
                            } else {
                                showStandaloneCreateCollectionSheet = true
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(
                            horizontal = if (tightVertical) 10.dp else 12.dp,
                            vertical = if (tightVertical) 6.dp else 8.dp,
                        )
                    ) {
                        Text(
                            text = if (hasSelection) {
                                stringResource(R.string.profile_saved_verses_add)
                            } else {
                                stringResource(R.string.profile_saved_verses_create_collection)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (tightVertical) 11.sp else 12.sp,
                            maxLines = 2
                        )
                    }
                }
                if (hasSelection) {
                    Spacer(modifier = Modifier.height(afterHeaderSpacer))
                    Text(
                        text = stringResource(
                            R.string.profile_saved_verses_selected_count,
                            selectedIds.size
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                        fontSize = if (tightVertical) 12.sp else 13.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = headerPadH),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.profile_saved_verses_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onBackground.copy(alpha = 0.45f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = primary.copy(alpha = if (isDark) 0.00f else 0.45f),
                        focusedContainerColor = fieldBg,
                        unfocusedContainerColor = fieldBg,
                        cursorColor = primary,
                        focusedTextColor = onBackground,
                        unfocusedTextColor = onBackground
                    )
                )
                OutlinedButton(
                    onClick = {
                        onFilterClick()
                        showFilterSheet = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = primary
                    ),
                    contentPadding = PaddingValues(
                        horizontal = if (tightVertical) 10.dp else 14.dp,
                        vertical = if (tightVertical) 8.dp else 12.dp,
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_filter),
                        contentDescription = stringResource(R.string.profile_saved_verses_filter_content_description),
                        modifier = Modifier.size(18.dp),
                        tint = primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profile_saved_verses_filter),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }

            if (appliedFilters.hasAnySelection) {
                Spacer(modifier = Modifier.height(if (tightVertical) 6.dp else 10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = headerPadH),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    appliedFilters.languageCode?.let { code ->
                        val label =
                            filterLanguageOptions.find { it.value == code }?.label ?: code
                        SavedVerseFilterChip(
                            label = label,
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            onRemove = {
                                onFiltersApplied(appliedFilters.copy(languageCode = null))
                            },
                        )
                    }
                    appliedFilters.versionCode?.let { code ->
                        val label =
                            filterVersionOptions.find { it.value == code }?.label ?: code
                        SavedVerseFilterChip(
                            label = label,
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            onRemove = {
                                onFiltersApplied(appliedFilters.copy(versionCode = null))
                            },
                        )
                    }
                    appliedFilters.chapterNumber?.let { ch ->
                        SavedVerseFilterChip(
                            label = stringResource(R.string.profile_saved_filter_chapter_n, ch),
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            onRemove = {
                                onFiltersApplied(appliedFilters.copy(chapterNumber = null))
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(preListSpacer))

            if (!showShimmer && !error.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = headerPadH),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = headerPadH),
                verticalArrangement = Arrangement.spacedBy(if (tightVertical) 10.dp else 14.dp),
                contentPadding = PaddingValues(
                    bottom = (if (tightVertical) 12.dp else 24.dp) + contentBottomPadding
                )
            ) {
                if (showShimmer) {
                    items(4) { SavedVerseListItemShimmer(height = shimmerHeight) }
                } else if (verses.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.profile_saved_verses_empty),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onBackground.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        verses,
                        key = { _, entry -> entry.id }
                    ) { _, entry ->
                        val vId = entry.verseId
                        LaunchedEffect(vId) {
                            onEnsureVerseAudio(vId)
                        }
                        val audio = savedVerseAudio[vId]
                        SavedVerseItemCard(
                            title = entry.title,
                            reference = entry.reference,
                            body = entry.body,
                            selected = entry.id in selectedIds,
                            onCardClick = {
                                selectedIds =
                                    if (entry.id in selectedIds) selectedIds - entry.id else selectedIds + entry.id
                            },
                            audioLoading = audio == null || audio.loading,
                            playEnabled = !audio?.url.isNullOrBlank(),
                            playTimeLabel = savedVersePlayTimeLabel(vId, audio, savedVersePlayback),
                            isPlaying = savedVersePlayback.activeVerseId == vId && savedVersePlayback.isPlaying,
                            onPlayClick = { onToggleVersePlayback(vId) },
                            onUnsaveClick = { onUnsaveVerse(vId) },
                        )
                    }
                }
            }
        }

        CreateVerseCollectionNameBottomSheet(
            visible = showStandaloneCreateCollectionSheet,
            collections = collections,
            onDismiss = { showStandaloneCreateCollectionSheet = false },
            createCollectionNamed = createCollectionNamed,
        )
        AddVersesToCollectionBottomSheet(
            visible = showAddToCollectionSheet,
            previewVerseText = previewSnippet,
            previewVerseReference = previewRef,
            collections = collections,
            versesAddedCount = verses.count { it.id in selectedIds }.coerceAtLeast(1),
            onDismiss = { showAddToCollectionSheet = false },
            onSuccessfulAdd = { selectedIds = emptySet() },
            onExistingCollectionChosen = { collection, done ->
                val verseIds = verses.filter { it.id in selectedIds }.map { it.verseId }
                onAddVersesToCollection(collection.id, verseIds, done)
            },
            onCreateCollection = { name, done ->
                val verseIds = verses.filter { it.id in selectedIds }.map { it.verseId }
                createCollectionNamed(name) { createResult ->
                    createResult.fold(
                        onSuccess = { newId ->
                            onAddVersesToCollection(newId, verseIds, done)
                        },
                        onFailure = { e -> done(Result.failure(e)) },
                    )
                }
            }
        )
        SavedVersesFilterBottomSheet(
            visible = showFilterSheet,
            currentFilters = appliedFilters,
            languageOptions = filterLanguageOptions,
            versionOptions = filterVersionOptions,
            chapterNumbers = filterChapterNumbers,
            onDismiss = { showFilterSheet = false },
            onApply = onFiltersApplied,
        )
    }
}

@Composable
private fun SavedVerseListItemShimmer(height: Dp) {
    ShimmerBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun SavedVerseFilterChip(
    label: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val onSurface = scheme.onSurface
    val closeIconTint = scheme.primary
    val bg =
        if (isDark) scheme.surfaceVariant else scheme.surface
    val chipShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .height(40.dp)
            .background(bg, chipShape)
            .border(
                BorderStroke(1.dp, primary.copy(alpha = if (isDark) 0f else 0.45f)),
                chipShape,
            )
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
            color = onSurface,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(end = 2.dp),
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.profile_saved_filter_chip_remove_content_description),
                modifier = Modifier.size(16.dp),
                tint = closeIconTint
            )
        }
    }
}

/** Demo entries until saved verses are loaded from persistence. */
val DefaultSavedVersesEntries: List<SavedVerseListEntry> = listOf(
    SavedVerseListEntry(
        id = "saved-verse-1",
        verseId = "verse-1",
        title = "Walking in Faith",
        reference = "Hebrews 11:1",
        body = "Now faith is confidence in what we hope for and assurance about what we do not see. Today, let us remember that our journey with God requires stepping out in faith, even when the path ahead seems unclear."
    ),
    SavedVerseListEntry(
        id = "saved-verse-2",
        verseId = "verse-2",
        title = "Walking in Faith",
        reference = "Hebrews 11:1",
        body = "Now faith is confidence in what we hope for and assurance about what we do not see. Today, let us remember that our journey with God requires stepping out in faith, even when the path ahead seems unclear."
    ),
    SavedVerseListEntry(
        id = "saved-verse-3",
        verseId = "verse-3",
        title = "Walking in Faith",
        reference = "Hebrews 11:1",
        body = "Now faith is confidence in what we hope for and assurance about what we do not see. Today, let us remember that our journey with God requires stepping out in faith, even when the path ahead seems unclear."
    ),
    SavedVerseListEntry(
        id = "saved-verse-4",
        verseId = "verse-4",
        title = "Walking in Faith",
        reference = "Hebrews 11:1",
        body = "Now faith is confidence in what we hope for and assurance about what we do not see. Today, let us remember that our journey with God requires stepping out in faith, even when the path ahead seems unclear."
    )
)

@Preview(showBackground = true)
@Composable
private fun AllSavedVersesDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AllSavedVersesScreen(
                verses = DefaultSavedVersesEntries,
                collections = emptyList(),
                createCollectionNamed = { _, cb -> cb(Result.success("preview-id")) },
                onAddVersesToCollection = { _, _, cb -> cb(Result.success(Unit)) },
            )
        }
    }
}

