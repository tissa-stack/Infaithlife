package com.infaithlife.android.presentation.bible.modal

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme

data class BibleCollectionItem(
    val id: String,
    val name: String
)

/**
 * Single row in the save-to-collection list (also used on Saved Verses).
 */
@Composable
fun BibleCollectionListRow(
    collectionName: String,
    previewVerseText: String,
    previewVerseReference: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bookmarkIconRes: Int = R.drawable.ic_save
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val isDark = isSystemInDarkTheme()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isDark) 0.dp else 0.05.dp,
                color = primary,
                shape = RoundedCornerShape(12.dp)
            )
            .background(
                if (selected) primary else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = collectionName,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Image(
                painter = painterResource(bookmarkIconRes),
                contentDescription = null,
                modifier = Modifier.height(13.dp)
            )
        }
        Box(
            modifier = Modifier
                .width(120.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Column {
                val verseNumber = previewVerseReference.substringAfter(":", "")
                Text(
                    text = "${verseNumber.ifBlank { "1" }}  $previewVerseText",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else onSurface,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isDark) 0.08.dp else 0.05.dp,
                            color = primary,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .padding(3.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = previewVerseReference,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else primary
                    )
                }
            }
        }
    }
}

private enum class SaveCollectionSheetPage { EMPTY, LIST, CREATE }
private enum class VerseCardStyle { COMPACT_SAVED, EXPANDED_EDITOR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleSaveToCollectionBottomSheet(
    visible: Boolean,
    verseText: String,
    verseReference: String,
    collections: List<BibleCollectionItem>,
    onDismiss: () -> Unit,
    onCreateCollection: (String, (Result<String>) -> Unit) -> Unit,
    onSaveToCollection: (String, (Result<Unit>) -> Unit) -> Unit,
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BibleBottomSheetDragHandle() },
        shape = RoundedCornerShape(0.dp)
    ) {
        BibleSaveToCollectionSheetContent(
            verseText = verseText,
            verseReference = verseReference,
            collections = collections,
            onDone = onDismiss,
            onCreateCollection = onCreateCollection,
            onSaveToCollection = onSaveToCollection
        )
    }
}

