package com.infaithlife.android.presentation.bible.components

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
import com.infaithlife.android.presentation.profile.ShimmerBox

/** Placeholder inside the verse card while chapter text loads. */
@Composable
fun BibleVersesShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        repeat(12) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (it % 3 == 0) 48.dp else 22.dp)
                    .padding(top = if (it == 0) 0.dp else BibleUiTokens.CardVerticalSpacing),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}
