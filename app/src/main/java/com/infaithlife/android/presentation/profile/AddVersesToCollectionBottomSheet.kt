package com.infaithlife.android.presentation.profile

import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleBottomSheetDragHandle
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.util.userMessage

private fun toastVersesAddedToNamedCollection(context: android.content.Context, count: Int, collectionName: String) {
    val label = collectionName.trim().ifBlank {
        context.getString(R.string.profile_collection_list_placeholder)
    }
    val msg = context.resources.getQuantityString(
        R.plurals.profile_verses_added_to_collection_named_toast,
        count,
        count,
        label,
    )
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

private enum class AddVersesSheetPage { LIST, CREATE }

/** Light theme: white cards, soft peach borders, near-black type (reference). */
private val LightCardBackground = Color.White
private val LightBorderPeach = Color(0xFFFFD8C2)
private val LightTextPrimary = Color(0xFF1A1A1A)
private val LightPreviewBackground = Color(0xFFF5F5F5)

/** Dark theme: charcoal cards, orange accents, white/light gray type (reference). */
private val DarkSheetCardBackground = Color(0xFF000000)
private val DarkInputFill = Color(0xFF252525)
private val DarkPreviewBackground = Color(0xFF1E1E1E)

private data class AddVersesSheetThemeColors(
    val createCardBg: Color,
    val sectionLabel: Color,
    val createTitleText: Color,
    val createActionEnabled: Color,
    val createActionDisabled: Color,
    val newCollectionLink: Color,
    val inputBorderIdle: Color,
    val inputContainerBg: Color,
    val inputText: Color,
    val inputTextError: Color,
    val placeholder: Color,
    val listRowBg: Color,
    val listRowBorder: Color,
    val previewBg: Color,
    val previewVerseText: Color,
    val previewReference: Color,
    val cancelAction: Color
)

@Composable
private fun rememberAddVersesSheetThemeColors(): AddVersesSheetThemeColors {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    return remember(isDark, primary, error) {
        if (isDark) {
            AddVersesSheetThemeColors(
                createCardBg = DarkSheetCardBackground,
                sectionLabel = Color.White.copy(alpha = 0.55f),
                createTitleText = Color.White,
                createActionEnabled = Color.White,
                createActionDisabled = Color.White.copy(alpha = 0.45f),
                newCollectionLink = Color.White,
                inputBorderIdle = primary,
                inputContainerBg = DarkInputFill,
                inputText = Color.White,
                inputTextError = error,
                placeholder = Color.White.copy(alpha = 0.55f),
                listRowBg = DarkSheetCardBackground,
                listRowBorder = primary,
                previewBg = DarkPreviewBackground,
                previewVerseText = Color.White,
                previewReference = primary,
                cancelAction = primary
            )
        } else {
            AddVersesSheetThemeColors(
                createCardBg = LightCardBackground,
                sectionLabel = LightTextPrimary.copy(alpha = 0.45f),
                createTitleText = LightTextPrimary,
                createActionEnabled = LightTextPrimary,
                createActionDisabled = LightTextPrimary.copy(alpha = 0.42f),
                newCollectionLink = LightTextPrimary,
                inputBorderIdle = LightBorderPeach,
                inputContainerBg = LightCardBackground,
                inputText = LightTextPrimary,
                inputTextError = error,
                placeholder = LightTextPrimary.copy(alpha = 0.45f),
                listRowBg = LightCardBackground,
                listRowBorder = LightBorderPeach,
                previewBg = LightPreviewBackground,
                previewVerseText = LightTextPrimary,
                previewReference = primary,
                cancelAction = primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVersesToCollectionBottomSheet(
    visible: Boolean,
    previewVerseText: String,
    previewVerseReference: String,
    collections: List<BibleCollectionItem>,
    /** Number of verses being added (drives singular vs plural success message). */
    versesAddedCount: Int = 1,
    onDismiss: () -> Unit,
    onSuccessfulAdd: () -> Unit = {},
    onExistingCollectionChosen: (BibleCollectionItem, (Result<Unit>) -> Unit) -> Unit,
    onCreateCollection: (String, (Result<Unit>) -> Unit) -> Unit,
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BibleBottomSheetDragHandle() },
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        AddVersesToCollectionSheetContent(
            previewVerseText = previewVerseText,
            previewVerseReference = previewVerseReference,
            collections = collections,
            versesAddedCount = versesAddedCount,
            onDismiss = onDismiss,
            onSuccessfulAdd = onSuccessfulAdd,
            onExistingCollectionChosen = onExistingCollectionChosen,
            onCreateCollection = onCreateCollection
        )
    }
}

@Composable
fun AddVersesToCollectionSheetContent(
    previewVerseText: String,
    previewVerseReference: String,
    collections: List<BibleCollectionItem>,
    versesAddedCount: Int = 1,
    onDismiss: () -> Unit,
    onSuccessfulAdd: () -> Unit = {},
    onExistingCollectionChosen: (BibleCollectionItem, (Result<Unit>) -> Unit) -> Unit,
    onCreateCollection: (String, (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val themeColors = rememberAddVersesSheetThemeColors()
    var page by remember { mutableStateOf(AddVersesSheetPage.LIST) }
    var nameInput by remember { mutableStateOf("") }
    var showDuplicateError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        if (page == AddVersesSheetPage.CREATE) {
            showDuplicateError = false
            nameInput = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        when (page) {
            AddVersesSheetPage.LIST -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.bible_collection_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.bible_collection_new),
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                        color = themeColors.newCollectionLink,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { page = AddVersesSheetPage.CREATE }
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(collections, key = { it.id }) { collection ->
                        AddVersesCollectionPickRow(
                            collectionName = collection.name,
                            previewVerseText = collection.previewVerseText,
                            previewVerseReference = collection.previewVerseReference,
                            themeColors = themeColors,
                            primaryAccent = primary,
                            onClick = {
                                if (!saving) {
                                    saving = true
                                    onExistingCollectionChosen(collection) { result ->
                                        saving = false
                                        result.fold(
                                            onSuccess = {
                                                toastVersesAddedToNamedCollection(
                                                    context,
                                                    versesAddedCount,
                                                    collection.name,
                                                )
                                                onSuccessfulAdd()
                                                onDismiss()
                                            },
                                            onFailure = { e ->
                                                Toast.makeText(
                                                    context,
                                                    e.userMessage(context),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }

            AddVersesSheetPage.CREATE -> {
                if (isDark) {
                    Text(
                        text = stringResource(R.string.profile_new_collection_section_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        color = themeColors.sectionLabel,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = themeColors.createCardBg,
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.profile_new_collection_name_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                                color = themeColors.createTitleText,
                                fontWeight = FontWeight.Bold
                            )
                            val trimmed = nameInput.trim()
                            TextButton(
                                onClick = {
                                    if (trimmed.isEmpty() || saving) return@TextButton
                                    val duplicate = collections.any {
                                        it.name.equals(trimmed, ignoreCase = true)
                                    }
                                    if (duplicate) {
                                        showDuplicateError = true
                                        return@TextButton
                                    }
                                    saving = true
                                    onCreateCollection(trimmed) { result ->
                                        saving = false
                                        result.fold(
                                            onSuccess = {
                                                toastVersesAddedToNamedCollection(
                                                    context,
                                                    versesAddedCount,
                                                    trimmed,
                                                )
                                                onSuccessfulAdd()
                                                onDismiss()
                                            },
                                            onFailure = { e ->
                                                Toast.makeText(
                                                    context,
                                                    e.userMessage(context),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                        )
                                    }
                                },
                                enabled = trimmed.isNotEmpty() && !saving,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = themeColors.createActionEnabled,
                                    disabledContentColor = themeColors.createActionDisabled
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_new_collection_create),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                                    fontWeight = if (trimmed.isNotEmpty()) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val fieldTextColor =
                            if (showDuplicateError) themeColors.inputTextError else themeColors.inputText
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = {
                                nameInput = it
                                showDuplicateError = false
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            isError = showDuplicateError,
                            supportingText = if (showDuplicateError) {
                                {
                                    Text(
                                        text = stringResource(R.string.profile_collection_name_duplicate),
                                        color = themeColors.inputTextError
                                    )
                                }
                            } else null,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.bible_collection_name_hint),
                                    color = themeColors.placeholder
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = fieldTextColor,
                                unfocusedTextColor = fieldTextColor,
                                disabledTextColor = fieldTextColor,
                                errorTextColor = themeColors.inputTextError,
                                focusedBorderColor = if (showDuplicateError) {
                                    themeColors.inputTextError
                                } else {
                                    themeColors.inputBorderIdle
                                },
                                unfocusedBorderColor = if (showDuplicateError) {
                                    themeColors.inputTextError
                                } else {
                                    themeColors.inputBorderIdle
                                },
                                cursorColor = primary,
                                focusedContainerColor = themeColors.inputContainerBg,
                                unfocusedContainerColor = themeColors.inputContainerBg,
                                disabledContainerColor = themeColors.inputContainerBg,
                                errorBorderColor = themeColors.inputTextError,
                                errorSupportingTextColor = themeColors.inputTextError,
                                focusedPlaceholderColor = themeColors.placeholder,
                                unfocusedPlaceholderColor = themeColors.placeholder
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { page = AddVersesSheetPage.LIST }) {
                            Text(
                                text = stringResource(R.string.bible_collection_cancel),
                                color = themeColors.cancelAction
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateVerseCollectionNameBottomSheet(
    visible: Boolean,
    collections: List<BibleCollectionItem>,
    onDismiss: () -> Unit,
    createCollectionNamed: (String, (Result<String>) -> Unit) -> Unit,
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val themeColors = rememberAddVersesSheetThemeColors()
    var nameInput by remember { mutableStateOf("") }
    var showDuplicateError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            nameInput = ""
            showDuplicateError = false
            saving = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BibleBottomSheetDragHandle() },
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            if (isDark) {
                Text(
                    text = stringResource(R.string.profile_new_collection_section_label),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                    color = themeColors.sectionLabel,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = themeColors.createCardBg,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.profile_new_collection_name_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                            color = themeColors.createTitleText,
                            fontWeight = FontWeight.Bold
                        )
                        val trimmed = nameInput.trim()
                        TextButton(
                            onClick = {
                                if (trimmed.isEmpty() || saving) return@TextButton
                                val duplicate = collections.any {
                                    it.name.equals(trimmed, ignoreCase = true)
                                }
                                if (duplicate) {
                                    showDuplicateError = true
                                    return@TextButton
                                }
                                saving = true
                                createCollectionNamed(trimmed) { result ->
                                    saving = false
                                    result.fold(
                                        onSuccess = {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.profile_collection_created_toast),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                            onDismiss()
                                        },
                                        onFailure = { e ->
                                            Toast.makeText(
                                                context,
                                                e.userMessage(context),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    )
                                }
                            },
                            enabled = trimmed.isNotEmpty() && !saving,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = themeColors.createActionEnabled,
                                disabledContentColor = themeColors.createActionDisabled
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.profile_new_collection_create),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                                fontWeight = if (trimmed.isNotEmpty()) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val fieldTextColor =
                        if (showDuplicateError) themeColors.inputTextError else themeColors.inputText
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            showDuplicateError = false
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        isError = showDuplicateError,
                        supportingText = if (showDuplicateError) {
                            {
                                Text(
                                    text = stringResource(R.string.profile_collection_name_duplicate),
                                    color = themeColors.inputTextError
                                )
                            }
                        } else null,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.bible_collection_name_hint),
                                color = themeColors.placeholder
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = fieldTextColor,
                            unfocusedTextColor = fieldTextColor,
                            disabledTextColor = fieldTextColor,
                            errorTextColor = themeColors.inputTextError,
                            focusedBorderColor = if (showDuplicateError) {
                                themeColors.inputTextError
                            } else {
                                themeColors.inputBorderIdle
                            },
                            unfocusedBorderColor = if (showDuplicateError) {
                                themeColors.inputTextError
                            } else {
                                themeColors.inputBorderIdle
                            },
                            cursorColor = primary,
                            focusedContainerColor = themeColors.inputContainerBg,
                            unfocusedContainerColor = themeColors.inputContainerBg,
                            disabledContainerColor = themeColors.inputContainerBg,
                            errorBorderColor = themeColors.inputTextError,
                            errorSupportingTextColor = themeColors.inputTextError,
                            focusedPlaceholderColor = themeColors.placeholder,
                            unfocusedPlaceholderColor = themeColors.placeholder
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { if (!saving) onDismiss() }, enabled = !saving) {
                        Text(
                            text = stringResource(R.string.bible_collection_cancel),
                            color = themeColors.cancelAction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddVersesCollectionPickRow(
    collectionName: String,
    previewVerseText: String?,
    previewVerseReference: String?,
    themeColors: AddVersesSheetThemeColors,
    primaryAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, themeColors.listRowBorder, RoundedCornerShape(12.dp))
            .background(themeColors.listRowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Text(
                text = collectionName,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                color = primaryAccent,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                painter = painterResource(R.drawable.ic_saved),
                contentDescription = null,
                modifier = Modifier.height(14.dp),
                tint = primaryAccent
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        val hasPreview = !previewVerseText.isNullOrBlank() || !previewVerseReference.isNullOrBlank()
        if (hasPreview) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(themeColors.previewBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column {
                    Text(
                        text = previewVerseText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingPlayfairDisplay),
                        color = themeColors.previewVerseText,
                        maxLines = 3,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = previewVerseReference.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                            color = themeColors.previewReference,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
