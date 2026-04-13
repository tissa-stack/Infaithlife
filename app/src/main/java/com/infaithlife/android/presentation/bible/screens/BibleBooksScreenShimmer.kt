package com.infaithlife.android.presentation.bible.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.infaithlife.android.presentation.bible.components.BibleUiTokens
import com.infaithlife.android.presentation.profile.ShimmerBox

/** Book list placeholder while [BibleScreen] loads books (search + testament are already visible). */
@Composable
fun BibleBooksScreenShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        repeat(8) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(top = if (it == 0) 0.dp else BibleUiTokens.CardVerticalSpacing),
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}
