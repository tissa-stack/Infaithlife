package com.infaithlife.android.presentation.bible.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.DownloadStatus
import com.infaithlife.android.presentation.onboarding.OnboardingInter

@Composable
fun BibleDownloadedSection(
    bibles: List<Bible>,
    onBibleClick: (Bible) -> Unit,
    onBibleLongPress: (Bible) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        BibleSectionHeading(text = stringResource(R.string.bible_section_downloaded))
        bibles.forEach { bible ->
            BibleVersionCard(
                bible = bible,
                kind = BibleVersionCardKind.Downloaded,
                downloadStatus = DownloadStatus.DOWNLOADED,
                onDownloadAction = null,
                onCardClick = { onBibleClick(bible) },
                onCardLongClick = { onBibleLongPress(bible) },
                modifier = Modifier.padding(top = BibleUiTokens.CardVerticalSpacing)
            )
        }
        Text(
            text = "Long press to remove the bible from downloads",
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = OnboardingInter,
            fontSize = 10.sp
        )
    }
}

@Composable
fun BibleAvailableSection(
    bibles: List<Bible>,
    downloadStatusById: Map<String, DownloadStatus>,
    downloadProgressById: Map<String, Float>,
    onDownloadClick: (String) -> Unit,
    onReadOnlineClick: (Bible) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        BibleSectionHeading(
            text = stringResource(R.string.bible_section_versions, bibles.size)
        )
        bibles.forEach { bible ->
            val status = downloadStatusById[bible.id] ?: DownloadStatus.NOT_DOWNLOADED
            BibleVersionCard(
                bible = bible,
                kind = BibleVersionCardKind.Available,
                downloadStatus = status,
                downloadProgress = downloadProgressById[bible.id],
                onDownloadAction = { onDownloadClick(bible.id) },
                onCardClick = null,
                onReadOnlineClick = { onReadOnlineClick(bible) },
                modifier = Modifier.padding(top = BibleUiTokens.CardVerticalSpacing)
            )
        }
    }
}

@Composable
fun BibleSectionHeading(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier.padding(
            top = BibleUiTokens.SectionTitleTopSpacing,
            bottom = 4.dp
        ),
        style = MaterialTheme.typography.titleSmall.copy(
            fontFamily = OnboardingInter,
            fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onBackground
    )
}
