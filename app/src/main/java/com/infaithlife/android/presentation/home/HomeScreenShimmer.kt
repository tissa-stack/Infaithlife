package com.infaithlife.android.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infaithlife.android.presentation.profile.ShimmerBox

private val CardCorner = 16.dp
private val CardInnerPadding = 16.dp

/**
 * Mirrors [HomeScreen] layout (top bar, daily verse card, share card) for loading state.
 */
@Composable
fun HomeScreenShimmer(
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val surface = MaterialTheme.colorScheme.surface
    val cardElevation = if (isDark) 0.dp else 4.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        HomeTopBarShimmer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 24.dp + contentBottomPadding
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            DailyPromiseCardShimmer(
                cardElevation = cardElevation,
                surface = surface,
            )
            ShareInfaithCardShimmer(
                cardElevation = cardElevation,
                surface = surface,
                isDark = isDark,
            )
        }
    }
}

@Composable
private fun HomeTopBarShimmer(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShimmerBox(
                modifier = Modifier.size(24.dp),
                shape = CircleShape,
            )
            ShimmerBox(
                modifier = Modifier
                    .width(132.dp)
                    .height(16.dp),
                shape = RoundedCornerShape(8.dp),
            )
        }
        ShimmerBox(
            modifier = Modifier.size(26.dp),
            shape = RoundedCornerShape(8.dp),
        )
    }
}

@Composable
private fun DailyPromiseCardShimmer(
    cardElevation: Dp,
    surface: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(CardInnerPadding)
                    .clip(RoundedCornerShape(8.dp)),
                shape = RoundedCornerShape(8.dp),
            )
            Column(
                modifier = Modifier.padding(CardInnerPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(22.dp),
                    shape = RoundedCornerShape(8.dp),
                )
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(18.dp),
                    shape = RoundedCornerShape(8.dp),
                )
                repeat(3) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        shape = RoundedCornerShape(6.dp),
                    )
                }
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .height(14.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 0.dp)
                            .height(41.dp),
                        shape = RoundedCornerShape(8.dp),
                    )
                    ShimmerBox(
                        modifier = Modifier
                            .height(41.dp)
                            .width(41.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareInfaithCardShimmer(
    cardElevation: Dp,
    surface: Color,
    isDark: Boolean,
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
        border = if (!isDark) BorderStroke(1.dp, primary) else null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .padding(CardInnerPadding)
                    .clip(RoundedCornerShape(30.dp)),
                shape = RoundedCornerShape(30.dp),
            )
            Column(
                modifier = Modifier.padding(CardInnerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(22.dp),
                    shape = RoundedCornerShape(8.dp),
                )
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(14.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(14.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(41.dp),
                    shape = RoundedCornerShape(8.dp),
                )
            }
        }
    }
}
