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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infaithlife.android.presentation.bible.components.BibleUiTokens
import com.infaithlife.android.presentation.profile.ShimmerBox

/**
 * Mirrors [SelectBibleScreen] list body (language row + version cards) while versions load.
 */
@Composable
fun SelectBibleScreenShimmer(
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(BibleUiTokens.CardCornerRadius)
        )
        Spacer(modifier = Modifier.height(20.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(18.dp),
            shape = RoundedCornerShape(6.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        repeat(6) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .padding(top = if (it == 0) 0.dp else BibleUiTokens.CardVerticalSpacing),
                shape = RoundedCornerShape(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(28.dp + contentBottomPadding))
    }
}
