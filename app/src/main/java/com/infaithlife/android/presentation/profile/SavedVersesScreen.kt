package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleCollectionItem
import com.infaithlife.android.presentation.bible.modal.BibleCollectionListRow
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val previewCollectionsWithItems = listOf(
    BibleCollectionItem(1, "Job Chapter-1"),
    BibleCollectionItem(2, "Job Chapter-2"),
    BibleCollectionItem(3, "Job Chapter-3"),
    BibleCollectionItem(4, "Job Chapter-4"),
    BibleCollectionItem(5, "Job Chapter-5")
)

@Composable
fun SavedVersesScreen(
    collections: List<BibleCollectionItem> = emptyList(),
    onBack: () -> Unit = {},
    onCreateCollection: () -> Unit = {},
    onViewAllVerses: () -> Unit = {},
    onCollectionClick: (BibleCollectionItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.85f else 0.55f)
    val featuredRef = stringResource(R.string.profile_saved_featured_reference)
    val previewSnippet = stringResource(R.string.profile_saved_collection_preview_snippet)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp)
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
                onClick = onCreateCollection,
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
            Text(
                text = stringResource(R.string.profile_saved_verses_view_all),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                color = onBackground,
                modifier = Modifier.clickable(onClick = onViewAllVerses),
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        SavedVerseItemCard(
            title = stringResource(R.string.profile_saved_featured_title),
            reference = featuredRef,
            body = stringResource(R.string.profile_saved_featured_body)
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.profile_saved_verses_section_collections),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
            color = primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (collections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_empty_collection),
                    contentDescription = stringResource(R.string.profile_saved_collections_empty_content_description),
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(240.dp),
                    contentScale = ContentScale.Fit
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                collections.forEach { item ->
                    BibleCollectionListRow(
                        collectionName = item.name,
                        previewVerseText = previewSnippet,
                        previewVerseReference = featuredRef,
                        selected = false,
                        onClick = { onCollectionClick(item) },
                        bookmarkIconRes = R.drawable.ic_saved
                    )
                }
            }
        }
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
