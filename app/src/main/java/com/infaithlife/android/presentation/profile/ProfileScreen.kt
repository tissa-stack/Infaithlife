package com.infaithlife.android.presentation.profile

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.presentation.popup.DestructiveConfirmationDialog
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme
import com.infaithlife.android.util.writeLog

private val SectionCardShape = RoundedCornerShape(12.dp)
private val StatInnerShape = RoundedCornerShape(16.dp)
private val SettingsIconShape = RoundedCornerShape(12.dp)
private val LogoutRed = Color(0xFFC62828)

private enum class ProfileSection(@StringRes val titleRes: Int) {
    Account(R.string.profile_section_account),
    Activity(R.string.profile_section_activity),
    Subscription(R.string.profile_section_subscription),
    Settings(R.string.profile_section_settings),
    Help(R.string.profile_section_help),
}

enum class ProfileMenuOption {
    EditProfile,
    PrayerJournal,
    ChangeVoice,
    SavedVerses,
    Subscription,
    SavedDailyPromises,
    PrivacySettings,
    Help,
    About
}

private data class ProfileMenuEntry(
    val section: ProfileSection,
    val option: ProfileMenuOption,
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int
)

private val profileMenuEntries = listOf(
    ProfileMenuEntry(
        ProfileSection.Account,
        ProfileMenuOption.EditProfile,
        R.drawable.ic_edit,
        R.string.profile_menu_edit_profile_title,
        R.string.profile_menu_edit_profile_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Activity,
        ProfileMenuOption.PrayerJournal,
        R.drawable.ic_book,
        R.string.profile_menu_prayer_journal_title,
        R.string.profile_menu_prayer_journal_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Activity,
        ProfileMenuOption.SavedVerses,
        R.drawable.ic_save,
        R.string.profile_menu_saved_verses_title,
        R.string.profile_menu_saved_verses_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Subscription,
        ProfileMenuOption.Subscription,
        R.drawable.ic_sunshine_fill,
        R.string.profile_menu_subscription_title,
        R.string.profile_menu_subscription_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Settings,
        ProfileMenuOption.ChangeVoice,
        R.drawable.ic_voice,
        R.string.profile_menu_change_voice_title,
        R.string.profile_menu_change_voice_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Settings,
        ProfileMenuOption.PrivacySettings,
        R.drawable.ic_privacy,
        R.string.profile_menu_privacy_title,
        R.string.profile_menu_privacy_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Help,
        ProfileMenuOption.Help,
        R.drawable.ic_help,
        R.string.profile_menu_help_title,
        R.string.profile_menu_help_subtitle
    ),
    ProfileMenuEntry(
        ProfileSection.Help,
        ProfileMenuOption.About,
        R.drawable.ic_about,
        R.string.profile_menu_about_title,
        R.string.profile_menu_about_subtitle
    )
)