@Composable
fun BibleSaveToCollectionSheetContent(
    verseText: String,
    verseReference: String,
    collections: List<BibleCollectionItem>,
    onDone: () -> Unit,
    onCreateCollection: (String, (Result<String>) -> Unit) -> Unit,
    onSaveToCollection: (String, (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    var page by rememberSaveable(collections.size) {
        mutableStateOf(if (collections.isEmpty()) SaveCollectionSheetPage.EMPTY else SaveCollectionSheetPage.LIST)
    }
    var nameInput by rememberSaveable { mutableStateOf("") }
    var selectedCollectionId by rememberSaveable(collections.size) { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (page) {
            SaveCollectionSheetPage.EMPTY -> {
                SheetHeader(
                    left = stringResource(R.string.bible_collection_cancel),
                    title = "",
                    right = "",
                    onLeft = onDone,
                    onRight = {}
                )
                Spacer(modifier = Modifier.height(8.dp))
                SavedVerseCard(verseText, verseReference, VerseCardStyle.COMPACT_SAVED)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.bible_collection_empty_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Medium
                    ),
                    color = onSurface,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.bible_collection_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    color = onSurface.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = { page = SaveCollectionSheetPage.CREATE },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        stringResource(R.string.bible_collection_start),
                        fontFamily = OnboardingInter
                    )
                }
            }

            SaveCollectionSheetPage.CREATE -> {
                SheetHeader(
                    left = stringResource(R.string.bible_collection_cancel),
                    title = stringResource(R.string.bible_collection_new),
                    right = stringResource(R.string.bible_collection_save),
                    onLeft = onDone,
                    rightEnabled = nameInput.trim().isNotEmpty() && !saving,
                    rightColor = if (nameInput.trim().isNotEmpty() && !saving) onSurface else onSurface.copy(alpha = 0.42f),
                    onRight = {
                        val trimmed = nameInput.trim()
                        if (trimmed.isNotEmpty() && !saving) {
                            saving = true
                            onCreateCollection(trimmed) { createResult ->
                                createResult.fold(
                                    onSuccess = { newId ->
                                        onSaveToCollection(newId) { saveResult ->
                                            saving = false
                                            saveResult.fold(
                                                onSuccess = { onDone() },
                                                onFailure = { e ->
                                                    Toast.makeText(
                                                        context,
                                                        e.localizedMessage?.takeIf { it.isNotBlank() }
                                                            ?: context.getString(R.string.profile_collection_action_failed),
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                },
                                            )
                                        }
                                    },
                                    onFailure = { e ->
                                        saving = false
                                        Toast.makeText(
                                            context,
                                            e.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: context.getString(R.string.profile_collection_action_failed),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                )
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SavedVerseCard(verseText, verseReference, VerseCardStyle.EXPANDED_EDITOR)
                Spacer(modifier = Modifier.height(100.dp))
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text(stringResource(R.string.bible_collection_name_hint)) }
                )
            }

            SaveCollectionSheetPage.LIST -> {
                SheetHeader(
                    left = stringResource(R.string.bible_collection_cancel),
                    title = "",
                    right = stringResource(R.string.bible_collection_save),
                    onLeft = onDone,
                    rightEnabled = !saving,
                    rightColor = if (!saving) onSurface else onSurface.copy(alpha = 0.42f),
                    onRight = {
                        val chosenId = selectedCollectionId
                        when {
                            saving -> Unit
                            chosenId == null -> onDone()
                            else -> {
                                saving = true
                                onSaveToCollection(chosenId) { result ->
                                    saving = false
                                    result.fold(
                                        onSuccess = { onDone() },
                                        onFailure = { e ->
                                            Toast.makeText(
                                                context,
                                                e.localizedMessage?.takeIf { it.isNotBlank() }
                                                    ?: context.getString(R.string.profile_collection_action_failed),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    )
                                }
                            }
                        }
                    }
                )
                SavedVerseCard(verseText, verseReference, VerseCardStyle.COMPACT_SAVED)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.bible_collection_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                        color = primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { page = SaveCollectionSheetPage.CREATE }) {
                        Text(stringResource(R.string.bible_collection_new), color = onSurface)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    collections.forEach { collection ->
                        val selected = selectedCollectionId == collection.id
                        BibleCollectionListRow(
                            collectionName = collection.name,
                            previewVerseText = verseText,
                            previewVerseReference = verseReference,
                            selected = selected,
                            onClick = {
                                selectedCollectionId =
                                    if (selectedCollectionId == collection.id) null else collection.id
                            }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SheetHeader(
    left: String,
    title: String,
    right: String,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    leftColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
    rightColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    rightEnabled: Boolean = right.isNotBlank()
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onLeft, enabled = left.isNotBlank()) { Text(left, color = leftColor) }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
            fontWeight = FontWeight.SemiBold,
            color = titleColor
        )
        TextButton(onClick = onRight, enabled = rightEnabled) { Text(right, color = rightColor) }
    }
}

@Composable
private fun SavedVerseCard(
    verseText: String,
    verseReference: String,
    style: VerseCardStyle
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    when (style) {
        VerseCardStyle.COMPACT_SAVED -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.bible_collection_saved_to_default),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                            color = primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Image(
                            painter = painterResource(R.drawable.ic_saved),
                            contentDescription = null,
                            modifier = Modifier.height(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.18.dp, primary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = verseText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = OnboardingPlayfairDisplay,
                                fontWeight = FontWeight.Bold
                            ),
                            color = onSurface,
                            fontSize = 11.sp,
                            maxLines = 4
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = verseReference,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                            color = primary
                        )
                    }
                }
            }
        }

        VerseCardStyle.EXPANDED_EDITOR -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, primary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = verseText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = OnboardingPlayfairDisplay,
                            fontWeight = FontWeight.Bold
                        ),
                        fontSize = 15.sp,
                        color = onSurface,
                        lineHeight = 22.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.End) {
                    Text(
                        text = verseReference,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingPlayfairDisplay),
                        color = primary,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleSaveToCollectionSheetContentEmptyPreview() {
    InFaithTheme {
        BibleSaveToCollectionSheetContent(
            verseText = "For God so loved the world that he gave his one and only Son, that whoever believes in him shall not perish but have eternal life.",
            verseReference = "John 3:16",
            collections = emptyList(),
            onDone = {},
            onCreateCollection = { _, cb -> cb(Result.success("0")) },
            onSaveToCollection = { _, cb -> cb(Result.success(Unit)) }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleSaveToCollectionSheetContentListPreview() {
    InFaithTheme {
        BibleSaveToCollectionSheetContent(
            verseText = "For God so loved the world that he gave his one and only Son, that whoever believes in him shall not perish but have eternal life.",
            verseReference = "John 3:16",
            collections = listOf(
                BibleCollectionItem("1", "Daily Verses"),
                BibleCollectionItem("2", "Faith & Hope"),
                BibleCollectionItem("3", "My Favorites")
            ),
            onDone = {},
            onCreateCollection = { _, cb -> cb(Result.success("0")) },
            onSaveToCollection = { _, cb -> cb(Result.success(Unit)) }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BibleSaveToCollectionBottomSheetPreview() {
    InFaithTheme {
        BibleSaveToCollectionBottomSheet(
            visible = true,
            verseText = "For God so loved the world that he gave his one and only Son.",
            verseReference = "John 3:16",
            collections = listOf(
                BibleCollectionItem("1", "Daily Verses"),
                BibleCollectionItem("2", "Faith & Hope")
            ),
            onDismiss = {},
            onCreateCollection = { _, cb -> cb(Result.success("0")) },
            onSaveToCollection = { _, cb -> cb(Result.success(Unit)) }
        )
    }
}


