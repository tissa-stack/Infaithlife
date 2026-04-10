package com.infaithlife.android.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme

private val CardCorner = 16.dp
private val CardInnerPadding = 16.dp

@Composable
fun HomeScreen(
    onOpenNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val cardElevation = if (isDark) 0.dp else 4.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        HomeTopBar(
            onOpenNotifications = onOpenNotifications,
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
                    bottom = 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            DailyPromiseCard(
                cardElevation = cardElevation,
                primary = primary,
                onPrimary = onPrimary,
                isDark = isDark
            )
            ShareInfaithCard(
                cardElevation = cardElevation,
                primary = primary,
                onPrimary = onPrimary,
                isDark = isDark
            )
        }
    }
}

@Composable
private fun HomeTopBar(
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_sunrise),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = stringResource(R.string.home_good_morning),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onOpenNotifications) {
            Icon(
                painter = painterResource(R.drawable.ic_notification),
                contentDescription = stringResource(R.string.home_notifications_content_description),
                modifier = Modifier.size(26.dp),
                tint = Color.Unspecified
            )
        }
    }
}

@Composable
private fun DailyPromiseCard(
    cardElevation: Dp,
    primary: Color,
    onPrimary: Color,
    isDark: Boolean
) {
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.img_default_daily_promise),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(CardInnerPadding)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.padding(CardInnerPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_daily_promise_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Bold
                    ),
                    fontSize = 18.sp,
                    color = onSurface
                )
                Text(
                    text = stringResource(R.string.home_daily_promise_reference),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Normal
                    ),
                    color = primary
                )
                Text(
                    text = stringResource(R.string.home_daily_promise_verse),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 24.sp
                    ),
                    fontSize = 14.sp,
                    color = onSurface
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = primary,
                                fontFamily = OnboardingPlayfairDisplay,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(stringResource(R.string.home_daily_promise_explanation_label))
                        }
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = onSurface,
                                fontFamily = OnboardingPlayfairDisplay,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp
                            )
                        ) {
                            append(stringResource(R.string.home_daily_promise_explanation_body))
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { /* TODO: play audio */ },
                        modifier = Modifier
                            .width(230.dp)
                            .height(41.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.home_play),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = OnboardingInter,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = { /* TODO: share verse */ },
                        // Set height to 41.dp to match sibling and width to 41.dp for a square button
                        modifier = Modifier
                            .height(41.dp)
                            .width(41.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, primary),
                        // Removing default padding allows the icon to be visible even in a narrow button
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDark) surface else MaterialTheme.colorScheme.surface,
                            contentColor = primary
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_forward),
                            contentDescription = stringResource(R.string.home_share_verse_content_description),
                            modifier = Modifier.size(20.dp),
                            tint = primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareInfaithCard(
    cardElevation: Dp,
    primary: Color,
    onPrimary: Color,
    isDark: Boolean
) {
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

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
            Image(
                painter = painterResource(R.drawable.img_invite_friends),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .padding(CardInnerPadding)
                    .clip(RoundedCornerShape(30.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.padding(CardInnerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_share_infaith_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = onSurface,
                    textAlign = TextAlign.Center,
                    fontSize = 18.sp
                )
                Text(
                    text = stringResource(R.string.home_share_infaith_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 20.sp
                    ),
                    fontSize = 14.sp,
                    color = muted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { /* TODO: share app */ },
                    modifier = Modifier
                        .width(230.dp)
                        .height(41.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.home_share_infaith_button),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Home — light")
@Composable
private fun HomeScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen()
        }
    }
}

@Preview(showBackground = true, name = "Home — dark")
@Composable
private fun HomeScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen()
        }
    }
}
