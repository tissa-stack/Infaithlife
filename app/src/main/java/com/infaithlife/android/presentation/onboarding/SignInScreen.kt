package com.infaithlife.android.presentation.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.ui.theme.InFaithTheme
import com.infaithlife.android.ui.theme.OnboardingBackgroundDark
import com.infaithlife.android.ui.theme.OnboardingBackgroundLight
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SignInRoute(
    onNavigateToInterests: () -> Unit,
    onNavigateToMain: () -> Unit = {},
    onCompletedFromMain: () -> Unit = {},
    showGuestOption: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current as ComponentActivity
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                SignInEvent.NavigateToInterests -> onNavigateToInterests()
                SignInEvent.NavigateToMain -> onNavigateToMain()
                SignInEvent.CompletedFromMain -> onCompletedFromMain()
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            withDismissAction = true,
        )
        viewModel.consumeError()
    }

    Box(modifier = modifier.fillMaxSize()) {
        SignInScreen(
            onSignInWithGoogle = { viewModel.onGoogleSignInClick(activity) },
            onContinueAsGuest = { viewModel.onContinueAsGuest() },
            isGoogleLoading = state.isGoogleLoading,
            isGuestLoading = state.isGuestLoading,
            showGuestOption = showGuestOption,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun SignInScreen(
    onSignInWithGoogle: () -> Unit,
    onContinueAsGuest: () -> Unit,
    isGoogleLoading: Boolean = false,
    isGuestLoading: Boolean = false,
    showGuestOption: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val logoRes = if (isDark) {
        R.drawable.img_logo_on_dark
    } else {
        R.drawable.img_logo_on_light
    }
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxSize(),
        color = if (isDark) OnboardingBackgroundDark else MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val compactHeight = maxHeight < 560.dp
            val scroll = rememberScrollState()
            val topGap = if (compactHeight) 16.dp else 40.dp
            val logoHeight = if (compactHeight) 124.dp else 175.dp
            val betweenLogoAndButtons = if (compactHeight) 12.dp else 40.dp
            val buttonGap = if (compactHeight) 16.dp else 25.dp
            val footerTopGap = if (compactHeight) 16.dp else 30.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(topGap))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(logoRes),
                        contentDescription = stringResource(R.string.onboarding_logo_content_description),
                        modifier = Modifier
                            .width(165.dp)
                            .height(logoHeight),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(betweenLogoAndButtons))

                AuthOutlineButton(
                    onClick = onSignInWithGoogle,
                    enabled = !isGoogleLoading && !isGuestLoading,
                    isLoading = isGoogleLoading,
                    text = stringResource(R.string.onboarding2_sign_in_google),
                    iconRes = R.drawable.ic_google,
                    iconContentDescription = stringResource(R.string.onboarding2_google_icon_content_description),
                    contentColor = primary
                )

                if (showGuestOption) {
                    Spacer(modifier = Modifier.height(buttonGap))
                    AuthOutlineButton(
                        onClick = onContinueAsGuest,
                        enabled = !isGoogleLoading && !isGuestLoading,
                        isLoading = isGuestLoading,
                        text = stringResource(R.string.onboarding2_continue_guest),
                        iconRes = R.drawable.ic_guest,
                        iconContentDescription = stringResource(R.string.onboarding2_guest_icon_content_description),
                        contentColor = primary
                    )
                }

                Spacer(modifier = Modifier.height(footerTopGap))
                if (!compactHeight) Spacer(modifier = Modifier.weight(1f))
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
                        .padding(bottom = 16.dp),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AuthOutlineButton(
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
    text: String,
    iconRes: Int,
    iconContentDescription: String?,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, contentColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContentColor = contentColor.copy(alpha = 0.38f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 28.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = contentColor,
                )
            } else {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = iconContentDescription,
                    modifier = Modifier.size(22.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                ),
                color = contentColor,
                maxLines = 2,
                softWrap = true,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, name = "Onboarding 2 Light")
@Composable
private fun SignInScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        SignInScreen(
            onSignInWithGoogle = {},
            onContinueAsGuest = {},
            isGuestLoading = false,
            showGuestOption = true,
        )
    }
}

@Preview(showBackground = true, name = "Onboarding 2 Dark")
@Composable
private fun SignInScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        SignInScreen(
            onSignInWithGoogle = {},
            onContinueAsGuest = {},
            isGuestLoading = false,
            showGuestOption = true,
        )
    }
}
