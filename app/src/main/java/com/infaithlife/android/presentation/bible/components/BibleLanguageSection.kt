package com.infaithlife.android.presentation.bible.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val LanguageSheetTopShape = RoundedCornerShape(
    16.dp
)

/**
 * Collapsed row on the main hub; opens the full-body language picker (same screen).
 */
@Composable
fun BibleLanguageSummaryCard(
    selectedLanguageDisplay: String,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showBorder = !isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val shape = RoundedCornerShape(BibleUiTokens.CardCornerRadius)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (showBorder) BorderStroke(BibleUiTokens.CardBorderWidth, primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenLanguagePicker)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_globe),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = Color.Unspecified
                )
                Text(
                    text = stringResource(R.string.bible_language_label),
                    modifier = Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    ),
                    fontSize = 16.sp,
                    color = onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedLanguageDisplay,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    color = onSurface,
                    fontSize = 14.sp
                )
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(16.dp),
                    tint = primary
                )
            }
        }
    }
}

/**
 * Replaces the hub body: “Select Language” header, optional search, scrollable list in a tall sheet.
 */
@Composable
fun BibleLanguagePickerBody(
    searchVisible: Boolean,
    onSearchVisibleChange: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    languages: List<BibleLanguage>,
    onLanguageSelected: (BibleLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val showBorder = !isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val q = searchQuery.trim()
    val filtered =
        if (q.isEmpty()) {
            languages
        } else {
            languages.filter { lang ->
                lang.displayName.contains(q, ignoreCase = true) ||
                    lang.nativeName.contains(q, ignoreCase = true) ||
                    lang.code.contains(q, ignoreCase = true)
            }
        }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bible_select_language),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                color = onSurface
            )
            IconButton(
                onClick = {
                    val next = !searchVisible
                    onSearchVisibleChange(next)
                    if (!next) onSearchQueryChange("")
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = stringResource(R.string.bible_search_content_description),
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        AnimatedVisibility(visible = searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .border(width = 1.dp, color = primary, shape = RoundedCornerShape(12.dp)),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.bible_search_hint)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = primary.copy(alpha = 0.55f),
                    focusedTextColor = onSurface,
                    unfocusedTextColor = onSurface,
                    cursorColor = primary,
                    focusedContainerColor = surfaceVariant,
                    unfocusedContainerColor = surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = LanguageSheetTopShape,
            colors = CardDefaults.cardColors(containerColor = surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = if (showBorder) BorderStroke(BibleUiTokens.CardBorderWidth, primary) else null
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                items(filtered, key = { it.id ?: it.code }) { lang ->
                    BibleLanguageRow(
                        language = lang,
                        onClick = { onLanguageSelected(lang) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BibleLanguageRow(
    language: BibleLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = language.displayName,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
            color = onSurface,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.width(5.dp))
        if (language.hasAudio) {
            Icon(
                painter = painterResource(R.drawable.ic_audio),
                contentDescription = stringResource(R.string.bible_language_audio_content_description),
                modifier = Modifier.size(20.dp),
                tint = Color.Unspecified
            )
        } else {
            Spacer(Modifier.size(20.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BibleLanguagePickerBodyPreview() {
    InFaithTheme {
        BibleLanguagePickerBody(
            searchVisible = false,
            onSearchVisibleChange = {},
            searchQuery = "",
            onSearchQueryChange = {},
            languages = BibleVersionsMockData.languages,
            onLanguageSelected = {}
        )
    }
}
