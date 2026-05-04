package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val VoiceCardShape = RoundedCornerShape(12.dp)

@Composable
fun ChangeVoiceScreen(
    loading: Boolean = false,
    saving: Boolean = false,
    selectedVoice: String = "female",
    errorMessage: String? = null,
    onAppear: () -> Unit = {},
    onVoiceChanged: (String) -> Unit = {},
    onDismissError: () -> Unit = {},
    onBack: () -> Unit = {},
    onSave: () -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.75f else 0.60f)
    val cardColor =
        if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        onAppear()
    }

    LaunchedEffect(errorMessage) {
        val msg = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onDismissError()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (loading) {
            ChangeVoiceScreenShimmer(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = 30.dp + statusBarsTopPadding,
                        bottom = 10.dp + contentBottomPadding,
                    ),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = 30.dp + statusBarsTopPadding,
                        bottom = 10.dp + contentBottomPadding,
                    )
            ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.profile_edit_back_content_description),
                modifier = Modifier
                    .padding(top = 9.dp)
                    .size(18.dp)
                    .clickable(onClick = onBack),
                tint = onBackground
            )
            Spacer(modifier = Modifier.width(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.profile_change_voice_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.profile_change_voice_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontSize = 13.sp
                )
            }
            Button(
                onClick = onSave,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                enabled = !saving,
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.profile_edit_save),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = VoiceCardShape,
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
            border = if (isDark) null else androidx.compose.foundation.BorderStroke(
                1.dp,
                primary.copy(alpha = 0.45f)
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                VoiceToggleRow(
                    label = stringResource(R.string.profile_change_voice_male),
                    checked = selectedVoice == "male",
                    onCheckedChange = { checked ->
                        if (checked) onVoiceChanged("male")
                    },
                    primary = primary,
                    onBackground = onBackground
                )
                VoiceToggleRow(
                    label = stringResource(R.string.profile_change_voice_female),
                    checked = selectedVoice == "female",
                    onCheckedChange = { checked ->
                        if (checked) onVoiceChanged("female")
                    },
                    primary = primary,
                    onBackground = onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = VoiceCardShape,
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
        ) {
            Text(
                text = stringResource(R.string.profile_change_voice_info),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 26.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun ChangeVoiceScreenShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ShimmerBox(
                modifier = Modifier.size(24.dp),
                shape = RoundedCornerShape(999.dp),
            )
            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(24.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp),
                )
            }
            ShimmerBox(
                modifier = Modifier
                    .width(72.dp)
                    .height(36.dp),
                shape = RoundedCornerShape(8.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            shape = VoiceCardShape,
        )
        Spacer(modifier = Modifier.height(36.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            shape = VoiceCardShape,
        )
    }
}

@Composable
private fun VoiceToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    primary: Color,
    onBackground: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
            color = onBackground,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = primary,
                checkedBorderColor = primary,
                uncheckedThumbColor = primary,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = primary
            ),
            modifier = Modifier
                .width(39.dp)
                .height(24.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChangeVoiceLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ChangeVoiceScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChangeVoiceDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ChangeVoiceScreen()
        }
    }
}
