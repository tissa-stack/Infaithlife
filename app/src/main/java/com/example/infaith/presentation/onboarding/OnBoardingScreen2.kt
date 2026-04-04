package com.example.infaith.presentation.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.ui.theme.InFaithTheme

@Composable
fun OnBoardingScreen2(
    onSignInWithGoogle: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoRes = if (isSystemInDarkTheme()) {
        R.drawable.img_logo_on_dark
    } else {
        R.drawable.img_logo_on_light
    }
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Image(
                    painter = painterResource(logoRes),
                    contentDescription = stringResource(R.string.onboarding_logo_content_description),
                    modifier = Modifier
                        .width(165.dp)
                        .height(175.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(36.dp))
            }

            Spacer(modifier = Modifier.height(40.dp))

            AuthOutlineButton(
                onClick = onSignInWithGoogle,
                text = stringResource(R.string.onboarding2_sign_in_google),
                iconRes = R.drawable.ic_google,
                iconContentDescription = stringResource(R.string.onboarding2_google_icon_content_description),
                contentColor = primary
            )

            Spacer(modifier = Modifier.height(25.dp))

            AuthOutlineButton(
                onClick = onContinueAsGuest,
                text = stringResource(R.string.onboarding2_continue_guest),
                iconRes = R.drawable.ic_guest,
                iconContentDescription = stringResource(R.string.onboarding2_guest_icon_content_description),
                contentColor = primary
            )
            Spacer(modifier = Modifier.height(30.dp))
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.onboarding2_legal),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 18.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp), fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun AuthOutlineButton(
    onClick: () -> Unit,
    text: String,
    iconRes: Int,
    iconContentDescription: String?,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, contentColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor
        )
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = iconContentDescription,
                modifier = Modifier.size(22.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold
                ),
                color = contentColor
            )
        }
    }
}

@Preview(showBackground = true, name = "Onboarding 2 Light")
@Composable
private fun OnBoardingScreen2PreviewLight() {
    InFaithTheme(darkTheme = false) {
        OnBoardingScreen2(
            onSignInWithGoogle = {},
            onContinueAsGuest = {}
        )
    }
}

@Preview(showBackground = true, name = "Onboarding 2 Dark")
@Composable
private fun OnBoardingScreen2PreviewDark() {
    InFaithTheme(darkTheme = true) {
        OnBoardingScreen2(
            onSignInWithGoogle = {},
            onContinueAsGuest = {}
        )
    }
}
