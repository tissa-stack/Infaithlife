package com.infaithlife.android.presentation.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.ui.theme.InFaithTheme

@Composable
fun OnBoardingScreen(
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    val logoRes = if (isSystemInDarkTheme()) {
        R.drawable.img_logo_on_dark
    } else {
        R.drawable.img_logo_on_light
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val compactHeight = maxHeight < 720.dp
            val veryCompactHeight = maxHeight < 640.dp
            val needsScroll = maxHeight < 760.dp
            val horizontalPadding = if (maxWidth < 360.dp) 16.dp else 24.dp
            val logoW = if (compactHeight) 150.dp else 175.dp
            val logoH = if (compactHeight) 140.dp else 165.dp
            val titleSize = if (compactHeight) 24.sp else 26.sp
            val topGap = if (veryCompactHeight) 12.dp else 20.dp
            val afterLogoGap = if (compactHeight) 10.dp else 40.dp
            val sectionGap = if (compactHeight) 10.dp else 13.dp
            val ctaTopGap = if (compactHeight) 18.dp else 20.dp
            val bottomGap = if (compactHeight) 12.dp else 20.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (needsScroll) Modifier.verticalScroll(scroll) else Modifier)
                    .padding(horizontal = horizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(topGap))

                Image(
                    painter = painterResource(logoRes),
                    contentDescription = stringResource(R.string.onboarding_logo_content_description),
                    modifier = Modifier
                        .width(logoW)
                        .height(logoH),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(afterLogoGap))

                Text(
                    text = stringResource(R.string.onboarding_welcome_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Bold
                    ),
                    fontSize = titleSize,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(sectionGap))

                Text(
                    text = stringResource(R.string.onboarding_welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 36.dp))

                OnboardingFeatureCard(
                    iconRes = R.drawable.ic_book,
                    title = stringResource(R.string.onboarding_feature_daily_title),
                    body = stringResource(R.string.onboarding_feature_daily_body)
                )

                Spacer(modifier = Modifier.height(sectionGap))

                OnboardingFeatureCard(
                    iconRes = R.drawable.ic_calendar,
                    title = stringResource(R.string.onboarding_feature_calendar_title),
                    body = stringResource(R.string.onboarding_feature_calendar_body)
                )

                Spacer(modifier = Modifier.height(sectionGap))

                OnboardingFeatureCard(
                    iconRes = R.drawable.ic_heart,
                    title = stringResource(R.string.onboarding_feature_alarm_title),
                    body = stringResource(R.string.onboarding_feature_alarm_body)
                )

                if (!needsScroll) {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(ctaTopGap))

                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_next),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_next),
                        contentDescription = stringResource(R.string.onboarding_next_content_description),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(bottomGap))
            }
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    iconRes: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().shadow(elevation=4.dp, spotColor = MaterialTheme.colorScheme.inversePrimary, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Onboarding Light Mode")
@Composable
private fun OnBoardingScreenPreview() {
    InFaithTheme(darkTheme = false) {
        OnBoardingScreen(onNext = {})
    }
}

@Preview(showBackground = true, name = "Onboarding Dark Mode")
@Composable
private fun OnBoardingScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        OnBoardingScreen(onNext = {})
    }
}
