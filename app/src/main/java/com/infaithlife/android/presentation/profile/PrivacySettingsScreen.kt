package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.popup.DestructiveConfirmationDialog
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val PrivacyCardShape = RoundedCornerShape(16.dp)
private val DeleteRed = androidx.compose.ui.graphics.Color(0xFFA00000)

@Composable
fun PrivacySettingsScreen(
    loading: Boolean = false,
    saving: Boolean = false,
    deleteInProgress: Boolean = false,
    privacyData: Boolean = true,
    privacyLocation: Boolean = true,
    privacyMarketing: Boolean = true,
    errorMessage: String? = null,
    onAppear: () -> Unit = {},
    onPrivacyDataChanged: (Boolean) -> Unit = {},
    onPrivacyLocationChanged: (Boolean) -> Unit = {},
    onPrivacyMarketingChanged: (Boolean) -> Unit = {},
    onDismissError: () -> Unit = {},
    onBack: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.75f else 0.62f)
    val cardColor =
        if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val cardBorder = BorderStroke(1.dp, primary.copy(alpha = if (isDark) 0.35f else 0.30f))
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onAppear() }

    LaunchedEffect(errorMessage) {
        val msg = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onDismissError()
    }

    Box(modifier = modifier.fillMaxSize()) {
    if (loading) {
        PrivacySettingsScreenShimmer(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 30.dp + statusBarsTopPadding,
                    bottom = 30.dp + contentBottomPadding,
                )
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
                bottom = 30.dp + contentBottomPadding,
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
            Spacer(modifier = Modifier.width(18.dp))
            Column {
                Text(
                    text = stringResource(R.string.profile_privacy_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.profile_privacy_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrivacySectionCard(
            sectionTitle = stringResource(R.string.profile_privacy_data_analytics),
            cardColor = cardColor,
            border = cardBorder
        ) {
            PrivacyToggleRow(
                title = stringResource(R.string.profile_privacy_activity_tracking),
                subtitle = stringResource(R.string.profile_privacy_activity_tracking_subtitle),
                checked = privacyData,
                onCheckedChange = onPrivacyDataChanged,
                enabled = !deleteInProgress,
                primary = primary,
                onBackground = onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            PrivacyToggleRow(
                title = stringResource(R.string.profile_privacy_location_access),
                subtitle = stringResource(R.string.profile_privacy_location_access_subtitle),
                checked = privacyLocation,
                onCheckedChange = onPrivacyLocationChanged,
                enabled = !deleteInProgress,
                primary = primary,
                onBackground = onBackground
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrivacySectionCard(
            sectionTitle = stringResource(R.string.profile_privacy_communications),
            cardColor = cardColor,
            border = cardBorder
        ) {
            Column() {
                PrivacyToggleRow(
                    title = stringResource(R.string.profile_privacy_marketing_emails),
                    subtitle = stringResource(R.string.profile_privacy_marketing_emails_subtitle),
                    checked = privacyMarketing,
                    onCheckedChange = onPrivacyMarketingChanged,
                    enabled = !deleteInProgress,
                    primary = primary,
                    onBackground = onBackground
                )
                Spacer(modifier = Modifier.height(28.dp))

            }
        }

        Spacer(modifier = Modifier.height(80.dp))

        Button(
            onClick = { showDeleteAccountConfirm = true },
            enabled = !deleteInProgress,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DeleteRed,
                contentColor = androidx.compose.ui.graphics.Color.White
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (deleteInProgress) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = androidx.compose.ui.graphics.Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.profile_privacy_delete_account),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.profile_privacy_delete_warning),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
            color = onBackground,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }

        DestructiveConfirmationDialog(
            visible = showDeleteAccountConfirm,
            onDismissRequest = { if (!deleteInProgress) showDeleteAccountConfirm = false },
            title = stringResource(R.string.profile_delete_account_confirm_title),
            message = stringResource(R.string.profile_privacy_delete_warning),
            confirmButtonLabel = stringResource(R.string.profile_dialog_delete),
            onConfirm = onDeleteAccount
        )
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
private fun PrivacySectionCard(
    sectionTitle: String,
    cardColor: androidx.compose.ui.graphics.Color,
    border: BorderStroke,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = PrivacyCardShape,
        border = border,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    primary: androidx.compose.ui.graphics.Color,
    onBackground: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = onBackground.copy(alpha = 0.82f),
                fontSize = 14.sp,
                lineHeight = 18.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = primary,
                checkedBorderColor = primary,
                uncheckedThumbColor = primary,
                uncheckedTrackColor = androidx.compose.ui.graphics.Color.Transparent,
                uncheckedBorderColor = primary
            ),
            modifier = Modifier
                .width(39.dp)
                .height(24.dp)
        )
    }
}

@Composable
private fun PrivacySettingsScreenShimmer(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            ShimmerBox(
                modifier = Modifier
                    .padding(top = 9.dp)
                    .size(18.dp),
                shape = RoundedCornerShape(999.dp),
            )
            Spacer(modifier = Modifier.width(18.dp))
            Column {
                ShimmerBox(
                    modifier = Modifier
                        .width(160.dp)
                        .height(24.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                ShimmerBox(
                    modifier = Modifier
                        .width(120.dp)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        repeat(2) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (it == 0) 180.dp else 140.dp),
                shape = PrivacyCardShape,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            shape = RoundedCornerShape(10.dp),
        )
        Spacer(modifier = Modifier.height(18.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(6.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PrivacySettingsLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            PrivacySettingsScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PrivacySettingsDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            PrivacySettingsScreen()
        }
    }
}