@Composable
fun ProfileScreen(
    googleProfile: GoogleProfileSnapshot = GoogleProfileSnapshot.Empty,
    isGuest: Boolean = false,
    /** Full-screen shimmer: initial profile / server snapshot only (not activity refetch). */
    profileLoading: Boolean = false,
    /** Shimmer inside the “Your activity” card only while stats refresh. */
    activityStatsLoading: Boolean = false,
    daysActive: Int = 0,
    versesRead: Int = 0,
    onEditHeader: () -> Unit = {},
    logoutInProgress: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onLogoutConfirm: () -> Unit = {},
    onMenuItemClick: (ProfileMenuOption) -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val onSurface = MaterialTheme.colorScheme.onSurface
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.65f else 0.55f)
    val sectionCardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color(0xFFFFFBF7)
    }
    val cardElevation = if (isDark) 0.dp else 1.dp
    val settingsIconBg = if (isDark) {
        primary.copy(alpha = 0.16f)
    } else {
        primary.copy(alpha = 0.10f)
    }
    val dividerColor = primary.copy(alpha = if (isDark) 0.22f else 0.18f)

    var showLogoutConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(logoutError) {
        val message = logoutError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            withDismissAction = true,
        )
        onDismissLogoutError()
    }

    val displayName = when {
        isGuest -> stringResource(R.string.profile_guest_display_name)
        else -> googleProfile.headerDisplayName().ifBlank {
            stringResource(R.string.profile_user_fallback)
        }
    }
    val displayEmail = if (isGuest) "" else googleProfile.email
    val photoUrl = if (isGuest) null else googleProfile.photoUrl
    writeLog("photoUrl: $photoUrl")
    val chaptersRead = (versesRead / 26).coerceAtLeast(0).coerceAtMost(1189)
    val journeyProgress = (chaptersRead / 1189f).coerceIn(0f, 1f)
    val groupedMenu = remember(profileMenuEntries) { profileMenuEntries.groupBy { it.section } }

    Box(modifier = modifier.fillMaxSize()) {
    if (profileLoading && !isGuest) {
        ProfileScreenShimmer(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = 16.dp + statusBarsTopPadding,
                    bottom = 16.dp + contentBottomPadding,
                )
        )
    } else {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp + statusBarsTopPadding,
                bottom = 16.dp + contentBottomPadding,
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatarImage(
                photoUrl = photoUrl,
                contentDescription = stringResource(R.string.profile_avatar_content_description),
                size = 48.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontWeight = FontWeight.SemiBold,
                )
                if (displayEmail.isNotBlank()) {
                    Text(
                        text = displayEmail,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = subtitleColor,
                    )
                }
            }
            Surface(
                modifier = Modifier.clickable(onClick = onEditHeader),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.3f)),
            ){
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(R.string.profile_edit_header_content_description),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profile_edit),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = OnboardingInter),
                        color = primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.profile_your_activity),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
            color = onBackground,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (activityStatsLoading && !isGuest) {
            ProfileActivityStatsCardShimmer(
                sectionCardColor = sectionCardColor,
                cardElevation = cardElevation,
                isDark = isDark,
                onSurface = onSurface,
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = SectionCardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
                border = if (isDark) null else BorderStroke(
                    1.dp,
                    primary.copy(alpha = 0.18f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profile_bible_journey),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = OnboardingInter,
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = subtitleColor,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { journeyProgress },
                                modifier = Modifier.size(60.dp),
                                color = primary,
                                trackColor = primary.copy(alpha = 0.2f),
                                strokeWidth = 5.dp,
                            )
                            Text(text = "📖", fontSize = 18.sp)
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.profile_journey_progress, journeyProgress * 100f),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                                color = onBackground,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier=Modifier.height(5.dp))
                            Text(
                                text = stringResource(
                                    R.string.profile_journey_summary,
                                    versesRead,
                                    chaptersRead,
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                                color = subtitleColor,
                            )
                            Spacer(modifier=Modifier.height(5.dp))
                            Text(
                                text = stringResource(R.string.profile_next_milestone),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                                color = primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActivityStatCard(
                    iconRes = R.drawable.ic_calendar,
                    value = daysActive.toString(),
                    label = stringResource(R.string.profile_days_active_label),
                    primary = primary,
                    onBackground = onBackground,
                    subtitleColor = subtitleColor,
                    sectionCardColor = sectionCardColor,
                    modifier = Modifier.weight(1f)
                )
                ActivityStatCard(
                    iconRes = R.drawable.ic_book,
                    value = versesRead.toString(),
                    label = stringResource(R.string.profile_verses_read_label),
                    primary = primary,
                    onBackground = onBackground,
                    subtitleColor = subtitleColor,
                    sectionCardColor = sectionCardColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        groupedMenu.forEach { (section, entries) ->
            Text(
                text = stringResource(section.titleRes),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = OnboardingInter,
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = subtitleColor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            entries.forEachIndexed { index, entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = SectionCardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
                    border = null,
                ) {
                    ProfileSettingsRow(
                        entry = entry,
                        primary = primary,
                        onBackground = onBackground,
                        subtitleColor = subtitleColor,
                        settingsIconBg = settingsIconBg,
                        onClick = { onMenuItemClick(entry.option) }
                    )
                }
                if (index != entries.lastIndex) Spacer(modifier = Modifier.height(8.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = { showLogoutConfirm = true },
            enabled = !logoutInProgress,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LogoutRed,
                contentColor = Color.White,
                disabledContainerColor = LogoutRed.copy(alpha = 0.5f),
                disabledContentColor = Color.White.copy(alpha = 0.85f),
            )
        ) {
            Text(
                text = stringResource(R.string.profile_logout),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
    }

    DestructiveConfirmationDialog(
        visible = showLogoutConfirm,
        onDismissRequest = { if (!logoutInProgress) showLogoutConfirm = false },
        title = stringResource(R.string.profile_logout_confirm_title),
        confirmButtonLabel = stringResource(R.string.profile_logout),
        onConfirm = onLogoutConfirm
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
private fun ProfileActivityStatsCardShimmer(
    sectionCardColor: Color,
    cardElevation: Dp,
    isDark: Boolean,
    onSurface: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = SectionCardShape,
        colors = CardDefaults.cardColors(containerColor = sectionCardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
        border = if (isDark) null else BorderStroke(
            1.dp,
            onSurface.copy(alpha = 0.06f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .height(96.dp),
                shape = StatInnerShape,
            )
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .height(96.dp),
                shape = StatInnerShape,
            )
        }
    }
}

@Composable
private fun ActivityStatCard(
    @DrawableRes iconRes: Int,
    value: String,
    label: String,
    primary: Color,
    onBackground: Color,
    subtitleColor: Color,
    sectionCardColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = StatInnerShape,
        colors = CardDefaults.cardColors(containerColor = sectionCardColor),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = Color.Unspecified
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = subtitleColor,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileSettingsRow(
    entry: ProfileMenuEntry,
    primary: Color,
    onBackground: Color,
    subtitleColor: Color,
    settingsIconBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(SettingsIconShape)
                .background(settingsIconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(entry.iconRes),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = Color.Unspecified
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(entry.titleRes),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(entry.subtitleRes),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = subtitleColor,
                fontSize = 11.sp
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = primary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreen()
        }
    }
}
