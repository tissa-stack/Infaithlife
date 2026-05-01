package com.infaithlife.android.presentation.profile

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleBottomSheetDragHandle
import com.infaithlife.android.presentation.onboarding.OnboardingInter

/** Single option in a saved-verse filter dropdown ([value] is sent to the API, [label] is shown in UI). */
data class SavedVerseFilterOption(
    val value: String,
    val label: String,
)

data class SavedVersesFilters(
    val languageCode: String? = null,
    val versionCode: String? = null,
    val chapterNumber: Int? = null,
) {
    val hasAnySelection: Boolean
        get() = languageCode != null || versionCode != null || chapterNumber != null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedVersesFilterBottomSheet(
    visible: Boolean,
    currentFilters: SavedVersesFilters,
    languageOptions: List<SavedVerseFilterOption>,
    versionOptions: List<SavedVerseFilterOption>,
    chapterNumbers: List<Int>,
    onDismiss: () -> Unit,
    onApply: (SavedVersesFilters) -> Unit
) {
    if (!visible) return
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = !isLandscape)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BibleBottomSheetDragHandle() },
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        SavedVersesFilterSheetContent(
            currentFilters = currentFilters,
            languageOptions = languageOptions,
            versionOptions = versionOptions,
            chapterNumbers = chapterNumbers,
            onDismiss = onDismiss,
            onApply = onApply
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedVersesFilterSheetContent(
    currentFilters: SavedVersesFilters,
    languageOptions: List<SavedVerseFilterOption>,
    versionOptions: List<SavedVerseFilterOption>,
    chapterNumbers: List<Int>,
    onDismiss: () -> Unit,
    onApply: (SavedVersesFilters) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val fieldBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface

    var language by remember(currentFilters.languageCode) { mutableStateOf(currentFilters.languageCode) }
    var bible by remember(currentFilters.versionCode) { mutableStateOf(currentFilters.versionCode) }
    var chapter by remember(currentFilters.chapterNumber) { mutableStateOf(currentFilters.chapterNumber?.toString()) }

    val scrollState = rememberScrollState()
    val anyLabel = stringResource(R.string.profile_saved_filter_any)
    val hasAnyFacet = languageOptions.isNotEmpty() || versionOptions.isNotEmpty() || chapterNumbers.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.profile_saved_filter_title),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                color = primary,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(
                onClick = {
                    language = null
                    bible = null
                    chapter = null
                }
            ) {
                Text(
                    text = stringResource(R.string.profile_saved_filter_reset),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    color = onSurface.copy(alpha = 0.55f)
                )
            }
        }

        if (!hasAnyFacet) {
            Text(
                text = stringResource(R.string.profile_saved_filter_no_options_hint),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = onSurface.copy(alpha = 0.65f),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        FilterCodedDropDownField(
            label = stringResource(R.string.profile_saved_filter_select_language),
            selectedCode = language,
            options = languageOptions,
            anyLabel = anyLabel,
            enabled = languageOptions.isNotEmpty(),
            onSelect = { language = it },
            primary = primary,
            onSurface = onSurface,
            fieldBg = fieldBg,
        )
        Spacer(modifier = Modifier.height(12.dp))
        FilterCodedDropDownField(
            label = stringResource(R.string.profile_saved_filter_select_bible),
            selectedCode = bible,
            options = versionOptions,
            anyLabel = anyLabel,
            enabled = versionOptions.isNotEmpty(),
            onSelect = { bible = it },
            primary = primary,
            onSurface = onSurface,
            fieldBg = fieldBg,
        )
        Spacer(modifier = Modifier.height(12.dp))
        FilterChapterDropDownField(
            label = stringResource(R.string.profile_saved_filter_select_chapter),
            selectedChapter = chapter?.toIntOrNull(),
            chapters = chapterNumbers,
            anyLabel = anyLabel,
            enabled = chapterNumbers.isNotEmpty(),
            onSelectChapter = { chapter = it?.toString() },
            primary = primary,
            onSurface = onSurface,
            fieldBg = fieldBg,
        )

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = {
                onApply(
                    SavedVersesFilters(
                        languageCode = language,
                        versionCode = bible,
                        chapterNumber = chapter?.toIntOrNull(),
                    )
                )
                onDismiss()
            },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth(0.6f)
                .height(42.dp),
            colors = ButtonDefaults.buttonColors(containerColor = primary),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(
                text = stringResource(R.string.profile_saved_filter_apply),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 15.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterCodedDropDownField(
    label: String,
    selectedCode: String?,
    options: List<SavedVerseFilterOption>,
    anyLabel: String,
    enabled: Boolean,
    onSelect: (String?) -> Unit,
    primary: Color,
    onSurface: Color,
    fieldBg: Color,
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText =
        selectedCode?.let { c -> options.find { it.value == c }?.label } ?: anyLabel
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
            color = onSurface,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = expanded && enabled,
            onExpandedChange = { if (enabled) expanded = !expanded }
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { expanded = true },
                shape = RoundedCornerShape(10.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = primary.copy(alpha = 0.8f),
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    focusedTextColor = onSurface,
                    unfocusedTextColor = onSurface.copy(alpha = if (selectedCode == null) 0.55f else 1f),
                    focusedTrailingIconColor = onSurface.copy(alpha = 0.75f),
                    unfocusedTrailingIconColor = onSurface.copy(alpha = 0.75f),
                    disabledTextColor = onSurface.copy(alpha = 0.45f),
                    disabledBorderColor = primary.copy(alpha = 0.35f),
                    disabledTrailingIconColor = onSurface.copy(alpha = 0.35f),
                ),
                singleLine = true
            )
            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(anyLabel) },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    }
                )
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onSelect(option.value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChapterDropDownField(
    label: String,
    selectedChapter: Int?,
    chapters: List<Int>,
    anyLabel: String,
    enabled: Boolean,
    onSelectChapter: (Int?) -> Unit,
    primary: Color,
    onSurface: Color,
    fieldBg: Color,
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = selectedChapter?.let { ch ->
        stringResource(R.string.profile_saved_filter_chapter_n, ch)
    } ?: anyLabel
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
            color = onSurface,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = expanded && enabled,
            onExpandedChange = { if (enabled) expanded = !expanded }
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { expanded = true },
                shape = RoundedCornerShape(10.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = primary.copy(alpha = 0.8f),
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    focusedTextColor = onSurface,
                    unfocusedTextColor = onSurface.copy(alpha = if (selectedChapter == null) 0.55f else 1f),
                    focusedTrailingIconColor = onSurface.copy(alpha = 0.75f),
                    unfocusedTrailingIconColor = onSurface.copy(alpha = 0.75f),
                    disabledTextColor = onSurface.copy(alpha = 0.45f),
                    disabledBorderColor = primary.copy(alpha = 0.35f),
                    disabledTrailingIconColor = onSurface.copy(alpha = 0.35f),
                ),
                singleLine = true
            )
            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(anyLabel) },
                    onClick = {
                        onSelectChapter(null)
                        expanded = false
                    }
                )
                chapters.forEach { ch ->
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.profile_saved_filter_chapter_n, ch))
                        },
                        onClick = {
                            onSelectChapter(ch)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
