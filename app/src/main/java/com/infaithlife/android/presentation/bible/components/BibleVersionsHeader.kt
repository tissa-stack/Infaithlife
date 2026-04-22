package com.infaithlife.android.presentation.bible.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay

@Composable
fun BibleVersionsTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.profile_edit_back_content_description),
            modifier = Modifier
                .size(16.dp)
                .clickable(onClick = onBack),
            tint = onBg
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = stringResource(R.string.bible_versions_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                ),
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = onBg
            )
            Text(
                text = stringResource(R.string.bible_versions_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = onBg.copy(alpha = 0.9f)
            )
        }
    }
}
